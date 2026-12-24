package com.disha.app.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.disha.app.BuildConfig
import com.disha.app.ui.designsystem.DishaTheme
import com.disha.app.ui.designsystem.InkBadge
import com.disha.app.ui.designsystem.InkBadgeTone
import com.disha.app.ui.designsystem.SketchButton
import com.disha.app.ui.designsystem.SketchButtonVariant
import com.disha.app.ui.designsystem.SketchCard
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import com.google.android.gms.ads.nativead.NativeAdView
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Policy-safe Google Mobile Ads **Anchored Adaptive Banner**.
 * Shown ONLY at the bottom of browse/list screens (Home, Practice subject/topic list, Tests catalog),
 * and automatically hidden when the user's 2-Hour Ad-Free Focus Pass is active.
 */
@Composable
fun AdMobBannerBar(
    modifier: Modifier = Modifier,
    adUnitId: String = BuildConfig.ADMOB_BANNER_UNIT_ID,
) {
    if (LocalInspectionMode.current || adUnitId.isBlank()) return

    val context = LocalContext.current
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.coerceAtLeast(320)
    val adaptiveSize = remember(context, screenWidthDp) {
        runCatching {
            AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(context, screenWidthDp - 32)
        }.getOrDefault(AdSize.BANNER)
    }

    val adView = remember(adUnitId, adaptiveSize) {
        AdView(context).apply {
            setAdSize(adaptiveSize)
            this.adUnitId = adUnitId
            runCatching {
                loadAd(AdRequest.Builder().build())
            }
        }
    }

    DisposableEffect(adView) {
        onDispose {
            runCatching { adView.destroy() }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        AndroidView(
            factory = { adView },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/**
 * Policy-safe Google Mobile Ads **Native Advanced Feed Card** blended subtly into Disha's
 * Looseleaf warm archival notebook palette. Collapses cleanly to 0dp when offline or unfilled.
 */
@Composable
fun AdMobNativeFeedCard(
    modifier: Modifier = Modifier,
    adUnitId: String = BuildConfig.ADMOB_NATIVE_UNIT_ID,
) {
    if (LocalInspectionMode.current || adUnitId.isBlank()) return

    val context = LocalContext.current
    val colors = DishaTheme.colors
    var loadedAd by remember(adUnitId) { mutableStateOf<NativeAd?>(null) }

    LaunchedEffect(adUnitId) {
        runCatching {
            val loader = AdLoader.Builder(context, adUnitId)
                .forNativeAd { ad ->
                    loadedAd?.destroy()
                    loadedAd = ad
                }
                .withNativeAdOptions(NativeAdOptions.Builder().build())
                .build()
            loader.loadAd(AdRequest.Builder().build())
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { loadedAd?.destroy() }
            loadedAd = null
        }
    }

    val nativeAd = loadedAd ?: return
    val surfaceArgb = colors.paperSurface.toArgb()
    val strokeArgb = colors.inkStrokeSubtle.toArgb()
    val primaryArgb = colors.inkPrimary.toArgb()
    val secondaryArgb = colors.inkSecondary.toArgb()
    val badgeBgArgb = colors.paperSurfaceAlt.toArgb()
    val ctaBgArgb = colors.coralPrimary.toArgb()
    val onCtaArgb = colors.onCoral.toArgb()

    SketchCard(
        modifier = modifier.fillMaxWidth(),
        seed = adUnitId.hashCode(),
        backgroundColor = colors.paperSurface,
        borderColor = colors.inkStrokeSubtle,
        wobble = 0.6.dp,
        elevated = false,
        contentPadding = PaddingValues(12.dp),
    ) {
        AndroidView(
            modifier = Modifier.fillMaxWidth(),
            factory = { ctx ->
                val dp = { v: Int ->
                    TypedValue.applyDimension(
                        TypedValue.COMPLEX_UNIT_DIP,
                        v.toFloat(),
                        ctx.resources.displayMetrics,
                    ).toInt()
                }
                val adView = NativeAdView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                    )
                }
                val root = LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    setBackgroundColor(surfaceArgb)
                }

                // Subtle transparent disclosure pill ("Sponsored · Ad")
                val badge = TextView(ctx).apply {
                    text = "Sponsored · Ad"
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                    setTextColor(secondaryArgb)
                    setPadding(dp(8), dp(2), dp(8), dp(2))
                    background = GradientDrawable().apply {
                        setColor(badgeBgArgb)
                        setStroke(dp(1), strokeArgb)
                        cornerRadius = dp(6).toFloat()
                    }
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                    ).apply { bottomMargin = dp(8) }
                }
                root.addView(badge)

                val headerRow = LinearLayout(ctx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }
                val iconView = ImageView(ctx).apply {
                    layoutParams = LinearLayout.LayoutParams(dp(40), dp(40)).apply {
                        marginEnd = dp(10)
                    }
                }
                val textCol = LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                }
                val headlineView = TextView(ctx).apply {
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                    setTypeface(Typeface.SANS_SERIF, Typeface.BOLD)
                    setTextColor(primaryArgb)
                    maxLines = 2
                }
                val bodyView = TextView(ctx).apply {
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    setTextColor(secondaryArgb)
                    maxLines = 2
                }
                textCol.addView(headlineView)
                textCol.addView(bodyView)
                headerRow.addView(iconView)
                headerRow.addView(textCol)
                root.addView(headerRow)

                val ctaBtn = Button(ctx).apply {
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    isAllCaps = false
                    setTextColor(onCtaArgb)
                    background = GradientDrawable().apply {
                        setColor(ctaBgArgb)
                        cornerRadius = dp(10).toFloat()
                    }
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(40),
                    ).apply { topMargin = dp(10) }
                }
                root.addView(ctaBtn)

                adView.addView(root)
                adView.headlineView = headlineView
                adView.bodyView = bodyView
                adView.iconView = iconView
                adView.callToActionView = ctaBtn
                adView
            },
            update = { adView ->
                (adView.headlineView as? TextView)?.text = nativeAd.headline.orEmpty()
                (adView.bodyView as? TextView)?.text = nativeAd.body.orEmpty()
                val iconDrawable = nativeAd.icon?.drawable
                (adView.iconView as? ImageView)?.apply {
                    setImageDrawable(iconDrawable)
                    visibility = if (iconDrawable != null) android.view.View.VISIBLE else android.view.View.GONE
                }
                (adView.callToActionView as? Button)?.apply {
                    text = nativeAd.callToAction ?: "Learn More"
                }
                adView.setNativeAd(nativeAd)
            },
        )
    }
}

