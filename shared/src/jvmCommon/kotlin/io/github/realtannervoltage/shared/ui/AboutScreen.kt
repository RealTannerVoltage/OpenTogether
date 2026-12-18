package io.github.realtannervoltage.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.io.File

/**
 * The About screen: what this app is, the license, and whether the build
 * you're running actually came off the project's release key. The host app
 * does the signature check and hands the verdict over as [officialBuild]
 * (null means it couldn't even read the signature). Credits come from the
 * GitHub contributor list, cached on disk in [baseDir], with a built-in
 * fallback crew for when GitHub is unreachable.
 */
@Composable
fun AboutScreen(
    officialBuild: Boolean?,
    appVersion: String?,
    baseDir: File,
) {
    val credits by produceState(Credits.defaults, baseDir) {
        value = Credits.load(baseDir)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("OpenTogether", style = MaterialTheme.typography.headlineMedium)
            Text(
                appVersion?.let { "version $it" } ?: "the free Bedrock broadcaster",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.elevatedCardColors(
                containerColor = when (officialBuild) {
                    true -> MaterialTheme.colorScheme.primaryContainer
                    false -> MaterialTheme.colorScheme.tertiaryContainer
                    null -> MaterialTheme.colorScheme.surfaceVariant
                },
            ),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val (title, body) = when (officialBuild) {
                    true -> "Official build" to
                        "The signature matches the project's official release key. You're running the real thing."
                    false -> "Unofficial build" to
                        "The signature doesn't match the official release key. It works exactly the same, but nobody vouches for what's inside."
                    null -> "Signature unknown" to
                        "Couldn't read the signing certificate on this platform, so the build can't be verified."
                }
                Text(title, style = MaterialTheme.typography.headlineSmall)
                Text(
                    body,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("What is this thing", style = MaterialTheme.typography.titleMedium)
                Text(
                    "OpenTogether turns this device into an MCXboxBroadcast node: it publishes an Xbox Live " +
                        "session so your Bedrock server shows up in friends' lists, and relays joins straight " +
                        "to the server. Free, ad-free, and it runs on the phone already in your pocket or the computer on your desk.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Links", style = MaterialTheme.typography.titleMedium)
                Text(
                    "github.com/RealTannerVoltage/OpenTogether",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                )
                Text(
                    "github.com/MCXboxBroadcast/Broadcaster (the engine inside)",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("License", style = MaterialTheme.typography.titleMedium)
                Text(
                    "GPL-3.0, all of it. The vendored MCXboxBroadcast core keeps its upstream GPL-3.0 license " +
                        "too. You have the four freedoms; the source is right there.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Credits", style = MaterialTheme.typography.titleMedium)
                credits.forEach { credit ->
                    Text(
                        buildString {
                            append(credit.login)
                            credit.contributions?.let { append("  ·  $it commits") }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = if (credit.contributions != null) FontFamily.Monospace else null,
                    )
                }
            }
        }

        Text(
            "Daily builds by github-actions[bot], who never complains.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
        )
    }
}
