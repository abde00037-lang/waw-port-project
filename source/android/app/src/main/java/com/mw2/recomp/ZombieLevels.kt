package com.mw2.recomp

import java.io.File

/**
 * The zombie-levels mod's state file (`<game>/.zombie-levels`), written by the
 * runtime (runtime/waw_zombie_levels.cpp) while a zombies game runs with the
 * mod on: every zombie the player kills raises the level by one, and the game
 * screen shows it in green. `game=0` or a file gone stale says the game is no
 * longer at it, and the level goes off the screen.
 */
object ZombieLevels {

    /** What the file last said: the level, the best level ever, and whether it is still being played. */
    data class State(val level: Int, val kills: Int, val score: Int, val best: Int, val playing: Boolean, val ageMs: Long)

    /** How long after the last write the state still counts as the game's. */
    const val STALE_MS = 8_000L

    /** The state of [file], or null for nothing to show (missing, unreadable, or not playing). */
    fun read(file: File, nowMs: Long): State? {
        val ageMs = nowMs - file.lastModified()
        if (ageMs > STALE_MS) return null
        val level = value(file, "level") ?: return null
        val state = State(
            level = level,
            kills = value(file, "kills") ?: 0,
            score = value(file, "score") ?: 0,
            best = value(file, "best") ?: 0,
            playing = value(file, "game") == 1,
            ageMs = ageMs,
        )
        return if (state.playing && level > 0) state else null
    }

    /** The integer [key]'s value of the file's `key=value` lines, or null. */
    private fun value(file: File, key: String): Int? =
        try {
            file.readLines().firstOrNull { it.startsWith("$key=") }?.substringAfter('=')?.trim()?.toIntOrNull()
        } catch (_: Throwable) {
            null
        }
}
