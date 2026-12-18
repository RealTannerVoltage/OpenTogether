package io.github.realtannervoltage.shared.ui

import kotlin.random.Random

/**
 * Things to say while the node is waking up. The common pool rolls on
 * every recomposition; the funny pool is rare because rarity is what
 * makes it funny. If you add to either, keep the energy up.
 */
internal object LoadingMessages {

    val common = listOf(
        "Loading...",
        "Connecting to XBOX Live...",
        "Negotiating with Microsoft...",
        "Connecting...",
        "Preparing Broadcaster...",
        "Sending NetherNet packets...",
        "Getting XBOX identity..."
    )

    val funny = listOf(
        "Downloading hacks...",
        "Summoning Herobrine...",
        "Nuking 6b6t...",
        "Deleting System32...",
        "Larping 1.8.8...",
        "Adding lava casts...",
        "Summoning Clippy...",
        "Mining Diamonds...",
        "Mining Iron...",
        "Mining Netherite...",
        "Mining Emeralds..."
    )

    /** Pick a message. Funny ones show up roughly 1 in 8 times. */
    fun next(): String {
        return if (Random.Default.nextInt(8) == 0) {
            funny.random()
        } else {
            common.random()
        }
    }
}
