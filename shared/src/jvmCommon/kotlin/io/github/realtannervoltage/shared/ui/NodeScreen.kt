package io.github.realtannervoltage.shared.ui

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAddAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.VideogameAsset
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import com.rtm516.mcxboxbroadcast.core.Constants
import io.github.realtannervoltage.shared.node.Accounts
import io.github.realtannervoltage.shared.node.NodeEngine
import io.github.realtannervoltage.shared.node.NodeSettings
import io.github.realtannervoltage.shared.node.loadNodeSettings
import io.github.realtannervoltage.shared.node.microsoftDeviceSignInUrl
import io.github.realtannervoltage.shared.node.saveNodeSettings
import java.io.File

private val gameModes = listOf("Survival", "Creative", "Adventure")

/**
 * At this width and up (tablets in landscape, desktop windows) the screen
 * splits into two columns instead of one long scroll.
 */
private val twoColumnBreakpoint = 840.dp

private val maxContentWidth = 1100.dp

private enum class NodeTab { Home, Settings, About }

/**
 * URLs that show up in log lines come from the engine, not the user, so
 * they get turned into real links instead of decoration.
 */
private val urlRegex = Regex("https?://\\S+")

/**
 * The one screen both apps show: node status, sign-in code, settings, and
 * the log. The host app wires up [startBroadcast] and [stopBroadcast]; on
 * Android that also kicks off the foreground service. [officialBuild] and
 * [appVersion] feed the About screen; null means the host couldn't tell.
 * [topBarModifier] lets the desktop app hand in a drag-the-window
 * modifier so the app bar drags like a real title bar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NodeScreen(
    baseDir: File,
    startBroadcast: (NodeSettings) -> Unit,
    stopBroadcast: () -> Unit,
    officialBuild: Boolean? = null,
    appVersion: String? = null,
    topBarModifier: Modifier = Modifier,
) {
    // first launch? the welcome tour is the whole app until it's done
    val appSettings by AppPreferences.settings.collectAsState()
    if (!appSettings.oobeDone) {
        OobeScreen(baseDir = baseDir)
        return
    }

    val saved = remember { loadNodeSettings(baseDir) }

    // Broadcast name comes from the signed-in gamertag, or a classic
    // Minecraft fallback when there's no account yet. World name mirrors
    // the server address and port, because that's what friends see.
    val fallbackNames = listOf("Steve", "Alex", "Herobrine")
    val activeAccount = remember { Accounts.active(baseDir) }
    val gamertag = activeAccount?.let { Accounts.gamertagOf(baseDir, it) }
    val defaultHostName = gamertag ?: fallbackNames.random()

    var remoteAddress by remember { mutableStateOf(saved.remoteAddress) }
    var remotePort by remember { mutableStateOf(saved.remotePort.toString()) }
    var hostName by remember { mutableStateOf(defaultHostName) }
    var worldName by remember {
        mutableStateOf(
            if (saved.remoteAddress.isNotBlank()) "${saved.remoteAddress}:${saved.remotePort}" else ""
        )
    }
    var gameMode by remember { mutableStateOf(saved.gameMode) }
    var maxPlayers by remember { mutableStateOf(saved.maxPlayers.toString()) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showLog by remember { mutableStateOf(false) }
    var tab by remember { mutableStateOf(NodeTab.Home) }

    // Keep the world name in sync with the server address and port.
    LaunchedEffect(remoteAddress, remotePort) {
        val addr = remoteAddress.trim()
        val port = remotePort.trim()
        worldName = if (addr.isNotBlank() && port.isNotBlank()) "$addr:$port" else ""
    }

    val status by NodeEngine.status.collectAsState()
    val deviceCode by NodeEngine.deviceCode.collectAsState()
    val log by NodeEngine.log.collectAsState()

    // If the broadcast signs in and reveals a gamertag, use it as the
    // broadcast name instead of the fallback.
    LaunchedEffect(status) {
        val gt = (status as? NodeEngine.Status.Running)?.gamertag
        if (!gt.isNullOrBlank()) {
            hostName = gt
        }
    }

    val running = status is NodeEngine.Status.Running || status is NodeEngine.Status.Starting

    fun currentSettings(): NodeSettings? {
        // Start from what's on disk so values changed in the Settings tab
        // (theme, experiments, version override, accounts) survive the
        // home tab's save instead of getting flattened by it.
        val settings = loadNodeSettings(baseDir).copy(
            remoteAddress = remoteAddress.trim(),
            remotePort = remotePort.toIntOrNull() ?: 0,
            hostName = hostName.trim(),
            worldName = worldName.trim(),
            gameMode = gameMode,
            maxPlayers = maxPlayers.toIntOrNull() ?: 0,
        )
        val error = settings.validate()
        validationError = error
        return if (error == null) settings else null
    }

    val statusBlock: @Composable ColumnScope.() -> Unit = {
        StatusCard(status, hostName)
        deviceCode?.let { code -> SignInCard(code) }
    }

    val settingsBlock: @Composable ColumnScope.() -> Unit = {
        SectionLabel("Server", Icons.Rounded.Dns)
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

        SectionLabel("Broadcast", Icons.Rounded.Podcasts)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                OutlinedTextField(
                    value = hostName,
                    onValueChange = {},
                    label = { Text("Broadcast name") },
                    singleLine = true,
                    enabled = false,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = worldName,
                    onValueChange = {},
                    label = { Text("World name") },
                    singleLine = true,
                    enabled = false,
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
            Text(
                it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Button(
                onClick = {
                    val settings = currentSettings() ?: return@Button
                    saveNodeSettings(baseDir, settings)
                    startBroadcast(settings)
                },
                enabled = !running,
                shape = MaterialTheme.shapes.large,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
            ) {
                Icon(
                    Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    "Start broadcast",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            OutlinedButton(
                onClick = stopBroadcast,
                enabled = running,
                shape = MaterialTheme.shapes.large,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error,
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp),
            ) {
                Icon(
                    Icons.Rounded.Stop,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    "Stop",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }

    val logBlock: @Composable ColumnScope.() -> Unit = {
        TextButton(onClick = { showLog = !showLog }) {
            Icon(
                Icons.Rounded.Terminal,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Text(if (showLog) "Hide log" else "Show log")
        }
        if (showLog) {
            LogCard(log)
        }
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        when (tab) {
                            NodeTab.Home -> "OpenTogether"
                            NodeTab.Settings -> "Settings"
                            NodeTab.About -> "About"
                        }
                    )
                },
                // the desktop app wraps this in a drag-the-window modifier,
                // so the app bar drags the window like a second title bar
                modifier = topBarModifier,
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == NodeTab.Home,
                    onClick = { tab = NodeTab.Home },
                    icon = { Icon(Icons.Rounded.Home, contentDescription = "Home") },
                    label = { Text("Home") },
                )
                NavigationBarItem(
                    selected = tab == NodeTab.Settings,
                    onClick = { tab = NodeTab.Settings },
                    icon = { Icon(Icons.Rounded.Settings, contentDescription = "Settings") },
                    label = { Text("Settings") },
                )
                NavigationBarItem(
                    selected = tab == NodeTab.About,
                    onClick = { tab = NodeTab.About },
                    icon = { Icon(Icons.Rounded.Info, contentDescription = "About") },
                    label = { Text("About") },
                )
            }
        },
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (tab == NodeTab.About) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = if (maxWidth >= twoColumnBreakpoint) 32.dp else 0.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = maxContentWidth)
                            .fillMaxWidth(),
                    ) {
                        AboutScreen(
                            officialBuild = officialBuild,
                            appVersion = appVersion,
                            baseDir = baseDir,
                        )
                    }
                }
            } else if (tab == NodeTab.Settings) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = if (maxWidth >= twoColumnBreakpoint) 32.dp else 0.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = maxContentWidth)
                            .fillMaxWidth(),
                    ) {
                        SettingsTab(
                            baseDir = baseDir,
                        )
                    }
                }
            } else {
                val twoColumns = maxWidth >= twoColumnBreakpoint
                val horizontalPadding = if (twoColumns) 32.dp else 20.dp

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = horizontalPadding, vertical = 8.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = maxContentWidth)
                            .fillMaxWidth()
                            .align(Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        if (twoColumns) {
                            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    statusBlock()
                                    logBlock()
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    settingsBlock()
                                }
                            }
                        } else {
                            statusBlock()
                            settingsBlock()
                            logBlock()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(
        modifier = Modifier.padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

/**
 * The little light next to the status headline. [pulse] makes it breathe,
 * which is the closest a status dot gets to looking busy.
 */
