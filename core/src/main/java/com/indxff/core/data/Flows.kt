package com.indxff.core.data

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.Query
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/** Live snapshots of a Realtime Database location. A permission error just ends the flow (no crash). */
fun Query.snapshots(): Flow<DataSnapshot> = callbackFlow {
    val l = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) { trySend(snapshot) }
        override fun onCancelled(error: DatabaseError) { close() }
    }
    addValueEventListener(l)
    awaitClose { removeEventListener(l) }
}
