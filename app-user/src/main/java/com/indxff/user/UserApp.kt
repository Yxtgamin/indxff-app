package com.indxff.user

import android.app.Application
import com.google.firebase.database.FirebaseDatabase

class UserApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Keep data available offline for a better experience on slow networks.
        runCatching { FirebaseDatabase.getInstance().setPersistenceEnabled(true) }
    }
}
