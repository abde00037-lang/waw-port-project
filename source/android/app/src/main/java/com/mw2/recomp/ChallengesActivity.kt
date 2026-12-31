package com.mw2.recomp

import android.content.Context
import android.os.Bundle
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.TextView
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread
import org.json.JSONArray
import org.json.JSONObject

/**
 * The challenges screen: the list comes from the project's GitHub
 * (ChallengesFeed.url), so a new challenge is one commit away and the app
 * needs no update to show it. What the player has done is kept on this
 * phone (a set of ids), never sent anywhere.
 */
class ChallengesActivity : PadActivity() {

    private lateinit var list: LinearLayout
    private lateinit var status: TextView
    private lateinit var progress: TextView
    private lateinit var store: android.content.SharedPreferences
    private var loading = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_challenges)
        store = getSharedPreferences("challenges", Context.MODE_PRIVATE)
        list = findViewById(R.id.ch_list)
        status = findViewById(R.id.ch_status)
        progress = findViewById(R.id.ch_progress)
        findViewById<Button>(R.id.ch_refresh).setOnClickListener { fetch() }
        render(cached(), null)
        fetch()
    }

    override fun onResume() {
        super.onResume()
        render(cached(), null)
    }

    // ---- the feed ----------------------------------------------------------

    private fun cached(): JSONObject? {
        val text = cacheFile().takeIf { it.isFile }?.readText() ?: return null
        return runCatching { JSONObject(text) }.getOrNull()
    }

    private fun cacheFile() = File(filesDir, "challenges-cache.json")

    private fun fetch() {
        if (loading) return
        loading = true
        status.text = getString(R.string.ch_loading)
        thread(name = "challenges-fetch", isDaemon = true) {
            var body: String? = null
            try {
                val connection = (URL(ChallengesFeed.url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15000
                    readTimeout = 15000
                    setRequestProperty("Accept", "application/json")
                }
                if (connection.responseCode == 200) {
                    body = connection.inputStream.bufferedReader().readText()
                }
            } catch (_: Throwable) {
            }
            runOnUiThread {
                loading = false
                if (body != null) {
                    runCatching { JSONObject(body) }.getOrNull()?.let { json ->
                        runCatching { cacheFile().writeText(body) }
                        render(json, null)
                        return@runOnUiThread
                    }
                }
                val cached = cached()
                render(cached, if (cached == null) getString(R.string.ch_offline) else getString(R.string.ch_offline_saved))
            }
        }
    }

    // ---- rendering ---------------------------------------------------------

    /** Arabic where the phone speaks it, English otherwise, the other as a fallback. */
    private fun pick(json: JSONObject, field: String): String {
        val arabic = resources.configuration.locales.get(0).language == "ar"
        val primary = json.optString(if (arabic) field + "_ar" else field + "_en", "")
        val secondary = json.optString(if (arabic) field + "_en" else field + "_ar", "")
        return primary.ifEmpty { secondary }.ifEmpty { json.optString(field) }
    }

    private fun render(json: JSONObject?, failure: String?) {
        list.removeAllViews()
        val inflater = android.view.LayoutInflater.from(this)
        if (json == null) {
            if (failure != null) status.text = failure
            progress.text = ""
            list.addView(inflater.inflate(R.layout.ch_empty, list, false))
            return
        }
        status.text = getString(R.string.ch_updated, json.optString("updated", ""))
        val items = json.optJSONArray("challenges") ?: JSONArray()
        val ids = mutableListOf<String>()
        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            val id = item.optString("id")
            if (id.isNotEmpty()) ids += id
            val card = inflater.inflate(R.layout.ch_card, list, false)
            val title = card.findViewById<TextView>(R.id.ch_title)
            val detail = card.findViewById<TextView>(R.id.ch_detail)
            val reward = card.findViewById<TextView>(R.id.ch_reward)
            val check = card.findViewById<CheckBox>(R.id.ch_done)
            title.text = pick(item, "title")
            detail.text = pick(item, "desc")
            reward.text = pick(item, "reward")
            check.isChecked = store.getBoolean(id, false)
            check.setOnCheckedChangeListener { _, checked ->
                store.edit().putBoolean(id, checked).apply()
                progress.text = progressLine(items.length(), ids.count { store.getBoolean(it, false) })
            }
            title.setOnClickListener { check.toggle() }
            list.addView(card)
        }
        progress.text = progressLine(items.length(), ids.count { store.getBoolean(it, false) })
        if (items.length() == 0) list.addView(inflater.inflate(R.layout.ch_empty, list, false))
    }

    private fun progressLine(total: Int, done: Int): String =
        if (total == 0) "" else getString(R.string.ch_done_of, done.coerceIn(0, total), total)
}

/** Where the feed lives; one constant so the URL stays in one place. */
object ChallengesFeed {
    const val url: String = "https://raw.githubusercontent.com/abde00037-lang/waw-port-project/main/github/challenges.json"
}
