package io.github.realtannervoltage.shared.node

import com.rtm516.mcxboxbroadcast.core.Constants
import com.rtm516.mcxboxbroadcast.core.Logger
import com.rtm516.mcxboxbroadcast.core.ping.PingUtil
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.SocketAddress
import java.net.StandardSocketOptions
import java.nio.ByteBuffer
import java.nio.channels.DatagramChannel
import java.nio.channels.SelectionKey
import java.nio.channels.Selector
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.ThreadLocalRandom
import java.util.concurrent.TimeUnit

/**
 * Bedrock clients find LAN games by yelling a RakNet "unconnected ping" at
 * port 19132 and waiting for a pong. This object answers those pings so the
 * server we relay to shows up in the Friends tab of everyone on the network,
 * and then plays postal worker for anyone who actually joins: packets in
 * from the client go to the real server, replies come back. No account
 * required, Xbox not invited.
 */
object LanBroadcaster {
    private val RAKNET_MAGIC = byteArrayOf(
        0x00, 0xff.toByte(), 0xff.toByte(), 0x00, 0xfe.toByte(), 0xfe.toByte(), 0xfe.toByte(), 0xfe.toByte(),
        0xfd.toByte(), 0xfd.toByte(), 0xfd.toByte(), 0xfd.toByte(), 0x12, 0x34, 0x56, 0x78,
    )
    private const val ID_UNCONNECTED_PING = 0x01
    private const val ID_UNCONNECTED_PING_OPEN_CONNECTIONS = 0x02
    private const val ID_UNCONNECTED_PONG = 0x1c
    private const val LAN_PORT = 19132
    private const val PING_INTERVAL_SECONDS = 2L
    private const val RELAY_IDLE_MILLIS = 60_000L
    private val GAME_MODES = listOf("Survival", "Creative", "Adventure")

    /** What the real server last told us about itself. */
    data class ServerInfo(
        val levelName: String,
        val protocol: Int,
        val version: String,
        val players: Int,
        val maxPlayers: Int,
        val gameType: Int,
    )

    @Volatile
    private var target: InetSocketAddress? = null

    @Volatile
    private var info: ServerInfo? = null

    @Volatile
    private var gamertagSupplier: () -> String? = { null }

    @Volatile
    private var advertisedIp: String? = null

    @Volatile
    var running = false
        private set

    private var logger: Logger? = null
    private var networkThread: Thread? = null
    private var pingExecutor: ScheduledExecutorService? = null

    // Stable per process so clients don't see a new "server" every pong.
    private val serverGuid = ThreadLocalRandom.current().nextLong()

    /**
     * Starts answering LAN discovery for the server at [address]:[port].
     * Safe to call again with the same target while running: it just keeps
     * going (session rotations call this too).
     */
    fun start(address: String, port: Int, gamertag: () -> String?, log: Logger, listenPort: Int = LAN_PORT) {
        val newTarget = InetSocketAddress(address, port)
        if (running) {
            if (target == newTarget) {
                gamertagSupplier = gamertag
                return
            }
            stop()
        }
        target = newTarget
        gamertagSupplier = gamertag
        info = null
        advertisedIp = null
        logger = log
        running = true

        pingExecutor = Executors.newSingleThreadScheduledExecutor { runnable ->
            Thread(runnable, "opentogether-lan-ping").apply { isDaemon = true }
        }
        pingExecutor?.scheduleWithFixedDelay({ pingServer() }, 0, PING_INTERVAL_SECONDS, TimeUnit.SECONDS)

        networkThread = Thread({ networkLoop(listenPort) }, "opentogether-lan").apply {
            isDaemon = true
            start()
        }
    }

    fun stop() {
        running = false
        pingExecutor?.shutdownNow()
        pingExecutor = null
        // Wait out the network loop's select timeout so the port is actually
        // free before anyone tries to bind it again.
        networkThread?.join(1000)
        networkThread = null
        // The network loop notices [running] within its select timeout and
        // closes its own sockets. Nothing here needs to hold its hand.
    }

    /** Port the discovery socket ended up on, or null if it never opened. */
    fun boundPort(): Int? = boundPortInternal

    @Volatile
    private var boundPortInternal: Int? = null

    private fun pingServer() {
        val target = this.target ?: return
        try {
            val pong = PingUtil.ping(target, 1500, TimeUnit.MILLISECONDS).get()
            info = ServerInfo(
                levelName = pong.levelName(),
                protocol = pong.protocol(),
                version = pong.version(),
                players = pong.playerCount(),
                maxPlayers = pong.maxPlayerCount(),
                gameType = pong.gameType(),
            )
            if (advertisedIp == null) {
                advertisedIp = target.address?.hostAddress ?: target.hostString
            }
        } catch (t: Throwable) {
            logger?.debug("LAN ping to ${target.hostString}:${target.port} failed: ${t.message ?: t.javaClass.simpleName}")
        }
    }

