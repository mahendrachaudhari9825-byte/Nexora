package com.example.core

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

private const val TAG = "NexoraUtils"

/**
 * Copies a picked Photo Picker image into app-private storage so URIs remain valid
 * after process death or device reboot without broad storage permissions.
 */
fun persistPickedImage(context: Context, sourceUri: Uri): String? {
    return try {
        val dir = File(context.filesDir, "nexora_assets").apply { mkdirs() }
        val target = File(dir, "img_${UUID.randomUUID()}.jpg")
        val bitmap = decodeScaledBitmap(context.contentResolver, sourceUri, maxDimension = 1280)
            ?: return null
        FileOutputStream(target).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
        }
        Uri.fromFile(target).toString()
    } catch (e: Exception) {
        Log.e(TAG, "Failed to persist picked image", e)
        null
    }
}

fun decodeScaledBitmap(
    resolver: android.content.ContentResolver,
    uri: Uri,
    maxDimension: Int = 1280
): Bitmap? {
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (bounds.outWidth / sample > maxDimension || bounds.outHeight / sample > maxDimension) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    } catch (e: Exception) {
        Log.w(TAG, "Could not decode bitmap: ${e.message}")
        null
    }
}

fun shareTextContent(context: Context, subject: String, body: String): Boolean {
    return try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        context.startActivity(Intent.createChooser(intent, "Share via"))
        true
    } catch (e: Exception) {
        Log.e(TAG, "Failed to open share sheet", e)
        false
    }
}

private const val MAX_INLINE_BYTES = 12 * 1024 * 1024 // 12 MB safe under Gemini 20MB inline cap

fun readStudioAttachment(
    context: Context,
    uri: Uri
): Result<com.example.domain.model.StudioAttachment> {
    return try {
        val resolver = context.contentResolver
        val rawMime = resolver.getType(uri)?.lowercase().orEmpty()
        var displayName = "attachment"
        var declaredSize = 0L

        resolver.query(uri, arrayOf(
            android.provider.OpenableColumns.DISPLAY_NAME,
            android.provider.OpenableColumns.SIZE
        ), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(android.provider.OpenableColumns.SIZE)
                if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                    displayName = cursor.getString(nameIdx).orEmpty().ifBlank { "attachment" }
                }
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                    declaredSize = cursor.getLong(sizeIdx)
                }
            }
        }

        val mime = when {
            rawMime.isNotBlank() -> rawMime
            displayName.endsWith(".pdf", true) -> "application/pdf"
            displayName.endsWith(".md", true) -> "text/markdown"
            displayName.endsWith(".json", true) -> "application/json"
            displayName.endsWith(".csv", true) -> "text/csv"
            displayName.endsWith(".kt", true) ||
                displayName.endsWith(".java", true) ||
                displayName.endsWith(".py", true) ||
                displayName.endsWith(".js", true) ||
                displayName.endsWith(".ts", true) ||
                displayName.endsWith(".xml", true) ||
                displayName.endsWith(".html", true) ||
                displayName.endsWith(".css", true) ||
                displayName.endsWith(".txt", true) -> "text/plain"
            displayName.endsWith(".mp3", true) -> "audio/mpeg"
            displayName.endsWith(".wav", true) -> "audio/wav"
            displayName.endsWith(".m4a", true) -> "audio/mp4"
            displayName.endsWith(".png", true) -> "image/png"
            displayName.endsWith(".webp", true) -> "image/webp"
            else -> "application/octet-stream"
        }

        if (declaredSize > MAX_INLINE_BYTES) {
            return Result.failure(IllegalArgumentException("$displayName is over 12 MB. Pick a smaller file."))
        }

        if (mime.startsWith("image/")) {
            val bitmap = decodeScaledBitmap(resolver, uri, maxDimension = 1280)
                ?: return Result.failure(IllegalStateException("Could not decode image $displayName."))
            val baos = java.io.ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, baos)
            val bytes = baos.toByteArray()
            val dir = File(context.filesDir, "nexora_assets").apply { mkdirs() }
            val previewFile = File(dir, "studio_${UUID.randomUUID()}.jpg")
            FileOutputStream(previewFile).use { it.write(bytes) }
            return Result.success(
                com.example.domain.model.StudioAttachment(
                    id = UUID.randomUUID().toString(),
                    displayName = displayName,
                    mimeType = "image/jpeg",
                    sizeBytes = bytes.size.toLong(),
                    kind = com.example.domain.model.AttachmentKind.IMAGE,
                    previewUri = Uri.fromFile(previewFile).toString(),
                    inlineBytes = bytes
                )
            )
        }

        val bytes = resolver.openInputStream(uri)?.use { stream ->
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(16 * 1024)
            var total = 0
            while (true) {
                val read = stream.read(buf)
                if (read <= 0) break
                total += read
                if (total > MAX_INLINE_BYTES) {
                    return Result.failure(IllegalArgumentException("$displayName exceeds 12 MB inline limit."))
                }
                out.write(buf, 0, read)
            }
            out.toByteArray()
        } ?: return Result.failure(IllegalStateException("Unable to read $displayName."))

        val kind = when {
            mime == "application/pdf" -> com.example.domain.model.AttachmentKind.PDF
            mime.startsWith("audio/") -> com.example.domain.model.AttachmentKind.AUDIO
            else -> com.example.domain.model.AttachmentKind.DOCUMENT
        }

        val textSnippet = if (mime.startsWith("text/") || mime == "application/json") {
            bytes.toString(Charsets.UTF_8).take(12_000)
        } else null

        Result.success(
            com.example.domain.model.StudioAttachment(
                id = UUID.randomUUID().toString(),
                displayName = displayName,
                mimeType = if (kind == com.example.domain.model.AttachmentKind.DOCUMENT && textSnippet != null) "text/plain" else mime,
                sizeBytes = bytes.size.toLong(),
                kind = kind,
                inlineBytes = bytes,
                textSnippet = textSnippet
            )
        )
    } catch (e: Exception) {
        Log.e(TAG, "Failed to read studio attachment", e)
        Result.failure(e)
    }
}

