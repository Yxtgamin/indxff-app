package com.indxff.user

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.indxff.core.data.Repos
import com.indxff.core.data.WalletResult
import com.indxff.core.model.Offer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/** Offer screenshot check: on-device text recognition (replaces the OCR of the web app), then claim the reward. */
object OfferSubmit {
    private val STATUS_WORDS = setOf("subscribed", "following", "followed", "joined", "liked")

    private fun norm(s: String) = s.lowercase().filter { it.isLetterOrDigit() }

    private fun lev(a: String, b: String): Int {
        var prev = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            val cur = IntArray(b.length + 1)
            cur[0] = i
            for (j in 1..b.length) {
                cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
            }
            prev = cur
        }
        return prev[b.length]
    }

    private fun fuzzyHas(hay: String, needle: String): Boolean {
        if (hay.contains(needle)) return true
        if (needle.length <= 4) return false
        val k = needle.length / 5
        for (len in (needle.length - k)..(needle.length + k)) {
            if (len <= 0 || len > hay.length) continue
            var i = 0
            while (i + len <= hay.length) {
                if (lev(hay.substring(i, i + len), needle) <= k) return true
                i++
            }
        }
        return false
    }

    private fun missingWords(text: String, words: List<String>): List<String> {
        val hay = norm(text)
        return words.filter { w ->
            val n = norm(w)
            n.isNotEmpty() && (if (n in STATUS_WORDS) !hay.contains(n) else !fuzzyHas(hay, n))
        }
    }

    /** Returns Result.success(reward) or a failure with a message for the player. */
    suspend fun submit(ctx: Context, o: Offer, uri: Uri, email: String, status: (String) -> Unit): Result<Double> =
        withContext(Dispatchers.Default) {
            try {
                val big = ImageUtils.load(ctx, uri, 1400) ?: return@withContext Result.failure(Exception("Could not read that image."))
                if (o.verify) {
                    if (o.words.isEmpty()) return@withContext Result.failure(Exception("This offer is not set up correctly. Please tell the admin."))
                    status("Checking screenshot...")
                    val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                    val text = recognizer.process(InputImage.fromBitmap(big, 0)).await().text
                    val missing = missingWords(text, o.words)
                    if (missing.isNotEmpty()) {
                        return@withContext Result.failure(Exception("Screenshot not accepted. It must clearly show: ${missing.joinToString(", ")}. Complete the task, then upload the correct screenshot."))
                    }
                }
                status("Adding reward...")
                val small = ImageUtils.load(ctx, uri, 640) ?: big
                val proof = ImageUtils.toDataUrl(small, 55)
                when (val r = Repos.rewards.claimOffer(o.claimKey, o.reward, o.title, o.platform, email, proof)) {
                    is WalletResult.Ok -> Result.success(o.reward)
                    is WalletResult.Error -> Result.failure(Exception(r.message))
                }
            } catch (e: Exception) {
                Result.failure(Exception(e.message ?: "Could not submit. Please try again."))
            }
        }
}
