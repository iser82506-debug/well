package com.taher.wallpaper.util

import android.app.WallpaperManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.taher.wallpaper.engine.TaherWallpaperService

object WallpaperLauncher {

    /** Opens Android's native live wallpaper preview with the Taher engine preselected. */
    fun openLivePreview(context: Context) {
        val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).putExtra(
            WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
            ComponentName(context, TaherWallpaperService::class.java)
        )
        try {
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            // Some OEMs do not handle the direct action; fall back to the generic chooser.
            context.startActivity(
                Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun isTaherActive(context: Context): Boolean =
        WallpaperManager.getInstance(context).wallpaperInfo?.component?.className ==
            TaherWallpaperService::class.java.name
}
