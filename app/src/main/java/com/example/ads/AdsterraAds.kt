package com.example.ads

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp

/** Adsterra iframe ad formats (key, width, height). */
enum class AdsterraFormat(val key: String, val w: Int, val h: Int) {
    BANNER_320x50("40157a0453352e4b3e8aa0979909fe7a", 320, 50),
    RECT_300x250("e7cd884636db86161514ff1d742cfea0", 300, 250),
    SKY_160x300("639cef3d5f00fd992b658bb2f7438a61", 160, 300),
    SKY_160x600("9b95ebea07f2561bd7c74705119458b9", 160, 600)
}

object AdsterraConfig {
    const val ENABLED = true
    // Base URL used as the page origin for the ad script (any https URL works).
    const val BASE_URL = "https://www.highrevenueformat.com/"
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AdsterraBanner(
    format: AdsterraFormat,
    modifier: Modifier = Modifier,
    scale: Float = 1f,
    fillWidth: Boolean = true
) {
    if (!AdsterraConfig.ENABLED) return

    val html = remember(format) {
        """
        <!DOCTYPE html><html><head>
        <meta name="viewport" content="width=device-width, initial-scale=1.0">
        <style>html,body{margin:0;padding:0;background:transparent;overflow:hidden;}
        body{display:flex;justify-content:center;align-items:flex-start;}</style>
        </head><body>
        <script>
          atOptions = {
            'key' : '${format.key}',
            'format' : 'iframe',
            'height' : ${format.h},
            'width' : ${format.w},
            'params' : {}
          };
        </script>
        <script src="https://www.highrevenueformat.com/${format.key}/invoke.js"></script>
        </body></html>
        """.trimIndent()
    }

    Box(
        modifier = modifier.then(if (fillWidth) Modifier.fillMaxWidth() else Modifier),
        contentAlignment = Alignment.Center
    ) {
        // Outer box has the (scaled) size the layout sees; the WebView keeps the real
        // ad size and is scaled down visually so the ad itself is not cropped.
        Box(
            modifier = Modifier
                .width((format.w * scale).dp)
                .height((format.h * scale).dp),
            contentAlignment = Alignment.Center
        ) {
        AndroidView(
            modifier = Modifier
                .requiredSize(format.w.dp, format.h.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(0)
                    isVerticalScrollBarEnabled = false
                    isHorizontalScrollBarEnabled = false
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.javaScriptCanOpenWindowsAutomatically = true
                    settings.setSupportMultipleWindows(false)
                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    webViewClient = WebViewClient()
                    loadDataWithBaseURL(AdsterraConfig.BASE_URL, html, "text/html", "utf-8", null)
                }
            },
            onRelease = { it.destroy() }
        )
        }
    }
}
