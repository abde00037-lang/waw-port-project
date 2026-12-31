package com.mw2.recomp

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.widget.RadioGroup
import android.widget.TextView
import java.io.File
import java.util.Locale

/**
 * The performance centre: one screen with this phone's chip and the graphics
 * presets and the frame-rate cap, so a small Mali does not have to walk the
 * whole settings tree to be tuned. Everything it changes is the settings'
 * own (Prefs.choosePreset, Prefs.fpsLimit), so the Advanced page and the
 * game's menu keep reading the same values.
 */
class PerfCenterActivity : PadActivity() {

    private lateinit var prefs: Prefs
    private lateinit var presets: RadioGroup
    private lateinit var fps: RadioGroup

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_perf)
        prefs = Prefs(this)

        val device = findViewById<TextView>(R.id.perf_device)
        device.text = deviceLine()

        presets = findViewById(R.id.perf_presets)
        checkPreset()
        presets.setOnCheckedChangeListener { _, _ ->
            val preset = when (presets.checkedRadioButtonId) {
                R.id.perf_preset_lowest -> GraphicsPresets.LOWEST
                R.id.perf_preset_battery -> GraphicsPresets.BATTERY
                R.id.perf_preset_balanced -> GraphicsPresets.BALANCED
                R.id.perf_preset_best -> GraphicsPresets.BEST
                else -> GraphicsPresets.AUTOMATIC
            }
            prefs.choosePreset(preset)
        }

        fps = findViewById(R.id.perf_fps)
        checkFps()
        fps.setOnCheckedChangeListener { _, _ ->
            when (fps.checkedRadioButtonId) {
                R.id.perf_fps_auto -> prefs.followDeviceFps()
                R.id.perf_fps_60 -> prefs.fpsLimit = 60
                R.id.perf_fps_45 -> prefs.fpsLimit = 45
                R.id.perf_fps_30 -> prefs.fpsLimit = 30
            }
        }
    }

    /** The preset radio buttons read the settings again: a change from another screen is not stale. */
    override fun onResume() {
        super.onResume()
        checkPreset()
        checkFps()
    }

    private fun checkPreset() {
        val id = when (prefs.graphicsPreset) {
            GraphicsPresets.LOWEST -> R.id.perf_preset_lowest
            GraphicsPresets.BATTERY -> R.id.perf_preset_battery
            GraphicsPresets.BALANCED -> R.id.perf_preset_balanced
            GraphicsPresets.BEST -> R.id.perf_preset_best
            else -> R.id.perf_preset_automatic
        }
        if (presets.checkedRadioButtonId != id) presets.check(id)
    }

    private fun checkFps() {
        val id = when {
            prefs.fpsFollowsDevice -> R.id.perf_fps_auto
            prefs.fpsLimit == 60 -> R.id.perf_fps_60
            prefs.fpsLimit == 45 -> R.id.perf_fps_45
            prefs.fpsLimit == 30 -> R.id.perf_fps_30
            else -> -1
        }
        if (id != -1 && fps.checkedRadioButtonId != id) fps.check(id)
    }

    /**
     * The chip line: the phone, its processor, the Mali's own name and its
     * shader cores where the kernel says (the file the runtime reads for
     * MW2_SMALL_GPU; shell uid is refused there, the app's is not).
     */
    private fun deviceLine(): String {
        val memory = ActivityManager.MemoryInfo()
        (getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(memory)
        val totalMb = memory.totalMem / (1024L * 1024L)
        val gpu = gpuLine()
        val small = when (FrameRates.maliCores(gpu)) {
            1, 2 -> getString(R.string.perf_gpu_small)
            else -> ""
        }
        return listOfNotNull(
            Build.MODEL,
            Build.HARDWARE?.uppercase(Locale.US),
            gpu,
            small.ifEmpty { null },
            getString(R.string.perf_ram, totalMb),
        ).joinToString(" · ")
    }

    /** The kernel's gpuinfo (the first line names the chip), or the GLES renderer's version. */
    private fun gpuLine(): String? {
        val info = runCatching {
            File("/sys/class/misc/mali0/device/gpuinfo").readText().lineSequence().firstOrNull()
        }.getOrNull()
        if (!info.isNullOrBlank()) return info.trim()
        return runCatching {
            (getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager)
                .deviceConfigurationInfo.let { "OpenGL ES " + it.glEsVersion }
        }.getOrNull()
    }
}
