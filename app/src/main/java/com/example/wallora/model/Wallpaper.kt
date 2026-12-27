
package com.example.wallora.model

enum class WallpaperAccess {
    FREE,
    REWARDED,
    PREMIUM
}

data class Wallpaper(
    val name: String,
    val image: Int,
    val category: String,
    val tags: List<String> = emptyList(),
    val rating: Double = 4.8,
    val downloads: String = "12K",
    val badge: String = "AI",
    val isTopPick: Boolean = false,
    val access: WallpaperAccess = WallpaperAccess.FREE
)
