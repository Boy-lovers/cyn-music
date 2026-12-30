package com.cyn.music.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.reflect.KProperty

/** Pengaturan tersimpan yang langsung memicu recomposition. */
object Prefs {
    private var store: SharedPreferences? = null
    private val all = mutableListOf<Setting<*>>()

    class Setting<T : Any>(private val key: String, private val default: T) {
        private var state by mutableStateOf(default)

        @Suppress("UNCHECKED_CAST")
        fun load(prefs: SharedPreferences) {
            state = (prefs.all[key] as? T) ?: default
        }

        operator fun getValue(owner: Any?, property: KProperty<*>): T = state

        operator fun setValue(owner: Any?, property: KProperty<*>, value: T) {
            state = value
            val editor = store?.edit() ?: return
            when (value) {
                is Boolean -> editor.putBoolean(key, value)
                is Int -> editor.putInt(key, value)
                is Float -> editor.putFloat(key, value)
                is Long -> editor.putLong(key, value)
                is String -> editor.putString(key, value)
            }
            editor.apply()
        }
    }

    private fun <T : Any> setting(key: String, default: T) = Setting(key, default).also { all.add(it) }

    var name by setting("name", "Pendengar Cyn")
    var theme by setting("theme", 1)
    var blur by setting("blur", .6f)
    var tint by setting("tint", .45f)
    var glass by setting("glass", true)
    var layout by setting("layout", 0)
    var tabLabels by setting("tabLabels", true)
    var foldDock by setting("foldDock", true)
    var reduceMotion by setting("reduceMotion", false)
    var quality by setting("quality", 2)
    var fade by setting("fade", 0f)
    var preload by setting("preload", true)
    var lyricChat by setting("lyricChat", false)
    var lyricAlign by setting("lyricAlign", 0)
    var lyricSize by setting("lyricSize", 24f)
    var lyricOnCover by setting("lyricOnCover", true)
    var islandStyle by setting("islandStyle", 0)
    var island by setting("island", false)
    var islandInApp by setting("islandInApp", false)
    var islandY by setting("islandY", 34f)
    var islandWidth by setting("islandWidth", 250f)
    var speed by setting("speed", 1f)
    var semitone by setting("semitone", 0)
    var eq by setting("eq", "0,0,0,0,0")
    var sleepUntil by setting("sleepUntil", 0L)
    var stopAfterSong by setting("stopAfterSong", false)

    fun init(context: Context) {
        if (store != null) return
        val prefs = context.applicationContext.getSharedPreferences("cyn-settings", Context.MODE_PRIVATE)
        store = prefs
        all.forEach { it.load(prefs) }
    }
}
