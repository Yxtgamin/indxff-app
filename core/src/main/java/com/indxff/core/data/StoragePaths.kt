package com.indxff.core.data

import com.google.firebase.storage.StorageReference

/**
 * Firebase Cloud Storage path conventions for bucket indxff.firebasestorage.app.
 * Storage uploads/downloads are used only when Cloud Storage is enabled in Firebase Console.
 */
object StoragePaths {
    fun profilePhoto(uid: String): StorageReference =
        FirebaseClient.storage.reference.child("profile_photos/$uid/avatar.jpg")

    fun matchProof(matchId: String, uid: String, fileName: String): StorageReference =
        FirebaseClient.storage.reference.child("match_proofs/$matchId/$uid/$fileName")

    fun offerProof(offerId: String, uid: String, fileName: String): StorageReference =
        FirebaseClient.storage.reference.child("offer_proofs/$offerId/$uid/$fileName")

    fun chatImage(chatId: String, messageId: String): StorageReference =
        FirebaseClient.storage.reference.child("chat_media/$chatId/$messageId.jpg")

    fun chatVoice(chatId: String, messageId: String): StorageReference =
        FirebaseClient.storage.reference.child("chat_voice/$chatId/$messageId.m4a")

    fun groupMedia(groupId: String, messageId: String, ext: String): StorageReference =
        FirebaseClient.storage.reference.child("group_media/$groupId/$messageId.$ext")

    fun bannerImage(bannerId: String): StorageReference =
        FirebaseClient.storage.reference.child("banners/$bannerId.jpg")

    fun introSlide(slideId: String): StorageReference =
        FirebaseClient.storage.reference.child("intro_images/$slideId.jpg")
}
