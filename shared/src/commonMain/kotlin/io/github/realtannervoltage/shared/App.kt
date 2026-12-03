package io.github.realtannervoltage.shared

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun App(defaultHostUrl: String = "") {
    var hostUrl by remember { mutableStateOf(defaultHostUrl) }
    var controlToken by remember { mutableStateOf("") }
    var serverAddress by remember { mutableStateOf("") }
    var serverPort by remember { mutableStateOf("19132") }
    var hostName by remember { mutableStateOf("OpenTogether") }
    var worldName by remember { mutableStateOf("Minecraft Server") }
    var gameMode by remember { mutableStateOf("Survival") }
    var maxPlayers by remember { mutableStateOf("20") }
    var status by remember { mutableStateOf<BroadcastStatus?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    MaterialTheme(colorScheme = darkColorScheme()) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("OpenTogether", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Manage a headless MCXboxBroadcast host. Sign-in and Xbox session management run on that host.",
                    style = MaterialTheme.typography.bodyMedium,
                )

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Host connection", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = hostUrl,
                            onValueChange = { hostUrl = it },
                            label = { Text("Host URL (HTTPS recommended)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = controlToken,
                            onValueChange = { controlToken = it },
                            label = { Text("Control token") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(
                                enabled = !busy,
                                onClick = {
                                    runRemoteAction(
                                        hostUrl,
                                        controlToken,
                                        scope,
                                        { busy = it },
                                        { error = it },
                                    ) { client ->
                                        client.config()?.let { saved ->
                                            serverAddress = saved.remoteAddress
                                            serverPort = saved.remotePort.toString()
                                            hostName = saved.hostName
                                            worldName = saved.worldName
                                            gameMode = saved.gameMode
                                            maxPlayers = saved.maxPlayers.toString()
                                        }
                                        status = client.status()
                                    }
                                },
                            ) {
                                Text("Connect")
                            }
                            status?.let {
                                Column(verticalArrangement = Arrangement.Center) {
                                    Text(if (it.running) "Broadcast running" else "Broadcast stopped")
                                    Text(it.message, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Broadcast settings", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = serverAddress,
                            onValueChange = { serverAddress = it },
                            label = { Text("Bedrock server address") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = serverPort,
                                onValueChange = { serverPort = it.filter(Char::isDigit).take(5) },
                                label = { Text("Port") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = maxPlayers,
                                onValueChange = { maxPlayers = it.filter(Char::isDigit).take(3) },
                                label = { Text("Max players") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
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
                    }
                }

                if (error != null) {
                    Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
                }
                if (busy) {
                    CircularProgressIndicator()
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        enabled = !busy,
                        onClick = {
                            runRemoteAction(
                                hostUrl,
                                controlToken,
                                scope,
                                { busy = it },
                                { error = it },
                            ) { client ->
                                client.saveConfig(readConfig(serverAddress, serverPort, hostName, worldName, gameMode, maxPlayers))
                                status = client.status()
                            }
                        },
                    ) {
                        Text("Save")
                    }
                    Button(
                        enabled = !busy,
                        onClick = {
                            runRemoteAction(
                                hostUrl,
                                controlToken,
                                scope,
                                { busy = it },
                                { error = it },
                            ) { client ->
                                client.saveConfig(readConfig(serverAddress, serverPort, hostName, worldName, gameMode, maxPlayers))
                                status = client.start()
                            }
                        },
                    ) {
                        Text("Start broadcast")
                    }
                    Button(
                        enabled = !busy,
                        onClick = {
                            runRemoteAction(
                                hostUrl,
                                controlToken,
                                scope,
                                { busy = it },
                                { error = it },
                            ) { client -> status = client.stop() }
                        },
                    ) {
                        Text("Stop")
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

private fun readConfig(
    serverAddress: String,
    serverPort: String,
    hostName: String,
    worldName: String,
    gameMode: String,
    maxPlayers: String,
): BroadcastConfig = BroadcastConfig(
    remoteAddress = serverAddress.trim(),
    remotePort = serverPort.toIntOrNull() ?: 0,
    hostName = hostName.trim(),
    worldName = worldName.trim(),
    gameMode = gameMode.trim(),
    maxPlayers = maxPlayers.toIntOrNull() ?: 0,
)

private fun runRemoteAction(
    hostUrl: String,
    token: String,
    scope: CoroutineScope,
    setBusy: (Boolean) -> Unit,
    setError: (String?) -> Unit,
    action: suspend (BroadcastApiClient) -> Unit,
) {
    scope.launch {
        setBusy(true)
        setError(null)
        try {
            action(BroadcastApiClient(hostUrl, token))
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: Exception) {
            setError(exception.message ?: "Request failed.")
        } finally {
            setBusy(false)
        }
    }
}
