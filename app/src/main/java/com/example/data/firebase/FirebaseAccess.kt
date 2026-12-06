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
import kotlinx.coroutines.flow.flowOf

private const val FIREBASE_ACCESS_TAG = "FirebaseAccess"

fun ensureFirebaseInitialized(context: Context): FirebaseApp? {
    val appContext = context.applicationContext
    return try {
        FirebaseApp.getApps(appContext).firstOrNull()
            ?: FirebaseApp.initializeApp(appContext)
    } catch (e: Exception) {
        Log.w(FIREBASE_ACCESS_TAG, "FirebaseApp initialization unavailable: ${e.message}")
        null
    }
}

fun safeFirebaseAuth(context: Context? = null): FirebaseAuth? {
    if (context != null) {
        ensureFirebaseInitialized(context) ?: return null
    }
    return try {
        Firebase.auth
    } catch (e: IllegalStateException) {
        Log.w(FIREBASE_ACCESS_TAG, "FirebaseAuth unavailable: ${e.message}")
        null
    }
}

fun safeFirebaseUser(context: Context? = null): FirebaseUser? =
    safeFirebaseAuth(context)?.currentUser

fun safeAuthStateFlow(context: Context): Flow<FirebaseUser?> {
    val auth = safeFirebaseAuth(context) ?: return flowOf(null)
    return auth.authStateFlow()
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
    } catch (e: Exception) {
        Log.w(FIREBASE_ACCESS_TAG, "FirebaseFirestore unavailable: ${e.message}")
        null
    }
}
