package com.mw2.recomp

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.text.format.Formatter
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import java.io.File
import java.io.IOException
import java.util.Locale
import kotlin.concurrent.thread

/**
 * The mods screen (World at War): the mods in `game/mods` as rows, any of
 * them on beside the others (GameMods), a mod installed in whole from the phone's storage (a
 * folder or a zip archive), a mod's details and its removal on a long press.
 * The game reads what is on when it starts (runtime/kernel/files.cpp), so a
 * change made here is in the game at its next run — what the status card and
 * the hint say; a mod's autoexec.cfg of `set`/`seta` lines runs then too.
 */
class ModsActivity : PadActivity() {

    private lateinit var status: TextView
    private lateinit var list: ListView
    private lateinit var empty: View
    private lateinit var folderChip: TextView
    private lateinit var installFolder: Button

    private var mods: List<GameMods.Mod> = emptyList()
    private var active: List<String> = emptyList()
    private var loading = false

    /** What refresh the screen is on: an older read's answer does not replace a newer one's. */
    private var generation = 0

    private val adapter = object : BaseAdapter() {
        override fun getCount(): Int = mods.size + 1 // the first row: no mod on
        override fun getItem(position: Int): Any? = null
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: layoutInflater.inflate(R.layout.item_mod, parent, false)
            val dot = view.findViewById<View>(R.id.mod_row_dot)
            val name = view.findViewById<TextView>(R.id.mod_row_name)
            val meta = view.findViewById<TextView>(R.id.mod_row_meta)
            if (position == 0) {
                name.text = getString(R.string.mods_screen_no_mod)
                meta.text = getString(R.string.mods_screen_no_mod_meta)
            } else {
                val mod = mods[position - 1]
                name.text = mod.name
                meta.text = getString(
                    R.string.mods_screen_kind,
                    mod.files,
                    Formatter.formatShortFileSize(this@ModsActivity, mod.bytes),
                )
            }
            // The mods mods.txt names are the rows whose dot is filled (a
            // mod can stand beside another). A name with no folder here
            // (mods.txt of an older install) is said in the status card, and
            // no row is filled for it.
            val on = if (position == 0) active.isEmpty() else mods[position - 1].name in active
            dot.setBackgroundResource(if (on) R.drawable.mod_dot_on else R.drawable.mod_dot_off)
            view.background = if (on) getDrawable(R.drawable.bg_card_selected) else getDrawable(R.drawable.bg_card)
            return view
        }
    }

    private val pickFolder = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        picked(result) { path ->
            val file = File(path)
            if (file.isDirectory) installFrom(GameMods.Source.Folder(file))
            else if (path.lowercase(Locale.US).endsWith(".zip")) installFrom(GameMods.Source.Zip(file))
            else said(getString(R.string.mods_screen_pick_folder_or_zip))
        }
    }

    private fun picked(result: androidx.activity.result.ActivityResult, take: (String) -> Unit) {
        if (result.resultCode != Activity.RESULT_OK) return
        val path = result.data?.getStringExtra(FileBrowserActivity.EXTRA_PATH) ?: return
        take(path)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mods)
        title = getString(R.string.entry_mods)
        status = findViewById(R.id.mods_status)
        list = findViewById(R.id.mods_list)
        empty = findViewById(R.id.mods_empty)
        folderChip = findViewById(R.id.mods_folder)
        installFolder = findViewById(R.id.mods_install)

        list.adapter = adapter
        list.setOnItemClickListener { _, _, position, _ ->
            val name = if (position == 0) null else mods.getOrNull(position - 1)?.name ?: return@setOnItemClickListener
            select(name)
        }
        // A mod's details, and its removal, on a long press: the row's files
        // by kind, the autoexec's commands, a readme the mod carries.
        list.setOnItemLongClickListener { _, _, position, _ ->
            val mod = mods.getOrNull(position - 1) ?: return@setOnItemLongClickListener false
            details(mod)
            true
        }
        // A folder of files, or a zip archive: the browser names either, and
        // the install takes the one it got. The archives extra is what makes
        // a .zip a pickable file in the browser -- without it the browser
        // lists folders and disc images alone.
        installFolder.setOnClickListener {
            pickFolder.launch(
                Intent(this, FileBrowserActivity::class.java)
                    .putExtra(FileBrowserActivity.EXTRA_ARCHIVES, true),
            )
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    /** What is in the mods folder now, and which one mods.txt names. Read off the main thread: a mod can be a tree of very many files. */
    private fun refresh() {
        if (loading) return
        loading = true
        val mine = ++generation
        val gameDirectory = gameDirectory()
        thread {
            val root = GameMods.root(gameDirectory)
            root.mkdirs()
            val mods = GameMods.list(root)
            val active = GameMods.activeAll(root)
            runOnUiThread {
                loading = false
                if (mine != generation) return@runOnUiThread
                this.mods = mods
                this.active = active
                empty.visibility = if (mods.isEmpty()) View.VISIBLE else View.GONE
                adapter.notifyDataSetChanged()
                // The chip says where the mods are, as the game folder is (the
                // game folder's own name, or another the player set).
                val gameName = File(gameDirectory).name.ifEmpty { "game" }
                folderChip.text = "$gameName\\mods"
                val activeLine = when {
                    active.isEmpty() -> getString(R.string.mods_screen_none)
                    mods.none { it.name in active } -> getString(R.string.mods_screen_missing, active.joinToString(", "))
                    else -> getString(R.string.mods_screen_active, active.joinToString(", "))
                }
                status.text = activeLine + "\n" + getString(R.string.mods_screen_restart)
            }
        }
    }

    private fun gameDirectory(): String =
        Prefs(this).gameDirectory.ifEmpty {
            File(getExternalFilesDir(null) ?: filesDir, "game").absolutePath
        }

    /** Toggles [name] in mods.txt (a tap turns a mod on beside the others, or off); null turns them all off. */
    private fun select(name: String?) {
        val current = GameMods.activeAll(GameMods.root(gameDirectory()))
        val next = when {
            name == null -> emptyList()
            name in current -> current - name
            else -> current + name
        }
        try {
            GameMods.setActive(GameMods.root(gameDirectory()), next)
        } catch (error: IOException) {
            said(getString(R.string.install_failed, error.message ?: ""))
            return
        }
        refresh()
    }

    /** Copies [source] into the mods folder as a mod of its own, off the main thread, with the count said as it goes. */
    private fun installFrom(source: GameMods.Source) {
        val working = PadScreens.dialog(this)
            .setTitle(R.string.install_mods)
            .setMessage(getString(R.string.mods_screen_installing, 0))
            .setCancelable(false)
            .show()
        thread {
            val result = try {
                val done = GameMods.install(GameMods.root(gameDirectory()), source) { count ->
                    runOnUiThread { working.setMessage(getString(R.string.mods_screen_installing, count)) }
                }
                getString(
                    R.string.mods_screen_installed_into, done.name, done.copied,
                ) + if (done.skipped.isEmpty()) "" else "\n" + getString(
                    R.string.mods_skipped, done.skipped.joinToString("\n"),
                )
            } catch (empty: IOException) {
                if (empty.message == "empty") getString(R.string.mods_screen_empty_source)
                else getString(R.string.install_failed, empty.message ?: "")
            } catch (error: Throwable) {
                getString(R.string.install_failed, error.message ?: "")
            }
            runOnUiThread {
                // No generation guard here: the result is an event, not the
                // screen's state, and the screen's own onResume has run since
                // the browser answered (a result arrives before onResume),
                // so `mine` never matches and a guarded dismissal would leave
                // the copying dialog up forever. refresh() guards itself.
                working.dismiss()
                said(result)
                refresh()
            }
        }
    }

    /** A mod's details, and its removal: the files by kind, the autoexec's commands, a readme the mod carries. */
    private fun details(mod: GameMods.Mod) {
        val what = GameMods.describe(mod)
        val text = buildString {
            append(getString(R.string.mods_screen_details_files, what.files, Formatter.formatShortFileSize(this@ModsActivity, what.bytes)))
            append("\n")
            append(getString(R.string.mods_screen_details_kinds, what.fastfiles, what.configs + what.others))
            if (what.scripts > 0) {
                append("\n")
                append(getString(R.string.mods_screen_details_gsc, what.scripts))
            }
            append("\n")
            append(getString(R.string.mods_screen_details_commands, what.commands))
            what.readme?.let {
                append("\n\n")
                append(getString(R.string.mods_screen_details_readme))
                append("\n")
                append(it)
            }
        }
        PadScreens.dialog(this)
            .setTitle(getString(R.string.mods_screen_details_title, mod.name))
            .setMessage(text)
            .setPositiveButton(R.string.close, null)
            .setNegativeButton(R.string.mods_screen_delete) { _, _ ->
                PadScreens.dialog(this)
                    .setTitle(getString(R.string.mods_screen_delete))
                    .setMessage(getString(R.string.mods_screen_delete_confirm, mod.name))
                    .setPositiveButton(R.string.mods_screen_delete) { _, _ ->
                        try {
                            GameMods.remove(GameMods.root(gameDirectory()), mod.name)
                            if (mod.name in active) GameMods.setActive(GameMods.root(gameDirectory()), active - mod.name)
                            refresh()
                        } catch (error: IOException) {
                            said(getString(R.string.install_failed, error.message ?: ""))
                        }
                    }
                    .setNegativeButton(R.string.close, null)
                    .show()
            }
            .show()
    }

    private fun said(message: String) {
        PadScreens.dialog(this)
            .setTitle(R.string.install_mods)
            .setMessage(message)
            .setPositiveButton(R.string.close, null)
            .show()
    }
}
