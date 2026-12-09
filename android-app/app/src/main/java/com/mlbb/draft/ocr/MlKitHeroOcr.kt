package com.mlbb.draft.ocr

import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class MlKitHeroOcr {
    private val recognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    suspend fun recognizeText(bitmap: Bitmap): String? = suspendCancellableCoroutine { cont ->
        val image = InputImage.fromBitmap(bitmap, 0)
        recognizer.process(image)
            .addOnSuccessListener { result ->
                if (cont.isActive) {
                    val cleaned = result.text.trim()
                    cont.resume(cleaned.ifEmpty { null })
                }
            }
            .addOnFailureListener {
                if (cont.isActive) {
                    cont.resume(null)
                }
            }
    }

    fun close() {
        runCatching { recognizer.close() }
    }
}