/**
 * Voluntary, high-eCPM **Optional Rewarded Ad** card.
 * Never forced and never blocks mandatory व्याख्या. Lets aspirants optionally watch 1 short ad
 * to unlock a **2-Hour Ad-Free Focus Pass** across all browse feeds.
 */
@Composable
fun RewardedFocusPassCard(
    isAdFreeActive: Boolean,
    remainingMinutes: Int,
    onRewardEarned: () -> Unit,
    modifier: Modifier = Modifier,
    adUnitId: String = BuildConfig.ADMOB_REWARDED_UNIT_ID,
) {
    val colors = DishaTheme.colors
    val context = LocalContext.current
    var isLoadingAd by remember { mutableStateOf(false) }
    var feedbackNote by remember { mutableStateOf<String?>(null) }

    SketchCard(
        modifier = modifier.fillMaxWidth(),
        seed = 941,
        backgroundColor = if (isAdFreeActive) colors.tintMint else colors.paperHighlight,
        borderColor = if (isAdFreeActive) colors.successGreen.copy(alpha = 0.5f) else colors.coralPrimary.copy(alpha = 0.45f),
        accentStripColor = if (isAdFreeActive) colors.successGreen else colors.coralPrimary,
        contentPadding = PaddingValues(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                InkBadge(
                    text = if (isAdFreeActive) "Focus Pass Active · ${remainingMinutes}m left" else "Optional Study Boost",
                    tone = if (isAdFreeActive) InkBadgeTone.SUCCESS else InkBadgeTone.AMBER,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isAdFreeActive) {
                        "2-Hour Ad-Free Study Pass Active"
                    } else {
                        "Unlock 2-Hour Ad-Free Focus Pass"
                    },
                    style = DishaTheme.typography.cardTitle,
                    color = colors.inkPrimary,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isAdFreeActive) {
                        "All browse banners & native ads are paused so you can revise seamlessly."
                    } else {
                        "Watch one optional short ad to pause all browse ads for 2 hours. Mock tests, quizzes & व्याख्या are always ad-free."
                    },
                    style = DishaTheme.typography.bodySmall,
                    color = colors.inkSecondary,
                )
            }
        }

        if (!feedbackNote.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = feedbackNote!!,
                style = DishaTheme.typography.badge,
                color = colors.inkTertiary,
            )
        }

        if (!isAdFreeActive) {
            Spacer(modifier = Modifier.height(10.dp))
            SketchButton(
                text = if (isLoadingAd) "Loading Short Ad…" else "Watch Short Ad · Unlock 2h Ad-Free",
                leadingIcon = if (isLoadingAd) Icons.Rounded.AutoAwesome else Icons.Rounded.PlayCircleOutline,
                variant = SketchButtonVariant.CORAL,
                enabled = !isLoadingAd,
                onClick = {
                    val activity = context.findActivity()
                    if (activity == null || adUnitId.isBlank()) {
                        feedbackNote = "Ad unavailable offline right now."
                        return@SketchButton
                    }
                    isLoadingAd = true
                    feedbackNote = null
                    runCatching {
                        RewardedAd.load(
                            context,
                            adUnitId,
                            AdRequest.Builder().build(),
                            object : RewardedAdLoadCallback() {
                                override fun onAdFailedToLoad(error: LoadAdError) {
                                    isLoadingAd = false
                                    feedbackNote = "No ad available right now — try again when online."
                                }

                                override fun onAdLoaded(rewardedAd: RewardedAd) {
                                    isLoadingAd = false
                                    rewardedAd.show(activity) {
                                        onRewardEarned()
                                    }
                                }
                            },
                        )
                    }.onFailure {
                        isLoadingAd = false
                        feedbackNote = "Unable to load rewarded ad right now."
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
