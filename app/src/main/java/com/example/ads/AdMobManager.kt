package com.example.ads

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.TextMuted
import com.google.ads.mediation.admob.AdMobAdapter
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val TAG = "AdMobManager"

class StudioAdManager(private val context: Context) {

    private var initialized = false
    private var rewardedAd: RewardedAd? = null
    private var interstitialAd: InterstitialAd? = null
    private var isInterstitialLoading = false
    private var lastInterstitialShownAtMs = 0L

    private val _isRewardedLoading = MutableStateFlow(false)
    val isRewardedLoading: StateFlow<Boolean> = _isRewardedLoading.asStateFlow()

    private val _isRewardedReady = MutableStateFlow(false)
    val isRewardedReady: StateFlow<Boolean> = _isRewardedReady.asStateFlow()

    fun initialize(personalizedAds: Boolean) {
        if (!initialized) {
            try {
                MobileAds.initialize(context) {
                    Log.d(TAG, "Google Mobile Ads SDK initialized.")
                }
                initialized = true
            } catch (e: Exception) {
                Log.e(TAG, "AdMob initialization failed", e)
            }
        }
        preloadRewardedAd(personalizedAds)
        preloadInterstitialAd(personalizedAds)
    }

    fun buildAdRequest(personalizedAds: Boolean): AdRequest {
        val builder = AdRequest.Builder()
        if (!personalizedAds) {
            val extras = Bundle().apply { putString("npa", "1") }
            builder.addNetworkExtrasBundle(AdMobAdapter::class.java, extras)
        }
        return builder.build()
    }

    fun preloadRewardedAd(personalizedAds: Boolean) {
        if (_isRewardedLoading.value || rewardedAd != null) return
        _isRewardedLoading.value = true
        val adUnitId = context.getString(R.string.admob_rewarded_id)
        try {
            RewardedAd.load(
                context,
                adUnitId,
                buildAdRequest(personalizedAds),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAd = ad
                        _isRewardedLoading.value = false
                        _isRewardedReady.value = true
                        Log.d(TAG, "Rewarded ad loaded.")
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        rewardedAd = null
                        _isRewardedLoading.value = false
                        _isRewardedReady.value = false
                        Log.w(TAG, "Rewarded ad failed to load: ${error.message}")
                    }
                }
            )
        } catch (e: Exception) {
            _isRewardedLoading.value = false
            _isRewardedReady.value = false
            Log.e(TAG, "Error loading rewarded ad", e)
        }
    }

    fun showRewardedAd(
        activity: Activity?,
        personalizedAds: Boolean,
        onRewardEarned: () -> Unit,
        onUnavailable: (String) -> Unit
    ) {
        if (activity == null) {
            onUnavailable("Activity context unavailable to present ad.")
            return
        }
        val ad = rewardedAd
        if (ad != null) {
            rewardedAd = null
            _isRewardedReady.value = false
            ad.show(activity) {
                onRewardEarned()
                preloadRewardedAd(personalizedAds)
            }
        } else {
            // Attempt an immediate load + show so the button always gives clear real feedback.
            _isRewardedLoading.value = true
            val adUnitId = context.getString(R.string.admob_rewarded_id)
            RewardedAd.load(
                context,
                adUnitId,
                buildAdRequest(personalizedAds),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(loadedAd: RewardedAd) {
                        _isRewardedLoading.value = false
                        _isRewardedReady.value = false
                        loadedAd.show(activity) {
                            onRewardEarned()
                            preloadRewardedAd(personalizedAds)
                        }
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        _isRewardedLoading.value = false
                        _isRewardedReady.value = false
                        onUnavailable("Rewarded ad unavailable right now (${error.message}). Check network or Play Services.")
                    }
                }
            )
        }
    }

    fun preloadInterstitialAd(personalizedAds: Boolean) {
        if (isInterstitialLoading || interstitialAd != null) return
        isInterstitialLoading = true
        val adUnitId = context.getString(R.string.admob_interstitial_id)
        try {
            InterstitialAd.load(
                context,
                adUnitId,
                buildAdRequest(personalizedAds),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialAd = ad
                        isInterstitialLoading = false
                        Log.d(TAG, "Interstitial ad loaded.")
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        interstitialAd = null
                        isInterstitialLoading = false
                        Log.w(TAG, "Interstitial ad failed to load: ${error.message}")
                    }
                }
            )
        } catch (e: Exception) {
            isInterstitialLoading = false
            Log.e(TAG, "Error loading interstitial ad", e)
        }
    }

    fun showInterstitialIfReady(
        activity: Activity?,
        isProUser: Boolean,
        personalizedAds: Boolean,
        onComplete: () -> Unit = {}
    ) {
        if (isProUser || activity == null || activity.isFinishing || activity.isDestroyed) {
            onComplete()
            return
        }

        val now = System.currentTimeMillis()
        val cooldownMs = 90_000L
        if (now - lastInterstitialShownAtMs < cooldownMs) {
            preloadInterstitialAd(personalizedAds)
            onComplete()
            return
        }

        val ad = interstitialAd
        if (ad == null) {
            preloadInterstitialAd(personalizedAds)
            onComplete()
            return
        }

        interstitialAd = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdShowedFullScreenContent() {
                lastInterstitialShownAtMs = System.currentTimeMillis()
            }

            override fun onAdDismissedFullScreenContent() {
                preloadInterstitialAd(personalizedAds)
                onComplete()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                Log.w(TAG, "Interstitial failed to show: ${adError.message}")
                preloadInterstitialAd(personalizedAds)
                onComplete()
            }
        }
        ad.show(activity)
    }
}

@Composable
fun AdMobBannerBar(
    adManager: StudioAdManager,
    personalizedAds: Boolean,
    isProUser: Boolean,
    modifier: Modifier = Modifier
) {
    if (isProUser) return

    var adFailed by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .height(54.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(StudioSurfaceElevated)
            .border(1.dp, StudioBorder, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (adFailed) {
            Text(
                text = "Ad Space • Upgrade to Pro for an ad-free darkroom",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        } else {
            AndroidView(
                factory = { ctx ->
                    AdView(ctx).apply {
                        setAdSize(AdSize.BANNER)
                        adUnitId = ctx.getString(R.string.admob_banner_id)
                        adListener = object : AdListener() {
                            override fun onAdFailedToLoad(error: LoadAdError) {
                                adFailed = true
                            }
                        }
                        loadAd(adManager.buildAdRequest(personalizedAds))
                    }
                }
            )
        }
    }
}
