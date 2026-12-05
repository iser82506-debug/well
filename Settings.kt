package com.taher.wallpaper.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ScaleMode { FIT, FILL }

data class WallpaperSettings(
    val activeId: Long = -1L,
    /** -1 means single-wallpaper mode; otherwise the id of the collection used as a slideshow. */
    val slideshowCollectionId: Long = -1L,
    val speed: Float = 1f,
    val muted: Boolean = true,
    val loop: Boolean = true,
    val scale: ScaleMode = ScaleMode.FILL,
    val brightness: Float = 1f,      // 0.5 .. 1.5
    val dimPercent: Int = 0,         // 0 .. 80
    val slideshowIntervalSec: Int = 30,
    val randomize: Boolean = false,
    val batterySaver: Boolean = false,
    val darkTheme: Boolean = true
)

private val Context.taherDataStore: DataStore<Preferences> by preferencesDataStore(name = "taher_settings")

class SettingsStore(private val context: Context) {

    private object Keys {
        val ACTIVE = longPreferencesKey("active_id")
        val SLIDESHOW = longPreferencesKey("slideshow_collection")
        val SPEED = floatPreferencesKey("speed")
        val MUTED = booleanPreferencesKey("muted")
        val LOOP = booleanPreferencesKey("loop")
        val SCALE = stringPreferencesKey("scale")
        val BRIGHTNESS = floatPreferencesKey("brightness")
        val DIM = intPreferencesKey("dim")
        val INTERVAL = intPreferencesKey("interval")
        val RANDOM = booleanPreferencesKey("randomize")
        val BATTERY = booleanPreferencesKey("battery_saver")
        val DARK = booleanPreferencesKey("dark_theme")
    }

    private fun read(p: Preferences) = WallpaperSettings(
        activeId = p[Keys.ACTIVE] ?: -1L,
        slideshowCollectionId = p[Keys.SLIDESHOW] ?: -1L,
        speed = p[Keys.SPEED] ?: 1f,
        muted = p[Keys.MUTED] ?: true,
        loop = p[Keys.LOOP] ?: true,
        scale = p[Keys.SCALE]?.let { runCatching { ScaleMode.valueOf(it) }.getOrNull() } ?: ScaleMode.FILL,
        brightness = p[Keys.BRIGHTNESS] ?: 1f,
        dimPercent = p[Keys.DIM] ?: 0,
        slideshowIntervalSec = p[Keys.INTERVAL] ?: 30,
        randomize = p[Keys.RANDOM] ?: false,
        batterySaver = p[Keys.BATTERY] ?: false,
        darkTheme = p[Keys.DARK] ?: true
    )

    val flow: Flow<WallpaperSettings> = context.taherDataStore.data.map { read(it) }

    suspend fun update(block: (WallpaperSettings) -> WallpaperSettings) {
        context.taherDataStore.edit { p ->
            val n = block(read(p))
            p[Keys.ACTIVE] = n.activeId
            p[Keys.SLIDESHOW] = n.slideshowCollectionId
            p[Keys.SPEED] = n.speed
            p[Keys.MUTED] = n.muted
            p[Keys.LOOP] = n.loop
            p[Keys.SCALE] = n.scale.name
            p[Keys.BRIGHTNESS] = n.brightness
            p[Keys.DIM] = n.dimPercent
            p[Keys.INTERVAL] = n.slideshowIntervalSec
            p[Keys.RANDOM] = n.randomize
            p[Keys.BATTERY] = n.batterySaver
            p[Keys.DARK] = n.darkTheme
        }
    }
}
