package com.mw2.recomp

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.format.Formatter
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.ListView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import java.io.IOException
import kotlin.concurrent.thread

/**
 * Add DLC: the player's own map packs and title update, copied off their
 * console's hard disk (docs/dlc.md), chosen as a folder (the console's
 * Content\0000000000000000\4156081C, or wherever the files were put) or as
 * files, and copied into the dlc folder (Dlc.kt). Lists what is there as
 * cards (item_dlc.xml: the kind's badge, the name, the kind and size, and a
 * map pack's marker); a long press removes one.
 *
 * The map packs are for the game the title update makes, whose game code is
 * built from the player's disc and that update: once the update's package is
 * here the build starts by itself, on this device and in the background
 * (GameBuild.kt, GameBuildService.kt), and this screen says how far it is.
 */
class DlcActivity : PadActivity() {

    private lateinit var status: TextView
    private lateinit var list: ListView
    private lateinit var listHeading: TextView
    private lateinit var empty: View
    private lateinit var progress: ProgressBar
    private lateinit var addFolder: Button
    private lateinit var addFiles: Button
    private lateinit var build: Button
    private var packages: List<Dlc.Package> = emptyList()

    /** The marker file of a map pack (dlcmappack1.id), by path, length and time: read once, not at every refresh. */
    private val markers = HashMap<String, String?>()

    /** The blocks of the packages here are being read against their hashes (Dlc.verify), in the background. */
    @Volatile
    private var checking = false

    /** The packages looked at in this run of the screen, by path, length and time: one that could not be read is not tried again at every refresh. */
    private val attempted = HashSet<String>()

    @Volatile
    private var cancelled = false

