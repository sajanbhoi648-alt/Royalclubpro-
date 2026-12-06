package com.example.data.firebase

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf

private const val FIREBASE_ACCESS_TAG = "FirebaseAccess"

private fun logFirebaseWarning(message: String) {
    runCatching { Log.w(FIREBASE_ACCESS_TAG, message) }
}

fun ensureFirebaseInitialized(context: Context): FirebaseApp? {
    val appContext = context.applicationContext ?: context
    return try {
        FirebaseApp.getApps(appContext).firstOrNull()
            ?: FirebaseApp.initializeApp(appContext)
    } catch (t: Throwable) {
        logFirebaseWarning("FirebaseApp initialization unavailable: ${t.message}")
        null
    }
}

fun safeFirebaseAuth(context: Context? = null): FirebaseAuth? {
    if (context != null) {
        ensureFirebaseInitialized(context) ?: return null
    }
    return try {
        Firebase.auth
    } catch (t: Throwable) {
        logFirebaseWarning("FirebaseAuth unavailable: ${t.message}")
        null
    }
}

fun safeFirebaseUser(context: Context? = null): FirebaseUser? {
    return try {
        safeFirebaseAuth(context)?.currentUser
    } catch (t: Throwable) {
        logFirebaseWarning("FirebaseUser unavailable: ${t.message}")
        null
    }
}

fun safeAuthStateFlow(context: Context): Flow<FirebaseUser?> {
    return try {
        val auth = safeFirebaseAuth(context) ?: return flowOf(null)
        auth.authStateFlow().catch { t ->
            logFirebaseWarning("Auth state stream error: ${t.message}")
            emit(null)
        }
    } catch (t: Throwable) {
        logFirebaseWarning("Unable to observe FirebaseAuth state: ${t.message}")
        flowOf(null)
    }
}

fun safeFirebaseFirestore(context: Context): FirebaseFirestore? {
    val app = ensureFirebaseInitialized(context) ?: return null
    return try {
        val dbId = context.applicationContext.getString(R.string.firestore_database_id)
        if (dbId.isNotBlank()) {
            FirebaseFirestore.getInstance(app, dbId)
        } else {
            FirebaseFirestore.getInstance(app)
        }
    } catch (t: Throwable) {
        logFirebaseWarning("FirebaseFirestore unavailable: ${t.message}")
        null
    }
}
