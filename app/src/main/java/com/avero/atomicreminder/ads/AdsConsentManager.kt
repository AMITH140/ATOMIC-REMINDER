package com.avero.atomicreminder.ads

import android.app.Activity
import android.app.Application
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

class AdsConsentManager(private val app: Application) {
    private val consentInformation: ConsentInformation = UserMessagingPlatform.getConsentInformation(app)
    private val adsInitialized = AtomicBoolean(false)

    private val _canRequestAds = MutableStateFlow(false)
    val canRequestAds: StateFlow<Boolean> = _canRequestAds.asStateFlow()

    private val _privacyOptionsRequired = MutableStateFlow(false)
    val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired.asStateFlow()

    fun gatherConsent(activity: Activity, onComplete: () -> Unit = {}) {
        val params = ConsentRequestParameters.Builder().build()
        consentInformation.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                    refreshAndMaybeInit()
                    onComplete()
                }
            },
            {
                refreshAndMaybeInit()
                onComplete()
            },
        )
        if (consentInformation.canRequestAds()) {
            refreshAndMaybeInit()
        }
    }

    fun showPrivacyOptions(activity: Activity, onComplete: () -> Unit = {}) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) {
            refreshAndMaybeInit()
            onComplete()
        }
    }

    private fun refreshAndMaybeInit() {
        val allowed = consentInformation.canRequestAds()
        _canRequestAds.value = allowed
        _privacyOptionsRequired.value =
            consentInformation.privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
        if (allowed) initializeAds()
    }

    private fun initializeAds() {
        if (!adsInitialized.compareAndSet(false, true)) return
        try {
            MobileAds.initialize(app) {}
        } catch (_: Exception) {
            adsInitialized.set(false)
        }
    }
}
