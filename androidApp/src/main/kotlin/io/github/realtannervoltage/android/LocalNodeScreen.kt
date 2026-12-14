package io.github.realtannervoltage.android

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.realtannervoltage.android.node.BroadcastNode
import io.github.realtannervoltage.android.node.BroadcastNodeService
import io.github.realtannervoltage.android.node.NodeSettings
import io.github.realtannervoltage.android.node.loadNodeSettings
import io.github.realtannervoltage.android.node.saveNodeSettings

private val gameModes = listOf("Survival", "Creative", "Adventure")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalNodeScreen() {
    val context = LocalContext.current
    val saved = remember { loadNodeSettings(context) }

    var remoteAddress by remember { mutableStateOf(saved.remoteAddress) }
    var remotePort by remember { mutableStateOf(saved.remotePort.toString()) }
    var hostName by remember { mutableStateOf(saved.hostName) }
    var worldName by remember { mutableStateOf(saved.worldName) }
    var gameMode by remember { mutableStateOf(saved.gameMode) }
    var maxPlayers by remember { mutableStateOf(saved.maxPlayers.toString()) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showLog by remember { mutableStateOf(false) }

    val status by BroadcastNode.status.collectAsState()
    val deviceCode by BroadcastNode.deviceCode.collectAsState()
    val log by BroadcastNode.log.collectAsState()

    val running = status is BroadcastNode.Status.Running || status is BroadcastNode.Status.Starting

    fun currentSettings(): NodeSettings? {
        val port = remotePort.toIntOrNull()
        val players = maxPlayers.toIntOrNull()
        if (remoteAddress.isBlank() || remoteAddress.any(Char::isWhitespace)) {
            validationError = "Server address is required."
            return null
        }
        if (port == null || port !in 1..65535) {
            validationError = "Server port must be between 1 and 65535."
            return null
        }
        if (hostName.isBlank() || hostName.length > 64) {
            validationError = "Broadcast name must be 1-64 characters."
            return null
        }
        if (worldName.isBlank() || worldName.length > 64) {
            validationError = "World name must be 1-64 characters."
            return null
        }
        if (gameMode !in gameModes) {
            validationError = "Game mode must be Survival, Creative, or Adventure."
            return null
        }
        if (players == null || players !in 1..100) {
            validationError = "Maximum players must be between 1 and 100."
            return null
        }
        validationError = null
        return NodeSettings(remoteAddress.trim(), port, hostName.trim(), worldName.trim(), gameMode, players)
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("OpenTogether") },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
    ) { padding ->
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                StatusCard(status, hostName)

                deviceCode?.let { code ->
                    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("Microsoft sign-in", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Open ${code.verificationUri} in a browser and enter this code:",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                code.userCode,
                                style = MaterialTheme.typography.headlineMedium,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                    }
                }

                Text(
                    "Server",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        OutlinedTextField(
                            value = remoteAddress,
                            onValueChange = { remoteAddress = it },
                            label = { Text("Server address") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = remotePort,
                            onValueChange = { remotePort = it.filter(Char::isDigit).take(5) },
                            label = { Text("Port") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                Text(
                    "Broadcast",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        OutlinedTextField(
                            value = hostName,
                            onValueChange = { hostName = it },
                            label = { Text("Broadcast name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = worldName,
                            onValueChange = { worldName = it },
                            label = { Text("World name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            gameModes.forEachIndexed { index, mode ->
                                SegmentedButton(
                                    selected = gameMode == mode,
                                    onClick = { gameMode = mode },
                                    shape = SegmentedButtonDefaults.itemShape(index, gameModes.size),
                                ) {
                                    Text(mode)
                                }
                            }
                        }
                        OutlinedTextField(
                            value = maxPlayers,
                            onValueChange = { maxPlayers = it.filter(Char::isDigit).take(3) },
                            label = { Text("Maximum players") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                validationError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = {
                            val settings = currentSettings() ?: return@Button
                            saveNodeSettings(context, settings)
                            BroadcastNodeService.start(context)
                            BroadcastNode.start(context, settings)
                        },
                        enabled = !running,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("  Start broadcast")
                    }
                    Button(
                        onClick = {
                            BroadcastNode.stop()
                            BroadcastNodeService.stop(context)
                        },
                        enabled = running,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("  Stop")
                    }
                }

                TextButton(onClick = { showLog = !showLog }) {
                    Text(if (showLog) "Hide log" else "Show log")
                }
                if (showLog) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        ),
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(16.dp)
                                .heightIn(max = 280.dp)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            log.takeLast(40).forEach { line ->
                                Text(
                                    line,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                            if (log.isEmpty()) {
                                Text(
                                    "Nothing logged yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusCard(
    status: BroadcastNode.Status,
    hostName: String,
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val headline = when (status) {
                is BroadcastNode.Status.Idle -> "Not broadcasting"
                is BroadcastNode.Status.Starting -> "Starting..."
                is BroadcastNode.Status.Running -> "On air"
                is BroadcastNode.Status.Failed -> "Something broke"
            }
            Text(headline, style = MaterialTheme.typography.headlineSmall)
            when (status) {
                is BroadcastNode.Status.Idle -> Text(
                    "Friends can't see you yet. Fill in the details below and start the broadcast.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                is BroadcastNode.Status.Starting -> Text(
                    "Complete the Microsoft sign-in below if it asks.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                is BroadcastNode.Status.Running -> {
                    val who = status.gamertag?.let { "Signed in as $it." } ?: ""
                    Text(
                        "$who Friends can find \"${hostName.ifBlank { "OpenTogether" }}\" in the Bedrock friends list.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                is BroadcastNode.Status.Failed -> Text(
                    status.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}
