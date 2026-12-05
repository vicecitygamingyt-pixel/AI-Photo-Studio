package com.example.data

import android.app.ActivityManager
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore: DataStore<Preferences> by preferencesDataStore(name = "ai_photo_studio_prefs")

class StudioPreferencesRepository(private val context: Context) {

    private object Keys {
        val PRIVACY_CONSENT_ACCEPTED = booleanPreferencesKey("privacy_consent_accepted")
        val HAS_ANSWERED_CONSENT = booleanPreferencesKey("has_answered_consent")
        val PERSONALIZED_ADS_ALLOWED = booleanPreferencesKey("personalized_ads_allowed")
        val IS_PRO_USER = booleanPreferencesKey("is_pro_user")
        val PRO_PLAN_NAME = stringPreferencesKey("pro_plan_name")
        val REWARDED_CREDITS = intPreferencesKey("rewarded_credits")
        val ECO_MEMORY_MODE = booleanPreferencesKey("eco_memory_mode")
    }

    private val defaultEcoMode: Boolean by lazy {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalRamGb = memInfo.totalMem / (1024.0 * 1024.0 * 1024.0)
        totalRamGb in 0.1..3.2 || (am?.isLowRamDevice == true)
    }

    val preferencesFlow: Flow<StudioPreferences> = context.studioDataStore.data.map { prefs ->
        StudioPreferences(
            privacyConsentAccepted = prefs[Keys.PRIVACY_CONSENT_ACCEPTED] ?: false,
            hasAnsweredConsent = prefs[Keys.HAS_ANSWERED_CONSENT] ?: false,
            personalizedAdsAllowed = prefs[Keys.PERSONALIZED_ADS_ALLOWED] ?: false,
            isProUser = prefs[Keys.IS_PRO_USER] ?: false,
            proPlanName = prefs[Keys.PRO_PLAN_NAME] ?: "Free Studio",
            rewardedCredits = prefs[Keys.REWARDED_CREDITS] ?: 3,
            ecoMemoryMode = prefs[Keys.ECO_MEMORY_MODE] ?: defaultEcoMode
        )
    }

    suspend fun savePrivacyConsent(accepted: Boolean, personalizedAds: Boolean) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.HAS_ANSWERED_CONSENT] = true
            prefs[Keys.PRIVACY_CONSENT_ACCEPTED] = accepted
            prefs[Keys.PERSONALIZED_ADS_ALLOWED] = personalizedAds
        }
    }

    suspend fun setProSubscription(isPro: Boolean, planName: String) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.IS_PRO_USER] = isPro
            prefs[Keys.PRO_PLAN_NAME] = planName
        }
    }

    suspend fun addRewardedCredits(delta: Int) {
        context.studioDataStore.edit { prefs ->
            val current = prefs[Keys.REWARDED_CREDITS] ?: 3
            prefs[Keys.REWARDED_CREDITS] = (current + delta).coerceAtLeast(0)
        }
    }

    suspend fun consumeProCredit(): Boolean {
        var consumed = false
        context.studioDataStore.edit { prefs ->
            val isPro = prefs[Keys.IS_PRO_USER] ?: false
            if (isPro) {
                consumed = true
            } else {
                val current = prefs[Keys.REWARDED_CREDITS] ?: 3
                if (current > 0) {
                    prefs[Keys.REWARDED_CREDITS] = current - 1
                    consumed = true
                }
            }
        }
        return consumed
    }

    suspend fun setEcoMemoryMode(enabled: Boolean) {
        context.studioDataStore.edit { prefs ->
            prefs[Keys.ECO_MEMORY_MODE] = enabled
        }
    }
}
