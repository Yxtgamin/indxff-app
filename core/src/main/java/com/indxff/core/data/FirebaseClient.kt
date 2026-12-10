package com.indxff.core.data

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

data class FirebaseDiagnostics(
    val initialized: Boolean,
    val projectId: String,
    val databaseUrl: String,
    val storageBucket: String,
    val applicationId: String,
)

/**
 * Central Firebase service locator for both :app-user and :app-admin.
 * Reads configuration exclusively from the installed google-services.json (project "indxff").
 */
object FirebaseClient {
    private const val EXPECTED_RTDB_URL =
        "https://indxff-default-rtdb.asia-southeast1.firebasedatabase.app"
    private const val FUNCTIONS_REGION = "asia-southeast1"

    @Volatile
    private var persistenceConfigured = false

    fun initialize(context: Context) {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        if (!persistenceConfigured) {
            synchronized(this) {
                if (!persistenceConfigured) {
                    runCatching {
                        database.setPersistenceEnabled(true)
                    }
                    persistenceConfigured = true
                }
            }
        }
    }

    val app: FirebaseApp
        get() = FirebaseApp.getInstance()

    val auth: FirebaseAuth
        get() = FirebaseAuth.getInstance(app)

    val database: FirebaseDatabase
        get() {
            val url = app.options.databaseUrl?.takeIf { it.isNotBlank() } ?: EXPECTED_RTDB_URL
            return FirebaseDatabase.getInstance(app, url)
        }

    val storage: FirebaseStorage
        get() = FirebaseStorage.getInstance(app)

    val messaging: FirebaseMessaging
        get() = FirebaseMessaging.getInstance()

    val functions: FirebaseFunctions
        get() = FirebaseFunctions.getInstance(app, FUNCTIONS_REGION)

    fun ref(path: String): DatabaseReference = database.reference.child(path)

    fun observeConnection(): Flow<Boolean> = callbackFlow {
        val connRef = database.getReference(".info/connected")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(snapshot.getValue(Boolean::class.java) == true)
            }

            override fun onCancelled(error: DatabaseError) {
                trySend(false)
            }
        }
        connRef.addValueEventListener(listener)
        awaitClose { connRef.removeEventListener(listener) }
    }

    fun diagnostics(): FirebaseDiagnostics {
        val opts = app.options
        return FirebaseDiagnostics(
            initialized = true,
            projectId = opts.projectId.orEmpty(),
            databaseUrl = opts.databaseUrl?.takeIf { it.isNotBlank() } ?: EXPECTED_RTDB_URL,
            storageBucket = opts.storageBucket.orEmpty(),
            applicationId = opts.applicationId,
        )
    }
}
