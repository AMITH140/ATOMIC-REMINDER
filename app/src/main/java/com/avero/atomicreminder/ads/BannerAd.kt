package com.avero.atomicreminder.ads

import android.view.ViewGroup
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.avero.atomicreminder.AtomicReminderApplication
import com.avero.atomicreminder.BuildConfig
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError

@Composable
fun AdaptiveBannerAd(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val app = context.applicationContext as AtomicReminderApplication
    val canRequestAds by app.container.adsConsent.canRequestAds.collectAsStateWithLifecycle()
    val widthDp = LocalConfiguration.current.screenWidthDp
    var visible by remember { mutableStateOf(true) }
    var adView by remember { mutableStateOf<AdView?>(null) }

    if (!canRequestAds || !visible) return

    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight(),
        factory = { ctx ->
            AdView(ctx).apply {
                setAdSize(
                    AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(ctx, widthDp),
                )
                adUnitId = BuildConfig.ADMOB_BANNER_UNIT_ID
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                )
                adListener = object : AdListener() {
                    override fun onAdFailedToLoad(error: LoadAdError) {
                        visible = false
                    }
                }
                try {
                    loadAd(AdRequest.Builder().build())
                } catch (_: Exception) {
                    visible = false
                }
            }
        },
        update = { view ->
            adView = view
        },
    )

    DisposableEffect(Unit) {
        onDispose {
            adView?.destroy()
            adView = null
        }
    }
}

@Composable
fun BannerSlot(show: Boolean) {
    if (!show) {
        androidx.compose.foundation.layout.Spacer(Modifier.height(0.dp))
        return
    }
    AdaptiveBannerAd()
}
