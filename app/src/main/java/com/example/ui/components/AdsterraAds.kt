package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/**
 * ADSTERRA CONFIG - paste your values from the Adsterra dashboard.
 *
 * BANNER_KEY : the "key" inside your banner code (atOptions = { 'key' : '...' })
 * SMARTLINK  : your Direct Link / Smartlink URL
 */
object AdsterraConfig {
    const val ENABLED = true
    const val BANNER_KEY = "YOUR_BANNER_KEY"
    const val BANNER_WIDTH = 320
    const val BANNER_HEIGHT = 50
    const val SMARTLINK = "https://www.profitablecpmrate.com/YOUR_SMARTLINK"

    // Show a smartlink after every N videos played
    const val SMARTLINK_EVERY_N_VIDEOS = 5
}

/** Banner ad (HTML/JS banner rendered inside a WebView). */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AdsterraBanner(modifier: Modifier = Modifier) {
    if (!AdsterraConfig.ENABLED || AdsterraConfig.BANNER_KEY == "YOUR_BANNER_KEY") return

    val html = """
        <html><head>
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <style>html,body{margin:0;padding:0;background:transparent;display:flex;justify-content:center;align-items:center;}</style>
        </head><body>
        <script type="text/javascript">
          atOptions = {
            'key' : '${AdsterraConfig.BANNER_KEY}',
            'format' : 'iframe',
            'height' : ${AdsterraConfig.BANNER_HEIGHT},
            'width' : ${AdsterraConfig.BANNER_WIDTH},
            'params' : {}
          };
        </script>
        <script type="text/javascript" src="https://www.highperformanceformat.com/${AdsterraConfig.BANNER_KEY}/invoke.js"></script>
        </body></html>
    """.trimIndent()

    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .height((AdsterraConfig.BANNER_HEIGHT + 4).dp),
        factory = { ctx ->
            WebView(ctx).apply {
                setBackgroundColor(0)
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                // Open ad clicks in the browser, not inside the banner
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView,
                        request: WebResourceRequest
                    ): Boolean {
                        return try {
                            ctx.startActivity(
                                Intent(Intent.ACTION_VIEW, request.url)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                            true
                        } catch (e: Exception) {
                            false
                        }
                    }
                }
                loadDataWithBaseURL("https://www.highperformanceformat.com", html, "text/html", "utf-8", null)
            }
        },
        onRelease = { it.destroy() }
    )
}

/** Smartlink helper: call showIfDue() when a video starts. */
object AdsterraSmartlink {
    private var played = 0

    fun showIfDue(context: Context) {
        if (!AdsterraConfig.ENABLED) return
        played++
        if (played % AdsterraConfig.SMARTLINK_EVERY_N_VIDEOS == 0) open(context)
    }

    fun open(context: Context) {
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(AdsterraConfig.SMARTLINK))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) { }
    }
}