@Composable
private fun StatusDot(color: Color, pulse: Boolean) {
    val alpha = if (pulse) {
        val transition = rememberInfiniteTransition(label = "statusPulse")
        val pulsing by transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.3f,
            animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
            label = "statusPulseAlpha",
        )
        pulsing
    } else {
        1f
    }
    Box(
        modifier = Modifier
            .size(12.dp)
            .graphicsLayer(alpha = alpha)
            .background(color, CircleShape),
    )
}

@Composable
private fun SignInCard(code: NodeEngine.DeviceCode) {
    val uriHandler = LocalUriHandler.current
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Rounded.Key,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text("Microsoft sign-in", style = MaterialTheme.typography.titleMedium)
            }
            Text(
                "Open this URL in a browser (any device works) or tap it, and enter the code before it expires:",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        buildAnnotatedString {
                            withLink(urlLink(code.verificationUri)) { append(code.verificationUri) }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.Monospace,
                    )
                    Text(
                        code.userCode,
                        style = MaterialTheme.typography.headlineMedium,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
            Button(
                onClick = { uriHandler.openUri(microsoftDeviceSignInUrl(code.userCode)) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Text("Open in browser")
            }
        }
    }
}

/**
 * A tappable URL styled like one. Clicks land in the browser through the
 * default link handler, no per-platform wiring required.
 */
