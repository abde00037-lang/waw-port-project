package com.mw2.recomp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/**
 * The zombie-levels mod's state file (runtime/waw_zombie_levels.cpp writes it,
 * GameActivity shows it in green): the level while a zombies game runs with the
 * mod on, nothing when the file is stale or says the game is over.
 */
class ZombieLevelsTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun stateFile(text: String): File = File(folder.root, ".zombie-levels").apply {
        writeText(text)
        setLastModified(System.currentTimeMillis())
    }

    @Test
    fun aPlayingGameShowsItsLevel() {
        val file = stateFile("level=7\nkills=7\nscore=900\nbest=12\ngame=1\n")
        val state = ZombieLevels.read(file, System.currentTimeMillis())
        assertEquals(7, state?.level)
        assertEquals(7, state?.kills)
        assertEquals(900, state?.score)
        assertEquals(12, state?.best)
        assertTrue(state!!.playing)
    }

    @Test
    fun aFileWithoutABestLineShowsNoBest() {
        val file = stateFile("level=2\nkills=2\nscore=640\ngame=1\n")
        assertEquals(0, ZombieLevels.read(file, System.currentTimeMillis())?.best)
    }

    @Test
    fun aGameThatEndedShowsNothing() {
        val file = stateFile("level=7\nkills=7\nscore=900\ngame=0\n")
        assertNull(ZombieLevels.read(file, System.currentTimeMillis()))
    }

    @Test
    fun aStaleFileShowsNothing() {
        val file = stateFile("level=3\nkills=3\nscore=680\ngame=1\n")
        val later = System.currentTimeMillis() + ZombieLevels.STALE_MS + 2_000
        assertNull(ZombieLevels.read(file, later))
    }

    @Test
    fun aMissingFileShowsNothing() {
        assertNull(ZombieLevels.read(File(folder.root, "not there"), System.currentTimeMillis()))
    }

    @Test
    fun aZeroLevelShowsNothing() {
        val file = stateFile("level=0\nkills=0\nscore=500\ngame=1\n")
        assertNull(ZombieLevels.read(file, System.currentTimeMillis()))
    }
}
