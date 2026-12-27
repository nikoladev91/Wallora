
package com.example.wallora.storage

import android.content.Context

object UnlockedWallpaperStorage {

    private const val PREFS_NAME = "wallpapers_prefs"
    private const val UNLOCKED_KEY = "unlocked_wallpapers"

    fun loadUnlockedWallpapers(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

        return prefs.getStringSet(
            UNLOCKED_KEY,
            emptySet()
        )?.toSet() ?: emptySet()
    }

    fun isUnlocked(
        context: Context,
        wallpaperId: String
    ): Boolean {
        return loadUnlockedWallpapers(context)
            .contains(wallpaperId)
    }

    @Synchronized
    fun unlockWallpaper(
        context: Context,
        wallpaperId: String
    ) {
        val prefs = context.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

        val unlockedWallpapers =
            loadUnlockedWallpapers(context).toMutableSet()

        unlockedWallpapers.add(wallpaperId)

        prefs.edit()
            .putStringSet(UNLOCKED_KEY, unlockedWallpapers)
            .apply()
    }
}
