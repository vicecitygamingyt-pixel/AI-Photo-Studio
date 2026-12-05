package com.example.ai

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"

object FirebaseInitializationGuard {
    @Volatile
    var isInitialized: Boolean = false
        private set

    @Volatile
    var lastInitError: String? = null
        private set

    fun ensureInitialized(context: Context): FirebaseApp? {
        val appContext = context.applicationContext
        val existingApps = runCatching { FirebaseApp.getApps(appContext) }.getOrNull().orEmpty()
        if (existingApps.isNotEmpty()) {
            isInitialized = true
            lastInitError = null
            return FirebaseApp.getInstance()
        }

        val defaultApp = runCatching { FirebaseApp.initializeApp(appContext) }.getOrNull()
        if (defaultApp != null) {
            isInitialized = true
            lastInitError = null
            Log.d(TAG, "Default FirebaseApp initialized via resource options.")
            return defaultApp
        }

        // Fallback: construct FirebaseOptions explicitly if generated resources exist under packageName
        val appId = readStringResource(appContext, "google_app_id")
        val apiKey = readStringResource(appContext, "google_api_key")
        val projectId = readStringResource(appContext, "project_id")
        val storageBucket = readStringResource(appContext, "google_storage_bucket")
        val senderId = readStringResource(appContext, "gcm_defaultSenderId")

        if (!appId.isNullOrBlank() && !apiKey.isNullOrBlank()) {
            val builder = FirebaseOptions.Builder()
                .setApplicationId(appId)
                .setApiKey(apiKey)
            if (!projectId.isNullOrBlank()) builder.setProjectId(projectId)
            if (!storageBucket.isNullOrBlank()) builder.setStorageBucket(storageBucket)
            if (!senderId.isNullOrBlank()) builder.setGcmSenderId(senderId)

            val builtApp = runCatching {
                FirebaseApp.initializeApp(appContext, builder.build())
            }.getOrNull()
            if (builtApp != null) {
                isInitialized = true
                lastInitError = null
                Log.d(TAG, "Default FirebaseApp initialized with explicit FirebaseOptions.")
                return builtApp
            }
        }

        val diagnostic = "Default FirebaseApp is not initialized for ${appContext.packageName}. " +
            "Ensure app/google-services.json is present and matches applicationId."
        isInitialized = false
        lastInitError = diagnostic
        Log.e(TAG, diagnostic)
        return null
    }

    fun requireInitialized(context: Context): FirebaseApp {
        return ensureInitialized(context)
            ?: throw IllegalStateException(
                lastInitError
                    ?: "Default FirebaseApp is not initialized. Ensure google-services.json is configured."
            )
    }

    private fun readStringResource(context: Context, name: String): String? {
        val resId = context.resources.getIdentifier(name, "string", context.packageName)
        return if (resId != 0) context.getString(resId) else null
    }
}

fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (!com.example.firebase.FirebaseManager.isFirebaseInitialized(context)) {
            Log.e(TAG, "Skipping App Check installation because FirebaseApp failed to initialize.")
            return
        }
        val firebaseApp = com.example.firebase.FirebaseManager.requireInitialized(context)

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = firebaseApp.persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                // Synchronous commit() ensures the debug secret is persisted before provider init.
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
            } else {
                Log.w(TAG, "No debug token found in Intent extra.")
            }

            FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                DebugAppCheckProviderFactory.getInstance()
            )
            Log.d(TAG, "DebugAppCheckProviderFactory installed.")
        } else {
            val resId = context.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                context.packageName
            )
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    Log.e(TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (e: Exception) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}
