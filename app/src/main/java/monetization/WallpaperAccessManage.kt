package com.example.wallora.monetization

import android.content.Context
import com.example.wallora.model.CollectionRepository
import com.example.wallora.model.Wallpaper
import com.example.wallora.model.WallpaperAccess
import com.example.wallora.model.WallpaperCollection
import com.example.wallora.storage.UnlockedWallpaperStorage

object WallpaperAccessManager {

    // Stable wallpaper identifier

    fun getWallpaperId(
        context: Context,
        wallpaper: Wallpaper
    ): String {

        return context.resources
            .getResourceEntryName(wallpaper.image)
    }


    // Find purchasable collection

    fun getCollection(
        wallpaper: Wallpaper
    ): WallpaperCollection? {

        return CollectionRepository
            .getPurchasableCollectionForWallpaper(wallpaper)
    }


    // Find product ID

    fun getProductId(
        wallpaper: Wallpaper
    ): String? {

        return getCollection(wallpaper)?.productId
    }


    // Check if any purchased collection unlocks wallpaper

    fun isCollectionPurchased(
        wallpaper: Wallpaper,
        purchasedProducts: Set<String> =
            BillingManager.purchasedProducts.value
    ): Boolean {

        return CollectionRepository
            .getProductIdsForWallpaper(wallpaper)
            .any { it in purchasedProducts }
    }


    // Check rewarded ad unlock

    fun isRewardedUnlocked(
        context: Context,
        wallpaper: Wallpaper
    ): Boolean {

        return UnlockedWallpaperStorage.isUnlocked(
            context,
            getWallpaperId(context, wallpaper)
        )
    }


    // Main wallpaper access check

    fun isUnlocked(
        context: Context,
        wallpaper: Wallpaper,
        purchasedProducts: Set<String> =
            BillingManager.purchasedProducts.value
    ): Boolean {

        if (wallpaper.access == WallpaperAccess.FREE) {
            return true
        }

        if (
            isCollectionPurchased(
                wallpaper,
                purchasedProducts
            )
        ) {
            return true
        }

        return when (wallpaper.access) {

            WallpaperAccess.FREE -> true

            WallpaperAccess.REWARDED ->
                isRewardedUnlocked(context, wallpaper)

            WallpaperAccess.PREMIUM -> false
        }
    }


    // Check if wallpaper is locked

    fun isLocked(
        context: Context,
        wallpaper: Wallpaper,
        purchasedProducts: Set<String> =
            BillingManager.purchasedProducts.value
    ): Boolean {

        return !isUnlocked(
            context,
            wallpaper,
            purchasedProducts
        )
    }


    // Check if rewarded ad can unlock wallpaper

    fun canUnlockWithAd(
        context: Context,
        wallpaper: Wallpaper,
        purchasedProducts: Set<String> =
            BillingManager.purchasedProducts.value
    ): Boolean {

        return wallpaper.access == WallpaperAccess.REWARDED &&
                isLocked(
                    context,
                    wallpaper,
                    purchasedProducts
                )
    }


    // Save rewarded wallpaper unlock

    fun unlockWithAd(
        context: Context,
        wallpaper: Wallpaper
    ) {

        if (wallpaper.access != WallpaperAccess.REWARDED) {
            return
        }

        UnlockedWallpaperStorage.unlockWallpaper(
            context,
            getWallpaperId(context, wallpaper)
        )
    }


    // Check if collection was purchased

    fun isCollectionOwned(
        collection: WallpaperCollection,
        purchasedProducts: Set<String> =
            BillingManager.purchasedProducts.value
    ): Boolean {

        val productId = collection.productId
            ?: return false

        return productId in purchasedProducts
    }


    // Count accessible wallpapers

    fun getUnlockedWallpaperCount(
        context: Context,
        collection: WallpaperCollection,
        purchasedProducts: Set<String> =
            BillingManager.purchasedProducts.value
    ): Int {

        return collection.wallpapers.count { wallpaper ->

            isUnlocked(
                context,
                wallpaper,
                purchasedProducts
            )
        }
    }


    // Count locked wallpapers

    fun getLockedWallpaperCount(
        context: Context,
        collection: WallpaperCollection,
        purchasedProducts: Set<String> =
            BillingManager.purchasedProducts.value
    ): Int {

        return collection.wallpapers.size -
                getUnlockedWallpaperCount(
                    context,
                    collection,
                    purchasedProducts
                )
    }
}