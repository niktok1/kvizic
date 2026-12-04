package io.ntole.kvizic.server.config

/**
 * The computer players that keep a public room waiting while the game is young: [rooms] is the most rooms
 * they host at once, 0 for none, and they open no new room, and leave the ones they have once nobody is in
 * them, while [offAtOnline] or more people are online, 0 for never.
 */
data class BotConfig(
    val rooms: Int = 0,
    val offAtOnline: Int = 0,
)