    /** While the game code is being built: its progress, said again every two seconds. */
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            refresh()
        }
    }

    private val pickFolder = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@registerForActivityResult
        val tree = result.data?.data ?: return@registerForActivityResult
        add { Dlc.filesUnder(this, tree) }
    }

    private val pickFiles = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@registerForActivityResult
        val data = result.data ?: return@registerForActivityResult
        val chosen = ArrayList<Uri>()
        data.clipData?.let { clip -> (0 until clip.itemCount).mapTo(chosen) { clip.getItemAt(it).uri } }
        if (chosen.isEmpty()) data.data?.let { chosen.add(it) }
        add { chosen.map { Dlc.single(this, it) } }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dlc)
        title = getString(R.string.dlc_title)
        status = findViewById(R.id.dlc_status)
        list = findViewById(R.id.dlc_list)
        listHeading = findViewById(R.id.dlc_list_heading)
        empty = findViewById(R.id.dlc_empty)
        progress = findViewById(R.id.dlc_progress)
        addFolder = findViewById(R.id.dlc_add_folder)
        addFiles = findViewById(R.id.dlc_add_files)
        build = findViewById(R.id.dlc_build)
        findViewById<TextView>(R.id.dlc_folder).text = "Content\\0000000000000000\\${Dlc.consoleFolder}"
        build.setOnClickListener {
            GameBuildService.start(this, automatic = false)
            refresh()
        }
        findViewById<TextView>(R.id.dlc_hint).text =
            getString(if (Dlc.takesUpdate) R.string.dlc_hint_update else R.string.dlc_hint, Dlc.consoleFolder)

        addFolder.setOnClickListener { pickFolder.launch(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)) }
        addFiles.setOnClickListener {
            // The console's packages have no extension and no type a picker knows.
            pickFiles.launch(
                Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
                    .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true),
            )
        }
        list.setOnItemLongClickListener { _, _, position, _ ->
            val item = packages[position]
            PadScreens.dialog(this)
                .setTitle(item.header.name)
                .setMessage(getString(R.string.dlc_remove_ask, item.file.length() / 1e9))
                .setPositiveButton(R.string.dlc_remove) { _, _ ->
                    Dlc.remove(this, item)
                    refresh()
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
            true
        }
        refresh()
    }

    override fun onResume() {
        super.onResume()
        // A build that waited for the player's answer about the toolchain package, or that the system ended.
        GameBuildService.resumeIfInterrupted(this)
        refresh()
    }

    override fun onPause() {
        handler.removeCallbacks(tick)
        super.onPause()
    }

    override fun onDestroy() {
        cancelled = true
        super.onDestroy()
    }

    private fun refresh() {
        TitleUpdate.refresh(this)
        packages = Dlc.installed(this)
        startChecking()
        val packs = packages.count { !it.header.update }
        val buildable = TitleUpdate.codeMissing && GameBuild.offered(this)
        val state = GameBuildService.State(this)
        val building = buildable && (state.wanted || GameBuild.progress.running)
        // The system's picker hands its answer over before this screen is
        // resumed, and a resume looks again: a copy under way keeps its word.
        status.text = if (progress.visibility == View.VISIBLE) getString(R.string.dlc_copying) else statusMessage(packs, buildable, building, state) +
            packsMissing(packages) + paragraph(Dlc.refused(this)) + checkingLine()
        build.visibility = if (buildable && !building) View.VISIBLE else View.GONE
        handler.removeCallbacks(tick)
        if (building) handler.postDelayed(tick, 2000)
        list.adapter = PackageAdapter(packages)
        empty.visibility = if (packages.isEmpty()) View.VISIBLE else View.GONE
        listHeading.text = getString(R.string.dlc_installed_heading) + if (packages.isEmpty()) "" else "  ·  ${packages.size}"
    }

    /**
     * What the card at the start of the screen says of the packages here: the
     * disc's executables read the packs themselves, or the title update makes
     * the game and its code is built, being built, missing or here. World at
     * War's says the campaign and the multiplayer (both are the update's); the
     * other games' wording is theirs.
     */
    private fun statusMessage(packs: Int, buildable: Boolean, building: Boolean, state: GameBuildService.State): String {
        val waw = Title.isWaw
        return when {
            packages.isEmpty() -> getString(R.string.dlc_none)
            // The disc's executables read the packs themselves. Modern Warfare 3's
            // were played from real ones; the other two games' never were (docs/dlc.md).
            !Dlc.takesUpdate -> getString(
                when {
                    !Title.isMw3 -> R.string.dlc_packs_untested
                    Dlc.levels(this).isNotEmpty() -> R.string.dlc_packs_ready_levels
                    else -> R.string.dlc_packs_ready
                },
                packs,
            )
            TitleUpdate.ready -> getString(if (waw) R.string.dlc_ready_waw else R.string.dlc_ready, packs)
            building -> getString(
                if (waw) R.string.dlc_building_waw else R.string.dlc_building, packs,
                if (ToolchainInstall.confirmation != null) getString(R.string.update_code_confirm)
                else GameBuildService.describe(this, GameBuild.progress),
            )
            buildable && state.error.isNotEmpty() -> getString(if (waw) R.string.dlc_build_failed_waw else R.string.dlc_build_failed, packs, state.error)
            TitleUpdate.codeMissing -> getString(
                if (waw) R.string.dlc_code_missing_waw else R.string.dlc_code_missing,
                packs, getString(R.string.setup_command),
            )
            // A game that is nothing without its update counts its packs before the update is here.
            TitleUpdate.updateMissing -> getString(if (waw) R.string.dlc_update_missing_waw else R.string.dlc_update_missing, packs)
            // Everything but a Compatibility Pack: the note below is the whole of it.
            TitleUpdate.missingPacks.isNotEmpty() -> getString(R.string.dlc_update_here, packs)
            else -> getString(if (waw) R.string.dlc_update_missing_waw else R.string.dlc_update_missing, packs)
        }
    }

    /**
     * The marker file at the root of a map pack (dlcmappack1.id and the like),
     * read once per file: the title update names its packs by it, and the
     * card shows it under the name. Null for a title update and a package
     * without one.
     */
    private fun markerOf(item: Dlc.Package): String? {
        if (item.header.update) return null
        val key = "${item.file.path}|${item.file.length()}|${item.file.lastModified()}"
        return markers.getOrPut(key) {
            StfsPackage.rootFiles(item.file).firstOrNull { it.endsWith(".id", ignoreCase = true) }
        }
    }

    /** The packages as cards: a badge for the kind, the name, the kind and size, and a map pack's marker. */
    private inner class PackageAdapter(private val rows: List<Dlc.Package>) : BaseAdapter() {
        override fun getCount(): Int = rows.size
        override fun getItem(position: Int): Dlc.Package = rows[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = convertView ?: layoutInflater.inflate(R.layout.item_dlc, parent, false)
            val item = rows[position]
            val update = item.header.update
            val badge = view.findViewById<TextView>(R.id.dlc_row_badge)
            badge.text = getString(if (update) R.string.dlc_badge_update else R.string.dlc_badge_pack)
            badge.setBackgroundResource(if (update) R.drawable.bg_badge_update else R.drawable.bg_badge_pack)
            badge.setTextColor(getColor(if (update) R.color.dlc_badge_update_text else R.color.dlc_badge_pack_text))
            view.findViewById<TextView>(R.id.dlc_row_name).text = item.header.name.ifEmpty { item.file.name }
            val kind = getString(if (update) R.string.dlc_kind_update else R.string.dlc_kind_pack)
            val size = Formatter.formatShortFileSize(this@DlcActivity, item.file.length())
            view.findViewById<TextView>(R.id.dlc_row_meta).text = "$kind  ·  $size"
            val marker = view.findViewById<TextView>(R.id.dlc_row_marker)
            val name = markerOf(item)
            marker.text = name.orEmpty()
            marker.visibility = if (name == null) View.GONE else View.VISIBLE
            return view
        }
    }

    /**
     * Whether the packages have been read to their ends against their own
     * hashes: the header's check does not see a block that broke, and a
     * package that passed it has been played with from a card that failed.
     * Said while it goes on, and once it has come to its end with nothing
     * wrong (a damaged package is told by [Dlc.refused]).
     */
    private fun checkingLine(): String = when {
        packages.isEmpty() || progress.visibility == View.VISIBLE -> ""
        checking -> "\n\n" + getString(R.string.dlc_checking)
        packages.all { Dlc.checked(it.file) == true } -> "\n\n" + getString(R.string.dlc_checked)
        else -> ""
    }

    /** Reads what is here and has not been read yet, off the main thread and one package after another, and looks again when it is done. */
    private fun startChecking() {
        if (checking || isFinishing || isDestroyed) return
        val files = Dlc.unchecked(this).filter { attempted.add("${it.path}:${it.length()}:${it.lastModified()}") }
        if (files.isEmpty()) return
        checking = true
        thread(name = "dlc-check", isDaemon = true, priority = Thread.MIN_PRIORITY) {
            for (file in files) {
                if (cancelled) break
                Dlc.verify(this, file, { cancelled })
            }
            runOnUiThread {
                checking = false
                if (!isFinishing && !isDestroyed) refresh()
            }
        }
    }

    /**
     * Which Compatibility Packs are still to add, as a paragraph after what
     * else is said, or nothing: the title's own word for it is a notice
     * that they are being downloaded, and nothing downloads here.
     */
    private fun packsMissing(packages: List<Dlc.Package>): String {
        if (packages.isEmpty()) return ""
        val missing = Dlc.missingCompatibilityPacks(packages)
        if (missing.isEmpty()) return ""
        return "\n\n" + getString(R.string.dlc_packs_missing, Dlc.compatibilityPackNames(this, missing))
    }

    /** [sentences] as a paragraph after what else is said: one a line, or nothing. */
    private fun paragraph(sentences: List<String>): String = if (sentences.isEmpty()) "" else "\n\n" + sentences.joinToString("\n")

    /** Copies what [find] names, off the main thread: a pack is a gigabyte and more. */
    private fun add(find: () -> List<Dlc.Source>) {
        cancelled = false
        addFolder.isEnabled = false
        addFiles.isEnabled = false
        progress.progress = 0
        progress.visibility = View.VISIBLE
        status.text = getString(R.string.dlc_copying)
        thread(name = "add-dlc") {
            val message = try {
                val added = Dlc.add(
                    this, find(),
                    { done, total -> runOnUiThread { progress.progress = if (total > 0) (done * 1000 / total).toInt() else 0 } },
                    { cancelled },
                )
                // The update's package is new here and its game code is not:
                // the player asked for the map packs, so it is built now.
                if (TitleUpdate.codeMissing && GameBuild.offered(this) && !GameBuildService.State(this).wanted) {
                    runOnUiThread { if (!isFinishing && !isDestroyed) GameBuildService.start(this, automatic = false) }
                }
                when {
                    added.copied.isNotEmpty() ->
                        getString(R.string.dlc_added, added.copied.joinToString(", ")) +
                            (if (added.repaired.isEmpty()) "" else " " + getString(R.string.dlc_repaired, added.repaired.joinToString(", "))) +
                            packsMissing(Dlc.installed(this))
                    added.refused.isNotEmpty() -> ""
                    added.already > 0 -> getString(R.string.dlc_already)
                    else -> getString(
                        if (Dlc.takesUpdate) R.string.dlc_nothing_found_update else R.string.dlc_nothing_found, Dlc.consoleFolder,
                    )
                } + paragraph(added.refused).let { if (added.copied.isEmpty()) it.trimStart() else it }
            } catch (error: IOException) {
                error.message ?: error.toString()
            } catch (error: SecurityException) {
                error.message ?: error.toString()
            }
            runOnUiThread {
                if (isFinishing || isDestroyed) return@runOnUiThread
                progress.visibility = View.GONE
                addFolder.isEnabled = true
                addFiles.isEnabled = true
                refresh()
                PadScreens.dialog(this).setTitle(R.string.dlc_title).setMessage(message).setPositiveButton(R.string.close, null).show()
            }
        }
    }
}
