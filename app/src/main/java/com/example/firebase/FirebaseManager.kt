package com.example.firebase

import android.content.Context
import android.util.Log
import com.example.R
import com.example.ai.FirebaseInitializationGuard
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Thread-safe singleton providing lazy-initialized [FirebaseAuth] and [FirebaseFirestore]
 * instances guarded by explicit Firebase initialization verification.
 */
object FirebaseManager {
    private const val TAG = "FirebaseManager"

    @Volatile
    private var appContext: Context? = null

    @Volatile
    var lastError: String? = null
        private set

    /**
     * Initializes the default [FirebaseApp] using [context] if it has not been initialized yet.
     * Returns true when Firebase is ready for service access.
     */
    @Synchronized
    fun initialize(context: Context): Boolean {
        val applicationContext = context.applicationContext
        appContext = applicationContext
        val firebaseApp = FirebaseInitializationGuard.ensureInitialized(applicationContext)
        lastError = FirebaseInitializationGuard.lastInitError
        return firebaseApp != null
    }

    /**
     * Verification method that checks whether Firebase is initialized before any Firebase
     * service is accessed. If [context] is supplied and Firebase is not yet initialized,
     * this attempts initialization first.
     */
    fun isFirebaseInitialized(context: Context? = appContext): Boolean {
        if (context != null) {
            appContext = context.applicationContext
        }

        val existingApps = runCatching {
            val ctx = appContext
            if (ctx != null) FirebaseApp.getApps(ctx) else listOf(FirebaseApp.getInstance())
        }.getOrNull().orEmpty()

        if (existingApps.isNotEmpty()) {
            if (appContext == null) {
                appContext = runCatching { existingApps.first().applicationContext }.getOrNull()
            }
            lastError = null
            return true
        }

        val targetContext = context?.applicationContext ?: appContext
        return if (targetContext != null) {
            initialize(targetContext)
        } else {
            lastError = FirebaseInitializationGuard.lastInitError
                ?: "Default FirebaseApp is not initialized. Call FirebaseManager.initialize(context) first."
            false
        }
    }

    /**
     * Verifies Firebase initialization and throws [IllegalStateException] if Firebase is not ready.
     */
    fun requireInitialized(context: Context? = appContext): FirebaseApp {
        val targetContext = (context ?: appContext)?.applicationContext
        if (targetContext != null) {
            appContext = targetContext
            val app = FirebaseInitializationGuard.requireInitialized(targetContext)
            lastError = null
            return app
        }
        if (isFirebaseInitialized(null)) {
            return FirebaseApp.getInstance()
        }
        val diagnostic = lastError
            ?: "Default FirebaseApp is not initialized. Call FirebaseManager.initialize(context) before accessing Firebase services."
        runCatching { Log.e(TAG, diagnostic) }
        throw IllegalStateException(diagnostic)
    }

    /**
     * Lazy-initialized [FirebaseAuth] singleton.
     * Enforces [requireInitialized] before accessing [Firebase.auth].
     */
    val auth: FirebaseAuth by lazy {
        requireInitialized()
        Firebase.auth
    }

    /**
     * Lazy-initialized [FirebaseFirestore] singleton targeting the provisioned database ID.
     * Enforces [requireInitialized] before accessing [FirebaseFirestore.getInstance].
     */
    val firestore: FirebaseFirestore by lazy {
        val firebaseApp = requireInitialized()
        val ctx = appContext ?: firebaseApp.applicationContext
        val databaseId = ctx.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(firebaseApp, databaseId)
    }

    /**
     * Returns [auth] only after [isFirebaseInitialized] succeeds, or null if Firebase is not ready.
     */
    fun getAuthOrNull(context: Context? = appContext): FirebaseAuth? {
        if (!isFirebaseInitialized(context)) return null
        return runCatching { auth }
            .onFailure { err -> runCatching { Log.e(TAG, "Unable to access FirebaseAuth after initialization check", err) } }
            .getOrNull()
    }

    /**
     * Returns [firestore] only after [isFirebaseInitialized] succeeds, or null if Firebase is not ready.
     */
    fun getFirestoreOrNull(context: Context? = appContext): FirebaseFirestore? {
        if (!isFirebaseInitialized(context)) return null
        return runCatching { firestore }
            .onFailure { err -> runCatching { Log.e(TAG, "Unable to access FirebaseFirestore after initialization check", err) } }
            .getOrNull()
    }
}