@Composable
private fun urlLink(url: String): LinkAnnotation.Url = LinkAnnotation.Url(
    url,
    TextLinkStyles(
        SpanStyle(
            color = MaterialTheme.colorScheme.primary,
            textDecoration = TextDecoration.Underline,
        ),
    ),
)

/**
 * Turns every engine-provided URL in a log line into a real link. User
 * typed stuff never flows through here, so nothing gets linkified by
 * accident.
 */
@Composable
private fun logLineWithLinks(line: String): AnnotatedString = buildAnnotatedString {
    var consumed = 0
    for (match in urlRegex.findAll(line)) {
        append(line.substring(consumed, match.range.first))
        withLink(urlLink(match.value)) { append(match.value) }
        consumed = match.range.last + 1
    }
    if (consumed < line.length) append(line.substring(consumed))
}

@Composable
private fun LogCard(log: List<String>) {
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
                    logLineWithLinks(line),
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

@Composable
private fun StatusCard(
    status: NodeEngine.Status,
    hostName: String,
) {
    val container = when (status) {
        is NodeEngine.Status.Running -> MaterialTheme.colorScheme.primaryContainer
        is NodeEngine.Status.Starting -> MaterialTheme.colorScheme.secondaryContainer
        is NodeEngine.Status.Failed -> MaterialTheme.colorScheme.errorContainer
        is NodeEngine.Status.Idle -> MaterialTheme.colorScheme.surfaceVariant
    }
    val onContainer = when (status) {
        is NodeEngine.Status.Running -> MaterialTheme.colorScheme.onPrimaryContainer
        is NodeEngine.Status.Starting -> MaterialTheme.colorScheme.onSecondaryContainer
        is NodeEngine.Status.Failed -> MaterialTheme.colorScheme.onErrorContainer
        is NodeEngine.Status.Idle -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val dot = when (status) {
        is NodeEngine.Status.Running -> MaterialTheme.colorScheme.primary
        is NodeEngine.Status.Starting -> MaterialTheme.colorScheme.tertiary
        is NodeEngine.Status.Failed -> MaterialTheme.colorScheme.error
        is NodeEngine.Status.Idle -> MaterialTheme.colorScheme.outline
    }

    // Rotate the loading message every few seconds while starting, so
    // the wait doesn't feel like a freeze. The funny ones are rare by
    // design, see LoadingMessages.
    var loadingMessage by remember { mutableStateOf(LoadingMessages.next()) }
    LaunchedEffect(status is NodeEngine.Status.Starting) {
        if (status is NodeEngine.Status.Starting) {
            while (true) {
                kotlinx.coroutines.delay(3000)
                loadingMessage = LoadingMessages.next()
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = container),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusDot(dot, pulse = status is NodeEngine.Status.Running || status is NodeEngine.Status.Starting)
                val headline = when (status) {
                    is NodeEngine.Status.Idle -> "Not broadcasting"
                    is NodeEngine.Status.Starting -> loadingMessage
                    is NodeEngine.Status.Running -> "On air"
                    is NodeEngine.Status.Failed -> "Something broke"
                }
                Text(headline, style = MaterialTheme.typography.headlineSmall)
            }
            val description = when (status) {
                is NodeEngine.Status.Idle ->
                    "Friends can't see you yet. Fill in the details below and start the broadcast."
                is NodeEngine.Status.Starting ->
                    "Complete the Microsoft sign-in below if it asks."
                is NodeEngine.Status.Running -> {
                    val who = status.gamertag?.let { "Signed in as $it. " } ?: ""
                    "$who Friends can find \"${hostName.ifBlank { "OpenTogether" }}\" in the Bedrock friends list."
                }
                is NodeEngine.Status.Failed -> status.message
            }
            Text(
                description,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Start,
                color = onContainer,
            )
        }
    }
}

/**
 * Accounts, theme, experiments, and the version override. Everything here
 * persists the moment it changes, so nothing on this tab depends on the
 * user remembering to press anything.
 */
@Composable
private fun SettingsTab(baseDir: File) {
    val appSettings by AppPreferences.settings.collectAsState()
    var accounts by remember { mutableStateOf(Accounts.list(baseDir)) }
    var activeAccount by remember { mutableStateOf(Accounts.active(baseDir)) }
    var showAddDialog by remember { mutableStateOf(false) }
    var deleteCandidate by remember { mutableStateOf<String?>(null) }
    var newAccountName by remember { mutableStateOf("") }

    val versionSaved = remember { loadNodeSettings(baseDir) }
    var versionText by remember { mutableStateOf(versionSaved.advertisedVersion) }
    var protocolText by remember {
        mutableStateOf(versionSaved.advertisedProtocol.takeIf { it > 0 }?.toString() ?: "")
    }
    var versionError by remember { mutableStateOf<String?>(null) }

    fun refreshAccounts() {
        accounts = Accounts.list(baseDir)
        activeAccount = Accounts.active(baseDir)
    }

    fun persistVersion(version: String, protocol: String): Boolean {
        val error = NodeSettings(advertisedVersion = version, advertisedProtocol = protocol.toIntOrNull() ?: 0)
            .validate()
        versionError = error
        if (error != null) return false
        saveNodeSettings(
            baseDir,
            loadNodeSettings(baseDir).copy(
                advertisedVersion = version.trim(),
                advertisedProtocol = protocol.toIntOrNull() ?: 0,
            ),
        )
        return true
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SectionLabel("Accounts", Icons.Rounded.Person)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    "Saved Microsoft accounts. The active one is what signs in on the next broadcast; " +
                        "switching while a broadcast runs does nothing until you stop and start again.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                if (accounts.isEmpty()) {
                    Text(
                        "No accounts yet. Add one and start a broadcast to sign in.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    accounts.forEachIndexed { index, name ->
                        if (index > 0) HorizontalDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    Accounts.setActive(baseDir, name)
                                    refreshAccounts()
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = activeAccount == name,
                                onClick = {
                                    Accounts.setActive(baseDir, name)
                                    refreshAccounts()
                                },
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(name, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    Accounts.gamertagOf(baseDir, name)?.let { "Gamertag: $it" }
                                        ?: if (Accounts.hasTokens(baseDir, name)) "signed in" else "not signed in yet",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { deleteCandidate = name }) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "Delete $name",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        newAccountName = ""
                        showAddDialog = true
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.PersonAddAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Add account")
                }
            }
        }

        SectionLabel("Appearance", Icons.Rounded.Palette)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    "Light or dark. System follows whatever the device is doing.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val themeOptions = listOf(
                    AppSettings.SYSTEM to Icons.Rounded.BrightnessAuto,
                    AppSettings.LIGHT to Icons.Rounded.LightMode,
                    AppSettings.DARK to Icons.Rounded.DarkMode,
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    themeOptions.forEachIndexed { index, (value, icon) ->
                        SegmentedButton(
                            selected = appSettings.theme == value,
                            onClick = { AppPreferences.update(baseDir) { it.copy(theme = value) } },
                            shape = SegmentedButtonDefaults.itemShape(index, themeOptions.size),
                            icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = {
                                Text(
                                    when (value) {
                                        AppSettings.LIGHT -> "Light"
                                        AppSettings.DARK -> "Dark"
                                        else -> "System"
                                    }
                                )
                            },
                        )
                    }
                }
                HorizontalDivider()
                OutlinedButton(
                    onClick = { AppPreferences.update(baseDir) { it.copy(oobeDone = false) } },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Rounded.RocketLaunch, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("Replay the welcome tour")
                }
            }
        }

        SectionLabel("Experiments", Icons.Rounded.Science)
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Enable experiments", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "Features that work but might bite. Currently: claiming to be a different Minecraft version.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = appSettings.experiments,
                        onCheckedChange = { enabled ->
                            AppPreferences.update(baseDir) { it.copy(experiments = enabled) }
                        },
                    )
                }
            }
        }

        if (appSettings.experiments) {
            SectionLabel("Minecraft version", Icons.Rounded.VideogameAsset)
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        "What the broadcast session says it is, so old clients don't hide the join button. " +
                            "The core normally advertises " +
                            Constants.BEDROCK_CODEC.minecraftVersion +
                            " (protocol " + Constants.BEDROCK_CODEC.protocolVersion + "). " +
                            "Wrong numbers here mean nobody can join, which is on you.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = versionText,
                        onValueChange = { versionText = it },
                        label = { Text("Minecraft version") },
                        placeholder = { Text("default") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = protocolText,
                        onValueChange = { protocolText = it.filter(Char::isDigit).take(5) },
                        label = { Text("Protocol number") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    versionError?.let {
                        Text(
                            it,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Button(
                            onClick = { persistVersion(versionText, protocolText) },
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Apply version")
                        }
                        OutlinedButton(
                            onClick = {
                                versionText = ""
                                protocolText = ""
                                persistVersion("", "")
                            },
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Use default")
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "The account signs in with a device code the next time you start a broadcast. " +
                            "Names are just labels for the saved profiles.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = newAccountName,
                        onValueChange = { newAccountName = it },
                        label = { Text("Account name") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (Accounts.add(baseDir, newAccountName)) {
                            refreshAccounts()
                            showAddDialog = false
                        }
                    },
                    enabled = Accounts.sanitize(newAccountName).isNotBlank(),
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    deleteCandidate?.let { name ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete $name?") },
            text = {
                Text(
                    "The saved sign-in tokens for this account get thrown out. " +
                        "You'd have to sign in again to use it.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        Accounts.delete(baseDir, name)
                        refreshAccounts()
                        deleteCandidate = null
                    },
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}
