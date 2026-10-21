package com.example.ads

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.BuildConfig
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.appopen.AppOpenAd

/** Banner sizes used in the app. */
enum class AdMobSize(val adSize: AdSize) {
    /** 320x50 "little" banner. */
    SMALL(AdSize.BANNER),
    /** 300x250 medium rectangle. */
    RECTANGLE(AdSize.MEDIUM_RECTANGLE)
}

/**
 * AdMob ad unit IDs.
 * App ID (in AndroidManifest.xml): ca-app-pub-4481348484438026~3689174931
 *
 * Debug builds automatically use Google's official TEST ad units, so you never
 * click your own live ads by accident (that can get an AdMob account suspended).
 */
object AdMobUnits {
    private const val TEST_BANNER = "ca-app-pub-3940256099942544/6300978111"
    private const val TEST_APP_OPEN = "ca-app-pub-3940256099942544/9257395921"

    private fun live(id: String) = if (BuildConfig.DEBUG) TEST_BANNER else id

    /** Little banner. */
    val LITTLE_BANNER get() = live("ca-app-pub-4481348484438026/4566749122")
    /** Little ads 2. */
    val LITTLE_ADS_2 get() = live("ca-app-pub-4481348484438026/7433866870")
    val BANNER_1 get() = live("ca-app-pub-4481348484438026/4047874373")
    val BANNER_2 get() = live("ca-app-pub-4481348484438026/2926364394")
    val BANNER_3 get() = live("ca-app-pub-4481348484438026/1429449890")
    /** Banner 4 was given with the same unit ID as Banner 3. */
    val BANNER_4 get() = live("ca-app-pub-4481348484438026/1429449890")

    /** Shown when the app opens. */
    val APP_OPEN get() = if (BuildConfig.DEBUG) TEST_APP_OPEN else "ca-app-pub-4481348484438026/1269667795"
}

object AdMobConfig {
    const val ENABLED = true

    /** In-feed ads: one ad after every N items. 0 = no in-feed ads. */
    const val FOLDER_EVERY = 0
    const val VIDEO_EVERY = 8
    const val MAX_FEED_ADS = 5

    /** Inside a folder: 4 videos, small ad, 4 videos, small ad ... */
    const val FOLDER_VIDEO_EVERY = 4
    const val FOLDER_VIDEO_MAX_ADS = 20
}

/** A list row: either a real item or an in-feed ad slot. */
sealed class FeedEntry<out T> {
    data class Item<T>(val value: T) : FeedEntry<T>()
    data class AdSlot(val index: Int) : FeedEntry<Nothing>()
}

/** Inserts an ad slot after every [every] items (max [maxAds]). */
fun <T> withAdSlots(items: List<T>, every: Int, maxAds: Int = AdMobConfig.MAX_FEED_ADS): List<FeedEntry<T>> {
    if (!AdMobConfig.ENABLED || every <= 0) return items.map { FeedEntry.Item(it) }
    val out = ArrayList<FeedEntry<T>>(items.size + maxAds)
    var ads = 0
    items.forEachIndexed { i, item ->
        out.add(FeedEntry.Item(item))
        // No ad right after the very last item.
        if ((i + 1) % every == 0 && i != items.lastIndex && ads < maxAds) {
            out.add(FeedEntry.AdSlot(ads++))
        }
    }
    return out
}

/** Call once from Application.onCreate. */
fun initAdMob(context: Context) {
    if (!AdMobConfig.ENABLED) return
    val app = context.applicationContext
    Thread { try { MobileAds.initialize(app) {} } catch (_: Throwable) { /* e.g. Fire devices without Google services */ } }.start()
}

/** In-feed ad shown between list items. */
@Composable
fun InFeedAd(slotKey: String, modifier: Modifier = Modifier, small: Boolean = false) {
    AdMobBanner(
        unitId = if (small) AdMobUnits.LITTLE_ADS_2 else AdMobUnits.BANNER_2,
        size = if (small) AdMobSize.SMALL else AdMobSize.RECTANGLE,
        modifier = modifier.padding(vertical = 6.dp)
    )
}

/** AdMob banner. Takes no space until an ad has loaded, and collapses if loading fails. */
@Composable
fun AdMobBanner(
    unitId: String,
    modifier: Modifier = Modifier,
    size: AdMobSize = AdMobSize.SMALL,
    fillWidth: Boolean = true
) {
    if (!AdMobConfig.ENABLED) return
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var failed by remember(unitId) { mutableStateOf(false) }
    if (failed) return

    val adView = remember(unitId, size) {
        AdView(context).apply {
            setAdSize(size.adSize)
            adUnitId = unitId
            adListener = object : AdListener() {
                override fun onAdFailedToLoad(error: LoadAdError) {
                    failed = true
                }
            }
            loadAd(AdRequest.Builder().build())
        }
    }

    DisposableEffect(adView, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> adView.pause()
                Lifecycle.Event.ON_RESUME -> adView.resume()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            adView.destroy()
        }
    }

    Box(
        modifier = modifier.then(if (fillWidth) Modifier.fillMaxWidth() else Modifier),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(factory = { adView })
    }
}

/** App-open ad: loads when the app starts and shows as soon as it is ready. */
object AppOpenAdManager {
    /** If the ad takes longer than this to load, skip it (user is already using the app). */
    private const val MAX_WAIT_MS = 5_000L
    private var showing = false

    fun loadAndShow(activity: Activity) {
        if (!AdMobConfig.ENABLED || showing) return
        val startedAt = android.os.SystemClock.elapsedRealtime()
        AppOpenAd.load(
            activity.applicationContext,
            AdMobUnits.APP_OPEN,
            AdRequest.Builder().build(),
            object : AppOpenAd.AppOpenAdLoadCallback() {
                override fun onAdLoaded(ad: AppOpenAd) {
                    val tooLate = android.os.SystemClock.elapsedRealtime() - startedAt > MAX_WAIT_MS
                    if (tooLate || activity.isFinishing || activity.isDestroyed) return
                    ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                        override fun onAdDismissedFullScreenContent() { showing = false }
                        override fun onAdFailedToShowFullScreenContent(error: com.google.android.gms.ads.AdError) {
                            showing = false
                        }
                    }
                    showing = true
                    ad.show(activity)
                }

                override fun onAdFailedToLoad(error: LoadAdError) { /* just continue into the app */ }
            }
        )
    }
}
