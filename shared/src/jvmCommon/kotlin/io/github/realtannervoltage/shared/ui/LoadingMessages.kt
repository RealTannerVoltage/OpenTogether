package io.github.realtannervoltage.shared.ui

import kotlin.random.Random

/**
 * Things to say while the node is waking up. The common pool rolls on
 * every recomposition; the funny pool is rare because rarity is what
 * makes it funny. If you add to either, keep the energy up.
 */
internal object LoadingMessages {

    val common = listOf(
        "Waking the node up...",
        "Finding the server...",
        "Polishing the broadcast...",
        "Teaching the node to sing...",
        "Convincing Xbox Live to say hi...",
        "Rounding up the friends...",
        "Fluffing the antenna...",
        "Asking the server nicely...",
        "Warming up the pixels...",
        "Counting to three...",
    )

    val funny = listOf(
        "Teaching the modem to yodel...",
        "Asking the router to do a barrel roll...",
        "Convincing the packets to wear tiny hats...",
        "Bribing the DNS server with snacks...",
        "Making the ethernet cable do a little dance...",
        "Telling the server a joke. It laughed. Probably.",
        "Negotiating with the firewall... it's going okay.",
        "Waking up the router's other router...",
        "Asking the cloud if it's seen our packets...",
        "Teaching the printer to broadcast... wrong app, right energy.",
        "Convincing the Wi-Fi to believe in ourselves...",
        "Making a tiny hat for the network card...",
        "Asking the server to hurry up. It's trying its best.",
        "Teaching the modem some new tricks...",
        "Convincing the packets to travel light...",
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
