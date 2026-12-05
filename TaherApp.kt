package com.taher.wallpaper

import android.app.Application
import com.taher.wallpaper.data.AppDatabase
import com.taher.wallpaper.data.SettingsStore
import com.taher.wallpaper.data.WallpaperRepository

class TaherApp : Application() {
    lateinit var repository: WallpaperRepository
        private set
    lateinit var settings: SettingsStore
        private set

    override fun onCreate() {
        super.onCreate()
        val db = AppDatabase.create(this)
        repository = WallpaperRepository(this, db.dao())
        settings = SettingsStore(this)
    }
}
