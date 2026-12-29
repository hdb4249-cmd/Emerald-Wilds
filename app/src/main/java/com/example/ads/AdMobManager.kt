package com.example.ads

import android.app.Activity
import android.content.Context
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.CarvedBronze
import com.example.ui.theme.MahoganyDark
import com.example.ui.theme.ParchmentMid
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform

/**
 * Google AdMob + UMP manager using official Google test ad unit IDs.
 * Replace TEST_* IDs with production AdMob IDs before publishing to Google Play.
 */
object AdMobManager {
    const val TEST_BANNER_AD_UNIT_ID = "ca-app-pub-3940256099942544/9214589741"
    const val TEST_REWARDED_AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"
    const val TEST_INTERSTITIAL_AD_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"
    const val INTERSTITIAL_COOLDOWN_MS = 5 * 60 * 1000L

    private var initialized = false
    private var rewardedAd: RewardedAd? = null
    private var isLoadingRewarded = false
    private var interstitialAd: InterstitialAd? = null
    private var isLoadingInterstitial = false
    private var lastInterstitialShownAtMs = 0L

    fun isCooldownElapsed(lastShownAtMs: Long, nowMs: Long, cooldownMs: Long = INTERSTITIAL_COOLDOWN_MS): Boolean {
        return lastShownAtMs <= 0L || (nowMs - lastShownAtMs) >= cooldownMs
    }

    fun canShowInterstitial(nowMs: Long = System.currentTimeMillis()): Boolean {
        return isCooldownElapsed(lastInterstitialShownAtMs, nowMs)
    }

    fun initializeWithConsent(activity: Activity) {
        if (initialized) return
        initialized = true

        runCatching {
            val params = ConsentRequestParameters.Builder().build()
            val consentInfo = UserMessagingPlatform.getConsentInformation(activity)
            consentInfo.requestConsentInfoUpdate(
                activity,
                params,
                {
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                        startMobileAds(activity.applicationContext)
                    }
                },
                {
                    // Non-blocking fallback when offline or outside EEA
                    startMobileAds(activity.applicationContext)
                }
            )
        }.onFailure {
            startMobileAds(activity.applicationContext)
        }
    }

    private fun startMobileAds(context: Context) {
        runCatching {
            MobileAds.initialize(context) {
                preloadRewardedAd(context)
                preloadInterstitialAd(context)
            }
        }
    }

    fun preloadRewardedAd(context: Context) {
        if (isLoadingRewarded || rewardedAd != null) return
        isLoadingRewarded = true
        runCatching {
            RewardedAd.load(
                context,
                TEST_REWARDED_AD_UNIT_ID,
                AdRequest.Builder().build(),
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
        }.onFailure {
            isLoadingRewarded = false
        }
    }

    fun preloadInterstitialAd(context: Context) {
        if (isLoadingInterstitial || interstitialAd != null) return
        isLoadingInterstitial = true
        runCatching {
            InterstitialAd.load(
                context,
                TEST_INTERSTITIAL_AD_UNIT_ID,
                AdRequest.Builder().build(),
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
        }.onFailure {
            isLoadingInterstitial = false
        }
    }

    /**
     * Shows the preloaded Rewarded Ad if available. Calls [onRewarded] after earning reward.
     * Calls [onUnavailable] gracefully if offline or ad hasn't loaded yet.
     */
    fun showRewardedAd(
        activity: Activity?,
        onRewarded: () -> Unit,
        onUnavailable: (String) -> Unit
    ) {
        val ad = rewardedAd
        if (activity == null || activity.isFinishing || ad == null) {
            activity?.let { preloadRewardedAd(it.applicationContext) }
            onUnavailable("Ad unavailable right now — try again in a moment.")
            return
        }
        rewardedAd = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                preloadRewardedAd(activity.applicationContext)
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                preloadRewardedAd(activity.applicationContext)
                onUnavailable("Couldn't show ad — try again shortly.")
            }
        }
        ad.show(activity) {
            onRewarded()
        }
    }

    /**
     * Shows a frequency-capped Interstitial Ad (min 5-minute cooldown).
     * Always invokes [onComplete] immediately when ineligible or unavailable so navigation never stalls.
     */
    fun showInterstitialIfReady(
        activity: Activity?,
        onComplete: () -> Unit
    ) {
        val ad = interstitialAd
        val now = System.currentTimeMillis()
        if (activity == null || activity.isFinishing || ad == null || !canShowInterstitial(now)) {
            activity?.let { preloadInterstitialAd(it.applicationContext) }
            onComplete()
            return
        }
        interstitialAd = null
        lastInterstitialShownAtMs = now
        var completed = false
        fun finishOnce() {
            if (!completed) {
                completed = true
                onComplete()
            }
        }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                preloadInterstitialAd(activity.applicationContext)
                finishOnce()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                preloadInterstitialAd(activity.applicationContext)
                finishOnce()
            }
        }
        runCatching {
            ad.show(activity)
        }.onFailure {
            preloadInterstitialAd(activity.applicationContext)
            finishOnce()
        }
    }
}

/**
 * Anchored adaptive AdMob banner safe zone (official test ad unit) with lifecycle pause/resume.
 */
@Composable
fun AdaptiveBannerSlot(modifier: Modifier = Modifier) {
    val isPreview = LocalInspectionMode.current
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val widthDp = LocalConfiguration.current.screenWidthDp.coerceAtLeast(320)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .background(MahoganyDark)
            .border(width = 1.dp, color = CarvedBronze.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center
    ) {
        if (isPreview) {
            Text("AdMob Banner (Test)", style = MaterialTheme.typography.labelSmall, color = ParchmentMid)
        } else {
            val adView = remember(widthDp) {
                runCatching {
                    val adaptiveSize = runCatching {
                        AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, widthDp)
                    }.getOrDefault(AdSize.BANNER)
                    AdView(context).apply {
                        adUnitId = AdMobManager.TEST_BANNER_AD_UNIT_ID
                        setAdSize(adaptiveSize)
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        )
                        loadAd(AdRequest.Builder().build())
                    }
                }.getOrNull()
            }
            if (adView != null) {
                DisposableEffect(adView, lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        when (event) {
                            Lifecycle.Event.ON_RESUME -> runCatching { adView.resume() }
                            Lifecycle.Event.ON_PAUSE -> runCatching { adView.pause() }
                            else -> Unit
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                        runCatching { adView.destroy() }
                    }
                }
                AndroidView(
                    factory = { adView },
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Text("Sponsored • Test Ad Slot", style = MaterialTheme.typography.labelSmall, color = ParchmentMid)
            }
        }
    }
}
