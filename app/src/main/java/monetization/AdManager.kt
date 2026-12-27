package com.example.wallora.monetization

import android.app.Activity
import android.content.Context
import android.content.pm.ApplicationInfo
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

object AdManager {

    private var wallpaperOpenCount = 0
    private var premiumActionCount = 0

    private var interstitialAd: InterstitialAd? = null
    private var isLoadingInterstitial = false
    private var isShowingInterstitial = false

    private var rewardedAd: RewardedAd? = null
    private var isLoadingRewarded = false
    private var isShowingRewarded = false

    var adsEnabled = true

    private const val INTERSTITIAL_INTERVAL = 6
    private const val PREMIUM_ACTION_INTERVAL = 3

    // PRODUCTION AD UNIT IDs

    private const val INTERSTITIAL_ID =
        "ca-app-pub-5924658712397080/4734481143"

    private const val REWARDED_ID =
        "ca-app-pub-5924658712397080/4755772572"

    // GOOGLE TEST AD UNIT IDs

    private const val TEST_INTERSTITIAL_ID =
        "ca-app-pub-3940256099942544/1033173712"

    private const val TEST_REWARDED_ID =
        "ca-app-pub-3940256099942544/5224354917"

    private fun isDebug(context: Context): Boolean {
        return (context.applicationInfo.flags and
                ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }

    private fun getInterstitialId(context: Context): String {
        return if (isDebug(context)) {
            TEST_INTERSTITIAL_ID
        } else {
            INTERSTITIAL_ID
        }
    }

    private fun getRewardedId(context: Context): String {
        return if (isDebug(context)) {
            TEST_REWARDED_ID
        } else {
            REWARDED_ID
        }
    }

    private fun isFullScreenAdShowing(): Boolean {
        return isShowingInterstitial || isShowingRewarded
    }

    // INTERSTITIAL ADS

    fun loadInterstitial(context: Context) {
        if (!adsEnabled) return
        if (interstitialAd != null) return
        if (isLoadingInterstitial) return

        isLoadingInterstitial = true

        val adRequest = AdRequest.Builder().build()

        InterstitialAd.load(
            context.applicationContext,
            getInterstitialId(context),
            adRequest,
            object : InterstitialAdLoadCallback() {

                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitialAd = ad
                    isLoadingInterstitial = false
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    interstitialAd = null
                    isLoadingInterstitial = false
                }
            }
        )
    }

    fun shouldShowInterstitial(): Boolean {
        if (!adsEnabled || isFullScreenAdShowing()) {
            return false
        }

        wallpaperOpenCount++

        return if (wallpaperOpenCount >= INTERSTITIAL_INTERVAL) {
            wallpaperOpenCount = 0
            true
        } else {
            false
        }
    }

    fun showInterstitialIfReady(activity: Activity) {
        if (!adsEnabled || isFullScreenAdShowing()) return
        if (activity.isFinishing || activity.isDestroyed) return

        val ad = interstitialAd

        if (ad == null) {
            loadInterstitial(activity)
            return
        }

        interstitialAd = null
        isShowingInterstitial = true

        ad.fullScreenContentCallback =
            object : FullScreenContentCallback() {

                override fun onAdDismissedFullScreenContent() {
                    isShowingInterstitial = false
                    loadInterstitial(activity)
                }

                override fun onAdFailedToShowFullScreenContent(
                    adError: AdError
                ) {
                    interstitialAd = null
                    isShowingInterstitial = false
                    loadInterstitial(activity)
                }
            }

        ad.show(activity)
    }

    fun showInterstitialBeforePremiumAction(
        activity: Activity,
        onFinished: () -> Unit
    ) {
        if (
            !adsEnabled ||
            isFullScreenAdShowing() ||
            activity.isFinishing ||
            activity.isDestroyed
        ) {
            onFinished()
            return
        }

        premiumActionCount++

        if (premiumActionCount < PREMIUM_ACTION_INTERVAL) {
            onFinished()
            return
        }

        val ad = interstitialAd

        if (ad == null) {
            loadInterstitial(activity)
            onFinished()
            return
        }

        premiumActionCount = 0
        interstitialAd = null
        isShowingInterstitial = true

        ad.fullScreenContentCallback =
            object : FullScreenContentCallback() {

                override fun onAdDismissedFullScreenContent() {
                    isShowingInterstitial = false
                    loadInterstitial(activity)
                    onFinished()
                }

                override fun onAdFailedToShowFullScreenContent(
                    adError: AdError
                ) {
                    interstitialAd = null
                    isShowingInterstitial = false
                    loadInterstitial(activity)
                    onFinished()
                }
            }

        ad.show(activity)
    }

    // REWARDED ADS

    fun loadRewarded(context: Context) {
        if (!adsEnabled) return
        if (rewardedAd != null) return
        if (isLoadingRewarded) return
        if (isShowingRewarded) return

        isLoadingRewarded = true

        val adRequest = AdRequest.Builder().build()

        RewardedAd.load(
            context.applicationContext,
            getRewardedId(context),
            adRequest,
            object : RewardedAdLoadCallback() {

                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                    isLoadingRewarded = false
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedAd = null
                    isLoadingRewarded = false
                }
            }
        )
    }

    fun isRewardedReady(): Boolean {
        return adsEnabled &&
                rewardedAd != null &&
                !isFullScreenAdShowing()
    }

    fun showRewarded(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onAdUnavailable: () -> Unit,
        onAdClosed: () -> Unit = {}
    ) {
        if (
            !adsEnabled ||
            isFullScreenAdShowing() ||
            activity.isFinishing ||
            activity.isDestroyed
        ) {
            onAdUnavailable()
            return
        }

        val ad = rewardedAd

        if (ad == null) {
            loadRewarded(activity)
            onAdUnavailable()
            return
        }

        rewardedAd = null
        isShowingRewarded = true

        ad.fullScreenContentCallback =
            object : FullScreenContentCallback() {

                override fun onAdDismissedFullScreenContent() {
                    isShowingRewarded = false
                    loadRewarded(activity)
                    onAdClosed()
                }

                override fun onAdFailedToShowFullScreenContent(
                    adError: AdError
                ) {
                    rewardedAd = null
                    isShowingRewarded = false
                    loadRewarded(activity)
                    onAdUnavailable()
                }
            }

        ad.show(activity) {
            onRewardEarned()
        }
    }

    // ADS SETTINGS

    fun disableAds() {
        adsEnabled = false
    }

    fun enableAds() {
        adsEnabled = true
    }

    fun resetCounter() {
        wallpaperOpenCount = 0
    }
}