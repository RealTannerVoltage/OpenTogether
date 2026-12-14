package io.github.realtannervoltage.android

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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

    val status by BroadcastNode.status.collectAsState()
    val deviceCode by BroadcastNode.deviceCode.collectAsState()
    val log by BroadcastNode.log.collectAsState()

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
        if (gameMode !in setOf("Survival", "Creative", "Adventure")) {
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

    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    "This device is the broadcaster node.",
                    style = MaterialTheme.typography.bodyMedium,
                )

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Bedrock server to relay to", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = remoteAddress,
                            onValueChange = { remoteAddress = it },
                            label = { Text("Server address") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = remotePort,
                            onValueChange = { remotePort = it },
                            label = { Text("Server port") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Broadcast details", style = MaterialTheme.typography.titleMedium)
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
                        OutlinedTextField(
                            value = gameMode,
                            onValueChange = { gameMode = it },
                            label = { Text("Game mode (Survival, Creative, Adventure)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = maxPlayers,
                            onValueChange = { maxPlayers = it },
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
                        enabled = status !is BroadcastNode.Status.Running && status !is BroadcastNode.Status.Starting,
                    ) {
                        Text("Start broadcast")
                    }
                    OutlinedButton(
                        onClick = {
                            BroadcastNode.stop()
                            BroadcastNodeService.stop(context)
                        },
                        enabled = status is BroadcastNode.Status.Running || status is BroadcastNode.Status.Starting,
                    ) {
                        Text("Stop")
                    }
                }

                val statusText = when (val s = status) {
                    is BroadcastNode.Status.Idle -> "Stopped."
                    is BroadcastNode.Status.Starting -> "Starting... complete the Microsoft sign-in if asked."
                    is BroadcastNode.Status.Running -> {
                        val who = s.gamertag?.let { " as $it" } ?: ""
                        "Broadcasting$who. Friends can find \"${hostName.ifBlank { "OpenTogether" }}\" in the Bedrock friends list."
                    }
                    is BroadcastNode.Status.Failed -> "Failed: ${s.message}"
                }
                Text(statusText, style = MaterialTheme.typography.bodyMedium)

                val code = deviceCode
                if (code != null) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("Microsoft sign-in required", style = MaterialTheme.typography.titleMedium)
                            Text("Open ${code.verificationUri} in a browser and enter this code:")
                            Text(code.userCode, style = MaterialTheme.typography.headlineSmall)
                        }
                    }
                }

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Log", style = MaterialTheme.typography.titleMedium)
                        log.takeLast(40).forEach { line ->
                            Text(
                                line,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                    }
                }
            }
        }
    }
}
