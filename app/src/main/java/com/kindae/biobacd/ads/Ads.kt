package com.kindae.biobacd.ads

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import android.util.Log
import android.view.ViewGroup
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.kindae.biobacd.BuildConfig
import com.kindae.biobacd.data.Prefs
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Publicité AdMob : consentement (UMP) puis bannière et interstitiel.
 * Toute erreur est ignorée pour ne jamais bloquer la lecture hors connexion.
 */
object Ads {
    private const val TAG = "Ads"
    private const val INTERSTITIAL_INTERVAL_MS = 4 * 60 * 1000L
    private const val OPENS_BEFORE_INTERSTITIAL = 4

    private val initialized = AtomicBoolean(false)
    private var consent: ConsentInformation? = null
    private var interstitial: InterstitialAd? = null
    private var loading = false
    private var opens = 0
    private var lastShown = 0L

    /** À appeler une fois depuis l'accueil ; onReady est rappelé quand les annonces sont autorisées. */
    fun start(activity: Activity, onReady: () -> Unit) {
        runCatching {
            val info = UserMessagingPlatform.getConsentInformation(activity).also { consent = it }
            info.requestConsentInfoUpdate(
                activity,
                ConsentRequestParameters.Builder().build(),
                {
                    UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                        if (info.canRequestAds()) initialize(activity, onReady)
                    }
                },
                { error -> Log.w(TAG, "Consentement : ${error.message}") },
            )
            // Consentement déjà connu d'une session précédente.
            if (info.canRequestAds()) initialize(activity, onReady)
        }.onFailure { Log.w(TAG, "Publicité indisponible", it) }
    }

    private fun initialize(activity: Activity, onReady: () -> Unit) {
        if (!initialized.compareAndSet(false, true)) return
        val app = activity.applicationContext
        Thread {
            runCatching { MobileAds.initialize(app) }
            activity.runOnUiThread {
                if (!activity.isFinishing && !activity.isDestroyed) onReady()
                preload(app)
            }
        }.start()
    }

    val ready: Boolean get() = initialized.get()

    fun privacyOptionsRequired(): Boolean =
        consent?.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    fun showPrivacyOptions(activity: Activity) {
        runCatching { UserMessagingPlatform.showPrivacyOptionsForm(activity) {} }
    }

    fun banner(activity: Activity, container: ViewGroup): AdView? {
        if (!ready) return null
        return runCatching {
            val metrics = activity.resources.displayMetrics
            val widthDp = (metrics.widthPixels / metrics.density).toInt()
            AdView(activity).apply {
                adUnitId = BuildConfig.BANNER_ID
                setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(activity, widthDp))
                container.removeAllViews()
                container.addView(this)
                loadAd(AdRequest.Builder().build())
            }
        }.getOrNull()
    }

    private fun preload(context: Context) {
        if (!ready || loading || interstitial != null) return
        loading = true
        runCatching {
            InterstitialAd.load(
                context, BuildConfig.INTERSTITIAL_ID, AdRequest.Builder().build(),
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitial = ad
                        loading = false
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        loading = false
                    }
                },
            )
        }.onFailure { loading = false }
    }

    /**
     * Affiche parfois un interstitiel avant d'ouvrir un contenu, sans jamais
     * dépasser une annonce toutes les quelques minutes, puis exécute [then].
     */
    fun beforeOpening(activity: Activity, then: () -> Unit) {
        opens++
        val ad = interstitial
        val now = SystemClock.elapsedRealtime()
        val due = opens >= OPENS_BEFORE_INTERSTITIAL &&
            (lastShown == 0L || now - lastShown >= INTERSTITIAL_INTERVAL_MS) &&
            System.currentTimeMillis() - Prefs.lastInterstitial >= INTERSTITIAL_INTERVAL_MS
        if (ad == null || !due) {
            if (ad == null) preload(activity.applicationContext)
            then()
            return
        }
        interstitial = null
        opens = 0
        lastShown = now
        Prefs.lastInterstitial = System.currentTimeMillis()
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                preload(activity.applicationContext)
                then()
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                preload(activity.applicationContext)
                then()
            }
        }
        runCatching { ad.show(activity) }.onFailure { then() }
    }
}
