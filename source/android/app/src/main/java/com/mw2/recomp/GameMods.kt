package com.mw2.recomp

import java.io.File
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream

/**
 * World at War's mods (docs/mods.md, runtime/kernel/files.cpp): the folders
 * of `<game>/mods` that `mods.txt` names are laid over the game's read-only
 * devices when the game starts — a change is in the game at its next run,
 * not in the one playing. The screen keeps `mods.txt` to the mods the player
 * turned on — a mod can stand beside another (the runtime reads every line,
 * and an earlier mod's file wins).
 *
 * A mod is a folder of the game's own files of the player's own — fastfiles,
 * textures, sounds, configs — and an `autoexec.cfg` of `set`/`seta` lines,
 * which the runtime queues for the title's console a few seconds in (after
 * the title's own config files have run, whose stock defaults would come
 * after an earlier command and reset what it set). This class is what the
 * screen writes and reads: the folders here, the one on, a mod installed
 * from a folder or a zip archive, one removed, and what a mod holds.
 */
object GameMods {

    const val MODS_TXT = "mods.txt"

    /** The name of the settings file a mod may hold: its `set`/`seta` lines run as the game starts. */
    const val AUTOEXEC = "autoexec.cfg"

    /** A command of autoexec.cfg, and the most of them one mod may hold. */
    private const val AUTOEXEC_MAX = 64
    private const val COMMAND_MAX = 190

    /** The mods folder of the game folder [gameDirectory] (`<game>/mods`). */
    fun root(gameDirectory: String): File = File(gameDirectory, "mods")

    /** A mod on the phone: its folder, and what it holds. */
    data class Mod(val name: String, val folder: File, val files: Int, val bytes: Long)

    /** The mods in [root], by name. A folder whose name mods.txt may not name is not listed. */
    fun list(root: File): List<Mod> =
        root.listFiles { file -> file.isDirectory }?.sortedBy { it.name.lowercase() }?.mapNotNull { folder ->
            val name = folder.name
            if (name.isEmpty() || name == "." || name == ".." || '/' in name || '\\' in name || name.startsWith(".")) null
            else Mod(name, folder, filesOf(folder), bytesOf(folder))
        }.orEmpty()

    private fun filesOf(folder: File): Int = folder.walkTopDown().count { it.isFile }
    private fun bytesOf(folder: File): Long = folder.walkTopDown().filter { it.isFile }.sumOf { it.length() }

    /** The one mod mods.txt names first, or null for none (no file, an empty one, or one of comments alone). */
    fun active(root: File): String? = activeAll(root).firstOrNull()

