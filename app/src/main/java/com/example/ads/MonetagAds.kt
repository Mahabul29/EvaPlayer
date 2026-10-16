package com.example.ads

import android.app.Application
import co.notix.interstitial.InterstitialLoader
import co.notix.interstitial.NotixInterstitial

/**
 * MONETAG (Notix In-App SDK) CONFIG
 *
 * Get the Zone ID from publishers.monetag.com -> Android Apps -> your app -> Interstitial.
 * NOTE: the zone from your website sw.js (12046293) is a WEB zone and will NOT work here.
 */
object MonetagConfig {
    const val ENABLED = true
    const val INTERSTITIAL_ZONE_ID = 0          // <- put your Android Interstitial Zone ID here
    const val SHOW_EVERY_N_VIDEOS = 3           // show 1 interstitial per N videos opened
}

object MonetagAds {
    private var loader: InterstitialLoader? = null
    private var opened = 0

    /** Call once from Application.onCreate(). */
    fun init(app: Application) {
        if (!MonetagConfig.ENABLED || MonetagConfig.INTERSTITIAL_ZONE_ID == 0) return
        try {
