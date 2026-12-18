package io.github.realtannervoltage.shared.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Podcasts
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.io.File

/**
 * The tour never gets wider than this even on a 49 inch monitor. Google's
 * setup flows do the same centered-column thing and it simply works.
 */
private val oobeContentWidth = 560.dp

/** Small phones in landscape and desktop windows somebody shrank to a strip. */
private val oobeScrollBreakpoint = 480.dp

private enum class OobePage { Welcome, Tour, Look, Ready }

/**
 * The first-run welcome tour, shown instead of the main screen until it is
 * finished or skipped. The shape (big hero, one idea per page, dots) is the
 * part Google would cook up; the grassy green and the jokes are ours.
 * Lives in shared so both apps get it for free.
 */
@Composable
fun OobeScreen(baseDir: File) {
    var page by remember { mutableStateOf(OobePage.Welcome) }
    val pages = OobePage.entries
    val last = page == OobePage.Ready

    fun finish() = AppPreferences.update(baseDir) { it.copy(oobeDone = true) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val compact = maxWidth < oobeScrollBreakpoint
        val outerPadding = if (compact) 16.dp else 24.dp

        // A plain Box background paints the right pixels but hands no color
        // to the text, and Material3 text defaults to black when nobody
        // provides a content color. Surface does both, like the Scaffold
        // the main screen lives in.
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = outerPadding),
            ) {
                // dots dead center, skip tucked in the corner, no argument
                // between them because they never touch
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                ) {
                    PageDots(
                        count = pages.size,
                        active = page.ordinal,
                        modifier = Modifier.align(Alignment.Center),
                    )
                    if (!last) {
                        TextButton(
                            onClick = { finish() },
                            modifier = Modifier.align(Alignment.CenterEnd),
                        ) {
                            Text("Skip")
                        }
                    }
                }

                Crossfade(
                    targetState = page,
                    animationSpec = tween(250),
                    modifier = Modifier.weight(1f),
                ) { current ->
                    // weighted spacers instead of Arrangement.Center: a centered
                    // arrangement inside a scrollable column clips the top once
                    // the content outgrows a short window, spacers don't
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Spacer(modifier = Modifier.weight(1f))
                        Column(
                            modifier = Modifier
                                .widthIn(max = oobeContentWidth)
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            when (current) {
                                OobePage.Welcome -> WelcomePage()
                                OobePage.Tour -> TourPage()
                                OobePage.Look -> LookPage(baseDir)
                                OobePage.Ready -> ReadyPage()
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }

                Row(
                    modifier = Modifier
                        .widthIn(max = oobeContentWidth)
                        .fillMaxWidth()
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = if (compact) 12.dp else 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (page != OobePage.Welcome) {
                        OutlinedButton(
                            onClick = { page = pages[page.ordinal - 1] },
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp),
                        ) {
                            Text("Back")
                        }
                    }
                    Button(
                        onClick = {
                            if (last) {
                                finish()
                            } else {
                                page = pages[page.ordinal + 1]
                            }
                        },
                        shape = MaterialTheme.shapes.large,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                    ) {
                        Text(
                            when (page) {
                                OobePage.Welcome -> "Get started"
                                OobePage.Ready -> "Take me in"
                                else -> "Next"
                            },
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
        }
    }
}

/**
 * The big friendly circle every page leads with. Different container color
 * per page so swiping through feels like flipping through a picture book.
 */
@Composable
private fun Hero(icon: ImageVector, container: Color, content: Color) {
    Box(
        modifier = Modifier
            .size(132.dp)
            .clip(CircleShape)
            .background(container),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(60.dp),
        )
    }
}

@Composable
private fun WelcomePage() {
    Hero(
        icon = Icons.Rounded.Podcasts,
        container = MaterialTheme.colorScheme.primaryContainer,
        content = MaterialTheme.colorScheme.onPrimaryContainer,
    )
    Text(
        "OpenTogether",
        style = MaterialTheme.typography.headlineLarge,
        textAlign = TextAlign.Center,
    )
    Text(
        "Your ${deviceType()} is the server now.",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
    Text(
        "This app turns the device it runs on into a Minecraft Bedrock broadcast node. " +
            "Your server shows up right in the Friends list, nobody types an IP address on " +
            "the couch, and there are no subscriptions or ads. Ever.",
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun TourPage() {
    Hero(
        icon = Icons.Rounded.RocketLaunch,
        container = MaterialTheme.colorScheme.secondaryContainer,
        content = MaterialTheme.colorScheme.onSecondaryContainer,
    )
    Text(
        "Three steps. That's it.",
        style = MaterialTheme.typography.headlineMedium,
        textAlign = TextAlign.Center,
    )
    Step(
        Icons.Rounded.Dns,
        "Point it at your server",
        "Drop in the address and port of any Bedrock server. Home host, rented box, whatever you've got.",
    )
    Step(
        Icons.Rounded.PlayArrow,
        "Hit start broadcast",
        "The node wakes up on this device and publishes an Xbox Live session for it.",
    )
    Step(
        Icons.Rounded.Person,
        "Sign in with a code",
        "A URL and a code show up when needed. Open the URL anywhere, type the code in. " +
            "Your password never touches this device.",
    )
}

@Composable
private fun Step(icon: ImageVector, title: String, body: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LookPage(baseDir: File) {
    Hero(
        icon = Icons.Rounded.Palette,
        container = MaterialTheme.colorScheme.tertiaryContainer,
        content = MaterialTheme.colorScheme.onTertiaryContainer,
    )
    Text(
        "Pick a look",
        style = MaterialTheme.typography.headlineMedium,
        textAlign = TextAlign.Center,
    )
    Text(
        "Light, dark, or whatever the device feels like today. Changeable in Settings later, " +
            "like every other choice you're about to make.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
    val appSettings by AppPreferences.settings.collectAsState()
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
}

@Composable
private fun ReadyPage() {
    Hero(
        icon = Icons.Rounded.Check,
        container = MaterialTheme.colorScheme.primaryContainer,
        content = MaterialTheme.colorScheme.onPrimaryContainer,
    )
    Text(
        "That's the whole tour",
        style = MaterialTheme.typography.headlineMedium,
        textAlign = TextAlign.Center,
    )
    Text(
        "Head to Home, drop in a server, and hit start. If the broadcast needs a Microsoft " +
            "sign-in, the URL and code appear right on that screen.",
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

/**
 * One dot per page, the active one stretches into a little pill. Cheap to
 * draw, hard to look away from.
 */
@Composable
private fun PageDots(count: Int, active: Int, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(count) { index ->
            val isActive = index == active
            val dotWidth by animateDpAsState(if (isActive) 24.dp else 8.dp)
            val dotColor by animateColorAsState(
                if (isActive) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outline
                }
            )
            Box(
                modifier = Modifier
                    .width(dotWidth)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(dotColor),
            )
        }
    }
}
