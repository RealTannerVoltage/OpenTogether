package io.github.realtannervoltage.shared.node

import com.rtm516.mcxboxbroadcast.core.Logger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.SocketTimeoutException
import java.util.concurrent.LinkedBlockingQueue

/**
 * Points the LAN broadcaster at a fake UDP "server" on loopback and checks
 * that discovery pings get pongs and joins actually get relayed. No Xbox,
 * no internet, no drama.
 */
class LanBroadcasterTest {
    private val magic = byteArrayOf(
        0x00, 0xff.toByte(), 0xff.toByte(), 0x00, 0xfe.toByte(), 0xfe.toByte(), 0xfe.toByte(), 0xfe.toByte(),
        0xfd.toByte(), 0xfd.toByte(), 0xfd.toByte(), 0xfd.toByte(), 0x12, 0x34, 0x56, 0x78,
    )

    private object NoopLogger : Logger {
        override fun info(message: String) {}
        override fun warn(message: String) {}
        override fun error(message: String) {}
        override fun error(message: String, ex: Throwable) {}
        override fun debug(message: String) {}
        override fun prefixed(prefixString: String): Logger = this
    }

    /** A UDP echo-ish server: records what it gets, replies to the sender. */
    private class FakeServer : AutoCloseable {
        private val socket = DatagramSocket(InetSocketAddress(InetAddress.getLoopbackAddress(), 0))
        val port = socket.localPort
        val received = LinkedBlockingQueue<ByteArray>()
        private var running = true

        init {
            Thread {
                val buf = ByteArray(2048)
                while (running) {
                    try {
                        val packet = DatagramPacket(buf, buf.size)
                        socket.receive(packet)
                        received.put(packet.data.copyOf(packet.length))
                        val reply = "srv-pong-${received.size}".toByteArray()
                        socket.send(DatagramPacket(reply, reply.size, packet.socketAddress))
                    } catch (e: SocketTimeoutException) {
                        // server still brain, just no traffic yet
                    } catch (e: Exception) {
                        if (running) break
                    }
                }
            }.apply { isDaemon = true; start() }
            socket.soTimeout = 200
        }

        override fun close() {
            running = false
            socket.close()
        }
    }

    private fun discoveryPing(timestamp: Long = 12345678L): ByteArray {
        val ping = ByteArray(1 + magic.size + 8)
        ping[0] = 0x01
        magic.copyInto(ping, 1)
        for (i in 0 until 8) ping[1 + magic.size + i] = ((timestamp shr (i * 8)) and 0xff).toByte()
        return ping
    }

    private fun awaitPort(): Int {
        val deadline = System.currentTimeMillis() + 5000
        while (System.currentTimeMillis() < deadline) {
            LanBroadcaster.boundPort()?.let { return it }
            Thread.sleep(50)
        }
        throw AssertionError("LAN broadcaster never opened its socket")
    }

    private fun awaitDatagram(socket: DatagramSocket): ByteArray {
        val packet = DatagramPacket(ByteArray(65535), 65535)
        val deadline = System.currentTimeMillis() + 5000
        while (System.currentTimeMillis() < deadline) {
            try {
                socket.receive(packet)
                return packet.data.copyOf(packet.length)
            } catch (e: SocketTimeoutException) {
                // keep waiting, the broadcaster is just slow to think
            }
        }
        throw AssertionError("Timed out waiting for a datagram")
    }

    private fun awaitReceived(server: FakeServer): ByteArray {
        val deadline = System.currentTimeMillis() + 5000
        while (System.currentTimeMillis() < deadline) {
            server.received.poll()?.let { return it }
            Thread.sleep(50)
        }
        throw AssertionError("Fake server never got the relayed packet")
    }

    private fun pongMotd(pong: ByteArray): String {
        assertTrue("pong too short", pong.size > 35)
        assertEquals("wrong pong packet id", 0x1c, pong[0].toInt() and 0xff)
        for (i in magic.indices) {
            assertEquals("pong magic mismatch at $i", magic[i], pong[1 + i])
        }
        val len = ((pong[33].toInt() and 0xff) shl 8) or (pong[34].toInt() and 0xff)
        return String(pong, 35, len, Charsets.UTF_8)
    }

    @Test
    fun `answers discovery pings with the account name`() {
        FakeServer().use { server ->
            LanBroadcaster.start("127.0.0.1", server.port, { "Herobrine" }, NoopLogger, listenPort = 0)
            try {
                val port = awaitPort()
                DatagramSocket().use { client ->
                    client.soTimeout = 100
                    val ping = discoveryPing()
                    client.send(DatagramPacket(ping, ping.size, InetAddress.getLoopbackAddress(), port))
                    val motd = pongMotd(awaitDatagram(client))
                    assertTrue("motd should start with MCPE, was: $motd", motd.startsWith("MCPE;"))
                    assertTrue("motd should name the account, was: $motd", motd.contains(";Herobrine;"))
                }
            } finally {
                LanBroadcaster.stop()
            }
        }
    }

    @Test
    fun `falls back to the server ip when nobody is signed in`() {
        FakeServer().use { server ->
            LanBroadcaster.start("127.0.0.1", server.port, { null }, NoopLogger, listenPort = 0)
            try {
                val port = awaitPort()
                DatagramSocket().use { client ->
                    client.soTimeout = 100
                    val ping = discoveryPing()
                    client.send(DatagramPacket(ping, ping.size, InetAddress.getLoopbackAddress(), port))
                    val motd = pongMotd(awaitDatagram(client))
                    assertTrue("motd should show the server ip, was: $motd", motd.contains(";127.0.0.1;"))
                }
            } finally {
                LanBroadcaster.stop()
            }
        }
    }

    @Test
    fun `relays join traffic to the server and back`() {
        FakeServer().use { server ->
            LanBroadcaster.start("127.0.0.1", server.port, { null }, NoopLogger, listenPort = 0)
            try {
                val port = awaitPort()
                DatagramSocket().use { client ->
                    client.soTimeout = 100
                    val payload = byteArrayOf(0x84.toByte(), 0x01, 0x02, 0x03)
                    client.send(DatagramPacket(payload, payload.size, InetAddress.getLoopbackAddress(), port))

                    val relayed = awaitReceived(server)
                    assertTrue("server should get the client packet verbatim", payload.contentEquals(relayed))

                    val reply = awaitDatagram(client)
                    assertTrue(
                        "client should get the server reply, was: ${String(reply)}",
                        String(reply).startsWith("srv-pong"),
                    )
                }
            } finally {
                LanBroadcaster.stop()
            }
        }
    }

    private fun ByteArray.contentEquals(other: ByteArray): Boolean {
        if (size != other.size) return false
        for (i in indices) if (this[i] != other[i]) return false
        return true
    }
}
