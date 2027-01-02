package com.mw2.recomp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * The mods (World at War): the folders in `mods/`, the one mod `mods.txt`
 * names, a mod installed from a folder or a zip archive, one removed, what a
 * mod holds, and the `set`/`seta` lines of its autoexec.cfg — the ones the
 * runtime queues when the game starts (files.cpp). One mod is on at a time.
 */
class ModsTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val root: File get() = File(folder.root, "mods")

    private fun mod(name: String, vararg files: String): File {
        val folder = File(root, name)
        files.forEach { file ->
            File(folder, file).parentFile?.mkdirs()
            File(folder, file).writeText("mod: $name/${file}")
        }
        return folder
    }

    private fun zipTo(file: File, vararg entries: Pair<String, String>) {
        ZipOutputStream(file.outputStream()).use { zip ->
            entries.forEach { (name, text) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(text.toByteArray())
                zip.closeEntry()
            }
        }
    }

    // ---- what is here ---------------------------------------------------------

    @Test
    fun theModsHereAreTheFoldersOfTheModsFolder() {
        mod("my_mod", "patch_mp.ff", "dvar_defaults.cfg")
        mod("another", "highmip/x.ff")
        File(root, "a_file.txt").writeText("not a mod")
        File(root, ".hidden").mkdirs()
        val mods = GameMods.list(root)
        assertEquals(listOf("another", "my_mod"), mods.map { it.name })
        assertEquals(2, mods.first { it.name == "my_mod" }.files)
        assertEquals(1, mods.first { it.name == "another" }.files)
        assertTrue(mods.all { it.bytes > 0 })
    }

    @Test
    fun aMissingFolderListsNothing() {
        assertTrue(GameMods.list(File(root, "not there")).isEmpty())
        assertNull(GameMods.active(File(root, "not there")))
    }

    // ---- the one mod on -------------------------------------------------------

    @Test
    fun nothingIsOnWithoutModsTxtOrACommentedOne() {
        assertNull(GameMods.active(root))
        root.mkdirs()
        File(root, "mods.txt").writeText("# nothing on\r\n\r\n")
        assertNull(GameMods.active(root))
    }

    @Test
    fun theModsTxtLineIsTheOneModOn() {
        mod("my_mod", "patch_mp.ff")
        GameMods.setActive(root, listOf("my_mod"))
        assertEquals("my_mod", GameMods.active(root))
        assertEquals(listOf("my_mod"), File(root, "mods.txt").readLines().filter { it.isNotBlank() })
    }

    @Test
    fun puttingAnotherModOnReplacesTheOneBefore() {
        GameMods.setActive(root, listOf("first"))
        GameMods.setActive(root, listOf("second"))
        assertEquals("second", GameMods.active(root))
    }

    @Test
    fun modsStandBesideEachOtherInModsTxt() {
        mod("zombie-levels", "readme.txt")
        mod("lite-graphics", "autoexec.cfg")
        GameMods.setActive(root, listOf("zombie-levels", "lite-graphics"))
        assertEquals(listOf("zombie-levels", "lite-graphics"), GameMods.activeAll(root))
        // Tapping an active row again turns it off beside the others.
        GameMods.setActive(root, listOf("zombie-levels", "lite-graphics") - "lite-graphics")
        assertEquals(listOf("zombie-levels"), GameMods.activeAll(root))
        assertEquals("zombie-levels\r\n", File(root, "mods.txt").readText())
    }

    @Test
    fun nothingOnIsNoModsTxtFile() {
        GameMods.setActive(root, listOf("my_mod"))
        GameMods.setActive(root, null as List<String>?)
        assertNull(GameMods.active(root))
        assertFalse(File(root, "mods.txt").isFile)
    }

    @Test
    fun aNameThatIsNoFolderNameIsNotWritten() {
        try {
            GameMods.setActive(root, listOf("a/b"))
            org.junit.Assert.fail("a path was written")
        } catch (_: IOException) {
        }
    }

    // ---- installing from a folder ---------------------------------------------

    @Test
    fun aModIsCopiedInWholeWithItsFolders() {
        val from = folder.newFolder("my mod")
        File(from, "dvar_defaults.cfg").writeText("seta x 1")
        File(from, "highmip/deep/x.ff").apply { parentFile.mkdirs() }.writeText("ff")
        val done = GameMods.install(root, GameMods.Source.Folder(from))
        assertEquals("my mod", done.name)
        assertEquals(2, done.copied)
        assertTrue(done.skipped.isEmpty())
        assertTrue(File(root, "my mod/dvar_defaults.cfg").isFile)
        assertTrue(File(root, "my mod/highmip/deep/x.ff").isFile)
        assertEquals(2, GameMods.list(root).single().files)
    }

    @Test
    fun anExecutableIsSkippedAndSaid() {
        val from = folder.newFolder("exe mod")
        File(from, "patch_mp.ff").writeText("ff")
        File(from, "default.xex").writeText("an executable")
        val done = GameMods.install(root, GameMods.Source.Folder(from))
        assertEquals(1, done.copied)
        assertEquals(listOf("default.xex"), done.skipped)
        assertFalse(File(root, "exe mod/default.xex").isFile)
    }

    @Test
    fun anEmptySourceCopiesNothingAndIsSaid() {
        val from = folder.newFolder("empty")
        try {
            GameMods.install(root, GameMods.Source.Folder(from))
            org.junit.Assert.fail("nothing was copied")
        } catch (_: IOException) {
        }
    }

    @Test
    fun anInstallOfTheSameNameLaysItsFilesOverWhatIsThere() {
        val from = folder.newFolder("my_mod")
        File(from, "new.ff").writeText("ff")
        GameMods.install(root, GameMods.Source.Folder(from))
        File(from, "new.ff").writeText("ff again")
        val again = GameMods.install(root, GameMods.Source.Folder(from))
        assertEquals(1, again.copied)
        assertEquals("ff again", File(root, "my_mod/new.ff").readText())
    }

    // ---- installing from a zip archive ----------------------------------------

    @Test
    fun aZipIsUnpackedWholeWithItsFoldersAndItsNameSays() {
        val zip = folder.newFile("my_zip_mod.zip")
        zipTo(zip, "patch_mp.ff" to "ff", "highmip/deep/x.ff" to "texture")
        val done = GameMods.install(root, GameMods.Source.Zip(zip))
        assertEquals("my_zip_mod", done.name)
        assertEquals(2, done.copied)
        assertTrue(File(root, "my_zip_mod/patch_mp.ff").isFile)
        assertTrue(File(root, "my_zip_mod/highmip/deep/x.ff").isFile)
    }

    @Test
    fun aZipEntryThatSaysAnywhereStaysInTheMod() {
        val zip = folder.newFile("escape.zip")
        zipTo(zip, "..\\escape.txt" to "out", "ok.ff" to "ff")
        val done = GameMods.install(root, GameMods.Source.Zip(zip))
        // The `..` is dropped and the entry lands inside the mod as escape.txt.
        assertEquals(2, done.copied)
        assertFalse(File(folder.root, "escape.txt").isFile)
        assertFalse(File(root, "escape.txt").isFile)
        assertTrue(File(root, "escape/ok.ff").isFile)
        assertTrue(File(root, "escape/escape.txt").isFile)
    }

    @Test
    fun aZipOfNoFileIsSaid() {
        val zip = folder.newFile("only_folders.zip")
        ZipOutputStream(zip.outputStream()).use { it.putNextEntry(ZipEntry("a/b/")); it.closeEntry() }
        try {
            GameMods.install(root, GameMods.Source.Zip(zip))
            org.junit.Assert.fail("nothing was copied")
        } catch (_: IOException) {
        }
    }

    // ---- removal --------------------------------------------------------------

    @Test
    fun aModIsRemovedWholeAndOnlyItsOwn() {
        mod("gone", "patch_mp.ff", "highmip/x.ff")
        mod("kept", "ui_mp.ff")
        assertTrue(GameMods.remove(root, "gone"))
        assertFalse(File(root, "gone").exists())
        assertTrue(File(root, "kept/ui_mp.ff").isFile)
        assertFalse(GameMods.remove(root, "gone"))
    }

    @Test
    fun aRemovalNeverLeavesTheModsFolder() {
        try {
            GameMods.remove(root, "..")
            org.junit.Assert.fail("the mods folder's parent was a mod")
        } catch (_: IOException) {
        }
        try {
            GameMods.remove(root, "a/b")
            org.junit.Assert.fail("a path was removed")
        } catch (_: IOException) {
        }
    }

    // ---- what a mod holds -----------------------------------------------------

    @Test
    fun aModIsDescribedByItsKindsItsCommandsAndItsReadme() {
        val folder = mod("full", "patch_mp.ff", "common_mp.ff", "dvar_defaults.cfg", "scripts/x.gsc", "readme.txt")
        File(folder, "autoexec.cfg").writeText(
            "# the mod's settings\r\nseta cg_drawFPS \"1\"\r\nset r_fullbright 0\r\nnot a command\r\n",
        )
        File(folder, "readme.txt").writeText("A mod of one's own.\nLine two.\n")
        val what = GameMods.describe(GameMods.list(root).single())
        assertEquals(6, what.files) // the five files and autoexec.cfg
        assertEquals(2, what.fastfiles)
        assertEquals(2, what.configs) // dvar_defaults.cfg and autoexec.cfg
        assertEquals(1, what.scripts)
        assertEquals(2, what.commands)
        assertTrue(what.readme!!.startsWith("A mod of one's own."))
    }

    @Test
    fun anAutoexecHoldsItsSetLinesOnlyAndACapOfThem() {
        val folder = File(root, "commands").apply { mkdirs() } // mod() makes no folder of zero files
        val many = (1..80).joinToString("\r\n") { "seta dvar$it $it" }
        File(folder, "autoexec.cfg").writeText("seta cg_drawFPS 1\r\n  # a comment  \r\n\r\nquit the game\r\n$many")
        val lines = GameMods.autoexecLines(folder)
        assertEquals("seta cg_drawFPS 1", lines.first())
        assertEquals(64, lines.size) // the cap, the one the runtime queues
        assertTrue(lines.none { it.startsWith("quit") })
    }

    @Test
    fun aModWithoutAnAutoexecHasNoCommands() {
        mod("plain", "patch_mp.ff")
        assertTrue(GameMods.autoexecLines(File(root, "plain")).isEmpty())
    }
}
