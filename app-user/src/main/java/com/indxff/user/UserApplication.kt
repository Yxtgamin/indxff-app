package com.indxff.user

import android.app.Application
import com.indxff.core.data.FirebaseClient
import com.indxff.user.fcm.IndxffUserMessagingService

/**
 * Application entry point for INDxFF User App (com.indxff.user).
 * Initializes Firebase services from app-user/google-services.json (project "indxff")
 * and registers default FCM notification channels.
 */
class UserApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseClient.initialize(this)
        IndxffUserMessagingService.ensureChannels(this)
        runCatching {
            FirebaseClient.messaging.subscribeToTopic("all_users")
        }
    }
}