    private fun networkLoop(listenPort: Int) {
        var selector: Selector? = null
        var listener: DatagramChannel? = null
        try {
            selector = Selector.open()
            listener = DatagramChannel.open()
            listener.configureBlocking(false)
            listener.setOption(StandardSocketOptions.SO_BROADCAST, true)
            listener.socket().bind(InetSocketAddress(listenPort))
            boundPortInternal = listener.socket().localPort
            listener.register(selector, SelectionKey.OP_READ)

            // One relay channel per joined client, connected to the real
            // server. Attached value is the client's address.
            val relays = HashMap<SocketAddress, DatagramChannel>()
            val relayActivity = HashMap<DatagramChannel, Long>()
            val buffer = ByteBuffer.allocate(65535)
            var lastSweep = System.currentTimeMillis()

            while (running) {
                selector.select(500)
                val keys = selector.selectedKeys().iterator()
                while (keys.hasNext()) {
                    val key = keys.next()
                    keys.remove()
                    val channel = key.channel() as DatagramChannel
                    if (!key.isReadable) continue

                    buffer.clear()
                    val from = channel.receive(buffer) ?: continue
                    buffer.flip()

                    if (channel === listener) {
                        handleListenerPacket(listener, buffer, from, selector, relays, relayActivity)
                    } else {
                        val client = key.attachment() as SocketAddress
                        relayActivity[channel] = System.currentTimeMillis()
                        listener.send(buffer, client)
                    }
                }

                val now = System.currentTimeMillis()
                if (now - lastSweep > 10_000) {
                    lastSweep = now
                    relays.entries.removeAll { (_, relay) ->
                        val idle = now - (relayActivity[relay] ?: now) > RELAY_IDLE_MILLIS
                        if (idle) {
                            relayActivity.remove(relay)
                            runCatching { relay.close() }
                        }
                        idle
                    }
                }
            }
        } catch (t: Throwable) {
            if (running) {
                logger?.warn("LAN broadcast listener died: ${t.message ?: t.javaClass.simpleName}")
                // Dead loop, dead broadcast. Lets a later start() retry.
                running = false
            }
        } finally {
            boundPortInternal = null
            runCatching { listener?.close() }
            runCatching { selector?.close() }
        }
    }

    private fun handleListenerPacket(
        listener: DatagramChannel,
        buffer: ByteBuffer,
        from: SocketAddress,
        selector: Selector,
        relays: HashMap<SocketAddress, DatagramChannel>,
        relayActivity: HashMap<DatagramChannel, Long>,
    ) {
        val target = this.target ?: return
        val packet = ByteArray(buffer.remaining())
        buffer.get(packet)
        if (isDiscoveryPing(packet)) {
            val subMotd = gamertagSupplier() ?: advertisedIp ?: target.hostString
            listener.send(ByteBuffer.wrap(buildPong(packet, info, subMotd)), from)
            return
        }
        if (packet.isEmpty()) return

        val relay = relays[from] ?: openRelay(target, from, selector)?.also {
            relays[from] = it
            relayActivity[it] = System.currentTimeMillis()
        }
        if (relay != null) {
            relayActivity[relay] = System.currentTimeMillis()
            buffer.rewind()
            while (buffer.hasRemaining()) relay.write(buffer)
        }
    }

    private fun openRelay(target: InetSocketAddress, client: SocketAddress, selector: Selector): DatagramChannel? {
        return try {
            val resolved = InetSocketAddress(
                target.address ?: InetAddress.getByName(target.hostString),
                target.port,
            )
            val relay = DatagramChannel.open()
            relay.configureBlocking(false)
            relay.connect(resolved)
            relay.register(selector, SelectionKey.OP_READ, client)
            logger?.debug("LAN relay opened for $client")
            relay
        } catch (t: Throwable) {
            logger?.warn("Could not open LAN relay to ${target.hostString}:${target.port}: ${t.message}")
            null
        }
    }

    private fun isDiscoveryPing(packet: ByteArray): Boolean {
        if (packet.size < 25) return false
        if (packet[0] != ID_UNCONNECTED_PING.toByte() && packet[0] != ID_UNCONNECTED_PING_OPEN_CONNECTIONS.toByte()) return false
        for (i in RAKNET_MAGIC.indices) {
            if (packet[1 + i] != RAKNET_MAGIC[i]) return false
        }
        return true
    }

    /**
     * Builds the unconnected pong: packet id, magic, our guid, the client's
     * timestamp echoed back untouched, then the semicolon soup the client
     * renders as a Friends list entry.
     */
    private fun buildPong(ping: ByteArray, info: ServerInfo?, subMotd: String): ByteArray {
        val timestamp = ping.copyOfRange(1 + RAKNET_MAGIC.size, 1 + RAKNET_MAGIC.size + 8)
        val gameType = info?.gameType ?: 0
        val gameMode = GAME_MODES.getOrElse(gameType) { "Survival" }
        val motd = buildString {
            append("MCPE;")
            append(info?.levelName ?: "OpenTogether")
            append(';').append(info?.protocol ?: Constants.BEDROCK_CODEC.protocolVersion)
            append(';').append(info?.version ?: Constants.BEDROCK_CODEC.minecraftVersion)
            append(';').append(info?.players ?: 0)
            append(';').append(info?.maxPlayers ?: 20)
            append(';').append(serverGuid)
            append(';').append(subMotd)
            append(';').append(gameMode)
            append(';').append(gameType)
            append(';')
        }
        val motdBytes = motd.toByteArray(Charsets.UTF_8)

        val pong = ByteArray(1 + RAKNET_MAGIC.size + 8 + 8 + 2 + motdBytes.size)
        var offset = 0
        pong[offset++] = ID_UNCONNECTED_PONG.toByte()
        RAKNET_MAGIC.copyInto(pong, offset); offset += RAKNET_MAGIC.size
        writeLongBE(pong, offset, serverGuid); offset += 8
        timestamp.copyInto(pong, offset); offset += 8
        pong[offset++] = ((motdBytes.size shr 8) and 0xff).toByte()
        pong[offset++] = (motdBytes.size and 0xff).toByte()
        motdBytes.copyInto(pong, offset)
        return pong
    }

    private fun writeLongBE(dest: ByteArray, offset: Int, value: Long) {
        for (i in 0 until 8) {
            dest[offset + i] = (value shr ((7 - i) * 8)).toByte()
        }
    }
}
