package com.indxff.core.data

import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.MutableData
import com.google.firebase.database.Transaction
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Runs a Realtime Database transaction. Returns the new snapshot, or null if the handler aborted. */
internal suspend fun DatabaseReference.txnAwait(handler: (MutableData) -> Transaction.Result): DataSnapshot? =
    suspendCancellableCoroutine { cont ->
        runTransaction(object : Transaction.Handler {
            override fun doTransaction(currentData: MutableData): Transaction.Result = handler(currentData)
            override fun onComplete(error: DatabaseError?, committed: Boolean, currentData: DataSnapshot?) {
                if (error != null) cont.resumeWithException(error.toException())
                else cont.resume(if (committed) currentData else null)
            }
        })
    }
