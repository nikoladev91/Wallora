package com.example.wallora.model

data class WallpaperCollection(
    val id: String,
    val title: String,
    val subtitle: String,
    val coverImage: Int,
    val wallpapers: List<Wallpaper>,
    val isPremium: Boolean = false,
    val productId: String? = null
) {
    val isPurchasable: Boolean
        get() = !productId.isNullOrBlank()

    val wallpaperCount: Int
        get() = wallpapers.size
}