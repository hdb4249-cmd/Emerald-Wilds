package com.example.ads

import android.app.Activity
import android.content.Context
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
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

    private var initialized = false
    private var rewardedAd: RewardedAd? = null
    private var isLoadingRewarded = false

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
        if (activity == null || ad == null) {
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
}

/**
 * Clean 50dp bottom safe-zone adaptive AdMob banner (official test ad unit).
 */
@Composable
fun AdaptiveBannerSlot(modifier: Modifier = Modifier) {
    val isPreview = LocalInspectionMode.current
    val context = LocalContext.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .background(MahoganyDark)
            .border(width = 1.dp, color = CarvedBronze.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center
    ) {
        if (isPreview) {
            Text("AdMob Banner (Test)", style = MaterialTheme.typography.labelSmall, color = ParchmentMid)
        } else {
            val adView = remember {
                runCatching {
                    AdView(context).apply {
                        adUnitId = AdMobManager.TEST_BANNER_AD_UNIT_ID
                        setAdSize(AdSize.BANNER)
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.WRAP_CONTENT
                        )
                        loadAd(AdRequest.Builder().build())
                    }
                }.getOrNull()
            }
            if (adView != null) {
                DisposableEffect(adView) {
                    onDispose {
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
