package com.indxff.admin

import android.app.Application
import com.indxff.admin.fcm.IndxffAdminMessagingService
import com.indxff.core.data.FirebaseClient

/**
 * Application entry point for INDxFF Admin App (com.indxff.admin).
 * Initializes Firebase services from app-admin/google-services.json (project "indxff")
 * and registers admin FCM notification channels.
 */
class AdminApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        FirebaseClient.initialize(this)
        IndxffAdminMessagingService.ensureChannels(this)
    }
}
