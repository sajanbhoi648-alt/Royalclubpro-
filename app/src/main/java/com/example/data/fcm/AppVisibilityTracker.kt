package com.example.data.fcm

/**
 * Tells the rest of the app if the member can see a screen right now.
 * The push service uses it to avoid a second copy of the same notification
 * when the in-app banner already shows the update.
 */
object AppVisibilityTracker {
    @Volatile
    var isVisible: Boolean = false
}
