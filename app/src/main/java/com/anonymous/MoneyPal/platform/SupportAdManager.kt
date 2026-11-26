package com.anonymous.MoneyPal.platform

import android.app.Activity
import android.content.Context
import com.anonymous.MoneyPal.BuildConfig
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object SupportAdManager {
    private const val TEST_REWARDED_AD_UNIT = "ca-app-pub-3940256099942544/5224354917"
    private const val PROD_REWARDED_AD_UNIT = "ca-app-pub-8697291704601178/8757284692"

    private val adUnitId: String
        get() = if (BuildConfig.DEBUG) TEST_REWARDED_AD_UNIT else PROD_REWARDED_AD_UNIT

    private var initialized = false
    private var rewardedAd: RewardedAd? = null
    private var isLoading = false

    private val _isAdReady = MutableStateFlow(false)
    val isAdReady: StateFlow<Boolean> = _isAdReady.asStateFlow()

    fun initializeAndPreload(context: Context) {
        val appContext = context.applicationContext
        if (!initialized) {
            initialized = true
            MobileAds.initialize(appContext) {
                loadAd(appContext)
            }
        } else if (rewardedAd == null && !isLoading) {
            loadAd(appContext)
        }
    }

    private fun loadAd(context: Context) {
        if (isLoading || rewardedAd != null) return
        isLoading = true
        val request = AdRequest.Builder().build()
        RewardedAd.load(
            context,
            adUnitId,
            request,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    isLoading = false
                    rewardedAd = ad
                    _isAdReady.value = true
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    isLoading = false
                    rewardedAd = null
                    _isAdReady.value = false
                }
            }
        )
    }

    fun showSupportAd(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onNotReady: () -> Unit
    ) {
        val ad = rewardedAd
        if (ad == null) {
            loadAd(activity.applicationContext)
            onNotReady()
            return
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                _isAdReady.value = false
                loadAd(activity.applicationContext)
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                rewardedAd = null
                _isAdReady.value = false
                loadAd(activity.applicationContext)
            }
        }
        ad.show(activity) {
            onRewardEarned()
        }
    }
}