    /** The mods mods.txt names, in its order (a mod can stand beside another). */
    fun activeAll(root: File): List<String> =
        try {
            File(root, MODS_TXT).readLines().map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }
        } catch (_: IOException) {
            emptyList()
        }

    /**
     * Puts [names] (the mods on) into mods.txt, one a line, replacing what
     * was there; empty or null clears the file (a mod not listed is not
     * read, so this is what turns mods off). The file is staged whole and
     * takes the old one's place only when whole (and the old one goes first:
     * Windows' rename does not replace, rename(2) does, and Android's JDK is
     * rename(2)).
     */
    fun setActive(root: File, names: List<String>?) {
        root.mkdirs()
        val file = File(root, MODS_TXT)
        if (names.isNullOrEmpty()) {
            file.delete()
            return
        }
        // A name the runtime would not read as a folder's name (files.cpp
        // refuses one) is never written: the screen's mistake, not a mod.
        val lines = names.map { name ->
            if ('/' in name || '\\' in name || name == "." || name == ".." || name.startsWith(".")) {
                throw IOException(name)
            }
            name
        }.distinct()
        val staged = File(root, MODS_TXT + ".part")
        staged.writeText(lines.joinToString("\r\n", postfix = "\r\n"))
        file.delete()
        if (!staged.renameTo(file)) {
            staged.delete()
            throw IOException("mods.txt could not be written")
        }
    }

    /** A mod is a direct folder of [root] and its name is one mods.txt may hold. */
    private fun modFolder(root: File, name: String): File {
        if ('/' in name || '\\' in name || name == "." || name == ".." || name.startsWith(".") || name.isEmpty()) {
            throw IOException(name)
        }
        val folder = File(root, name)
        // One of the mods folder's own folders only: the game's files are no
        // screen's to remove.
        if (folder.canonicalFile.parentFile != root.canonicalFile) throw IOException(name)
        return folder
    }

    /**
     * Removes the mod [name] of [root] whole, folder and files. The game
     * reads what mods.txt names when it starts, so a mod removed while it is
     * on is gone at the game's next run (the screen says so).
     */
    fun remove(root: File, name: String): Boolean {
        val folder = modFolder(root, name)
        if (!folder.isDirectory) return false
        folder.walkTopDown().sortedByDescending { it.path }.forEach { it.delete() }
        return !folder.exists()
    }

    /** What installing said: the mod's name, how many files were copied, and what was skipped, with why. */
    class Installed(val name: String, val copied: Int, val skipped: List<String>)

    /** A source of a mod's files: a folder of them, or a zip archive. */
    sealed class Source {
        class Folder(val folder: File) : Source()
        class Zip(val zip: File) : Source()
    }

    /**
     * Installs [source] into [root] as a mod of its own, named by the folder
     * or the archive ([name] to say it). A `.gsc` is copied — World at War
     * runs no script compiler, and the game's own script is used; the log
     * says so. An executable (.xex/.exe/.dll/.so) is skipped and said: the
     * runtime takes the executables of the game folder, never a mod's.
     * [progress] says how many files have landed so far. Nothing is copied
     * for an archive that holds no file, or a folder that has none
     * ([IOException], "empty").
     */
    fun install(root: File, source: Source, name: String? = null, progress: (Int) -> Unit = {}): Installed {
        val mod = (name ?: when (source) {
            is Source.Folder -> source.folder.name
            is Source.Zip -> source.zip.name.removeSuffix(".zip").removeSuffix(".ZIP")
        }).trim().replace(Regex("[/\\\\]"), "_").ifEmpty { "mod" }
        val to = modFolder(root, mod).apply { mkdirs() }
        var copied = 0
        val skipped = mutableListOf<String>()
        val into = { relative: String -> File(to, relative) }
        when (source) {
            is Source.Folder -> source.folder.walkTopDown().sortedBy { it.path }.forEach { file ->
                if (!file.isFile) return@forEach
                copy(file.relativeTo(source.folder).path, into, skipped) { output ->
                    file.inputStream().use { input -> input.copyTo(output) }
                }?.let {
                    copied++
                    progress(copied)
                }
            }
            is Source.Zip -> {
                var seen = 0
                source.zip.inputStream().use { input ->
                    ZipInputStream(input).use { zip ->
                        while (true) {
                            val entry: ZipEntry = zip.nextEntry ?: break
                            seen++
                            val relative = entry.name.let { if (it.startsWith("./")) it.drop(2) else it }
                            // A zip's entry may say anywhere: a mod's file is
                            // under the mod, and `..` or a root stays out.
                            val safe = relative.replace('\\', '/').split('/').filter { it.isNotEmpty() && it != ".." && it != "." }
                            if (safe.isEmpty() || entry.isDirectory) continue
                            copy(safe.joinToString("/"), into, skipped) { output -> zip.copyTo(output) }?.let {
                                copied++
                                progress(copied)
                            }
                        }
                    }
                }
                if (copied == 0 && skipped.isEmpty() && seen > 0) throw IOException("empty")
            }
        }
        if (copied == 0 && skipped.isEmpty()) throw IOException("empty")
        return Installed(mod, copied, skipped)
    }

    /** Copies what [write] writes to the mod's [relative] path, executables out. The files copied, or null for one skipped. */
    private fun copy(relative: String, into: (String) -> File, skipped: MutableList<String>, write: (java.io.OutputStream) -> Unit): Int? {
        val lower = relative.substringAfterLast('/').lowercase()
        if (lower.endsWith(".xex") || lower.endsWith(".exe") || lower.endsWith(".dll") || lower.endsWith(".so")) {
            skipped.add(relative)
            return null
        }
        val target = into(relative)
        target.parentFile?.mkdirs()
        val part = File(target.path + ".part")
        try {
            part.outputStream().use { output -> write(output) }
            // The staged file replaces what was there: Windows' rename does
            // not replace (rename(2) does, and Android's JDK is rename(2)),
            // so what is there goes before.
            target.delete()
            if (!part.renameTo(target)) throw IOException("write failed")
            return 1
        } catch (_: Throwable) {
            try {
                part.delete()
            } catch (_: Throwable) {
            }
            skipped.add("$relative (could not be written)")
            return null
        }
    }

    /** What a mod holds, said: the fastfiles, the settings, the scripts that cannot run here, and its own files. */
    class Description(
        val files: Int, val bytes: Long,
        val fastfiles: Int, val configs: Int, val scripts: Int, val others: Int,
        val commands: Int, val readme: String?,
    )

    /**
     * Reads what [mod] holds, for the screen's details. [commands] is the
     * count of autoexec.cfg's `set`/`seta` lines — the runtime queues these
     * a few seconds in, after the title's own config files; [readme] is the
     * first lines of a readme.txt (or description.txt) the mod carries.
     */
    fun describe(mod: Mod): Description {
        var files = 0
        var fastfiles = 0
        var configs = 0
        var scripts = 0
        var others = 0
        var bytes = 0L
        mod.folder.walkTopDown().forEach { file ->
            if (!file.isFile) return@forEach
            files++
            bytes += file.length()
            val lower = file.name.lowercase()
            when {
                lower.endsWith(".ff") -> fastfiles++
                lower.endsWith(".cfg") -> configs++
                lower.endsWith(".gsc") || lower.endsWith(".gscbin") -> scripts++
                else -> others++
            }
        }
        return Description(files, bytes, fastfiles, configs, scripts, others, autoexecLines(mod.folder).size, readme(mod.folder))
    }

    /** The `set`/`seta` lines a mod's autoexec.cfg holds: what the runtime queues when the game starts. */
    fun autoexecLines(folder: File): List<String> {
        val file = File(folder, AUTOEXEC)
        if (!file.isFile) return emptyList()
        val lines = mutableListOf<String>()
        try {
            file.readLines().forEach { raw ->
                if (lines.size >= AUTOEXEC_MAX) return lines
                val line = raw.trim()
                if (line.isEmpty() || line.startsWith("#")) return@forEach
                if (line.startsWith("set ") || line.startsWith("seta ")) lines.add(line.take(COMMAND_MAX))
            }
        } catch (_: IOException) {
        }
        return lines
    }

    /** A mod's readme: the first lines of its readme.txt (or description.txt), or null. */
    private fun readme(folder: File): String? {
        val name = listOf("readme.txt", "readme", "description.txt", "info.txt")
            .firstOrNull { File(folder, it).isFile } ?: return null
        return try {
            File(folder, name).readLines().take(8).joinToString("\n").take(600).ifEmpty { null }
        } catch (_: IOException) {
            null
        }
    }
}
