package com.example.domain.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.ExifInterface
import android.util.TypedValue
import androidx.annotation.DrawableRes
import androidx.core.graphics.scale
import androidx.core.net.toUri
import com.example.R
import com.example.data.model.VerificationRecord
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.MessageDigest

data class ImageContentAnalysis(
    val dHash: Long,
    val sha256Hex: String,
    val exifTimestamp: String?,
    val hasGpsMetadata: Boolean,
    val gpsLat: Double?,
    val gpsLng: Double?
)

object EvidenceAnalyzer {

    private const val DHASH_DUPLICATE_HAMMING_THRESHOLD = 4

    fun analyzeEvidence(
        issueId: String,
        beforeUri: String,
        workUri: String?,
        afterUri: String,
        officialApproved: Boolean = false,
        context: Context? = null
    ): VerificationRecord {
        val beforeBytes = context?.let { loadBytesForEvidence(it, beforeUri) }
        val afterBytes = context?.let { loadBytesForEvidence(it, afterUri) }
        val workBytes = if (context != null && !workUri.isNullOrBlank()) {
            loadBytesForEvidence(context, workUri)
        } else null

        val beforeAnalysis = beforeBytes?.let { inspectImageBytes(it) }
        val afterAnalysis = afterBytes?.let { inspectImageBytes(it) }

        val exactByteDuplicate = beforeBytes != null && afterBytes != null &&
            beforeAnalysis?.sha256Hex == afterAnalysis?.sha256Hex
        val exactUriDuplicate = beforeUri.isNotBlank() && beforeUri == afterUri

        val hammingDistance: Int? = if (beforeAnalysis != null && afterAnalysis != null) {
            hammingDistance(beforeAnalysis.dHash, afterAnalysis.dHash)
        } else null

        val perceptualDuplicate = hammingDistance != null && hammingDistance <= DHASH_DUPLICATE_HAMMING_THRESHOLD
        val duplicateDetected = exactByteDuplicate || perceptualDuplicate || exactUriDuplicate

        val similarityPercent = when {
            exactByteDuplicate || exactUriDuplicate -> 100
            hammingDistance != null -> ((64 - hammingDistance) * 100) / 64
            else -> 0
        }

        val hasDistinctStages = beforeUri.isNotBlank() && afterUri.isNotBlank() && !duplicateDetected
        val hasMidWorkStage = !workUri.isNullOrBlank() && (workBytes == null || workBytes.isNotEmpty())
        val hasAnyExifTimestamp = !beforeAnalysis?.exifTimestamp.isNullOrBlank() || !afterAnalysis?.exifTimestamp.isNullOrBlank()
        val hasAnyGps = (beforeAnalysis?.hasGpsMetadata == true) || (afterAnalysis?.hasGpsMetadata == true)

        val timestampConsistent = when {
            beforeAnalysis?.exifTimestamp != null && afterAnalysis?.exifTimestamp != null ->
                beforeAnalysis.exifTimestamp <= afterAnalysis.exifTimestamp
            else -> true // No conflicting EXIF timestamps found
        }

        val metadataConsistent = !duplicateDetected && timestampConsistent

        val baseConfidence = when {
            duplicateDetected -> 14
            hasDistinctStages && beforeAnalysis != null && afterAnalysis != null -> {
                var score = 74
                if (hasMidWorkStage) score += 8
                if (hasAnyExifTimestamp && timestampConsistent) score += 6
                if (hasAnyGps) score += 5
                if (similarityPercent in 25..78) score += 4 // Expect structural scene continuity yet distinct work change
                score.coerceIn(55, 93)
            }
            hasDistinctStages -> if (hasMidWorkStage) 78 else 72
            else -> 30
        }

        val metadataSummary = buildString {
            append("dHash similarity: $similarityPercent%")
            if (hammingDistance != null) append(" (Hamming $hammingDistance/64)")
            append(" • EXIF timestamp: ${if (hasAnyExifTimestamp) "present" else "unavailable"}")
            append(" • GPS metadata: ${if (hasAnyGps) "present" else "unavailable"}")
        }

        val notes = if (duplicateDetected) {
            "Potential duplicate or near-identical image content detected ($metadataSummary). AI cannot prove authenticity; official field verification is required."
        } else {
            "AI-assisted evidence confidence: $baseConfidence% ($metadataSummary). This automated content/metadata check assists review and NEVER proves an image is genuine—final verification remains with authorised Panchayat officials."
        }

        return VerificationRecord(
            id = "ver_${issueId}_${System.currentTimeMillis()}",
            issueId = issueId,
            beforeUri = beforeUri,
            workUri = workUri,
            afterUri = afterUri,
            similarityPercent = similarityPercent,
            duplicateDetected = duplicateDetected,
            metadataConsistent = metadataConsistent,
            aiAssistedConfidencePercent = baseConfidence,
            officialApproved = officialApproved && !duplicateDetected,
            verifiedByRole = if (officialApproved && !duplicateDetected) "Authorised Panchayat Official" else "Pending Official Verification",
            notes = notes,
            verifiedAtMillis = System.currentTimeMillis()
        )
    }

    /**
     * Pure-Kotlin perceptual difference hash (dHash) over a 9x8 grayscale luminance matrix.
     * Callable directly in JVM unit tests without requiring Android framework Bitmap decoding.
     */
    fun computeDHashFromLuminanceGrid(grid9x8: IntArray): Long {
        require(grid9x8.size == 9 * 8) { "Expected 9x8 luminance grid (72 pixels)" }
        var hash = 0L
        var bit = 0
        for (row in 0 until 8) {
            for (col in 0 until 8) {
                val left = grid9x8[row * 9 + col]
                val right = grid9x8[row * 9 + (col + 1)]
                if (left > right) {
                    hash = hash or (1L shl bit)
                }
                bit++
            }
        }
        return hash
    }

    fun hammingDistance(hashA: Long, hashB: Long): Int {
        return java.lang.Long.bitCount(hashA xor hashB)
    }

    fun analyzeRawBytes(bytes: ByteArray): ImageContentAnalysis {
        return inspectImageBytes(bytes)
    }

    private fun inspectImageBytes(bytes: ByteArray): ImageContentAnalysis {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val sha256Hex = digest.joinToString("") { "%02x".format(it) }

        val dHash = computeBitmapDHash(bytes) ?: computeByteHistogramDHash(bytes)

        var exifTimestamp: String? = null
        var gpsLat: Double? = null
        var gpsLng: Double? = null
        runCatching {
            val exif = ExifInterface(ByteArrayInputStream(bytes))
            exifTimestamp = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL)
                ?: exif.getAttribute(ExifInterface.TAG_DATETIME)
            val latLong = FloatArray(2)
            if (exif.getLatLong(latLong)) {
                gpsLat = latLong[0].toDouble()
                gpsLng = latLong[1].toDouble()
            }
        }

        return ImageContentAnalysis(
            dHash = dHash,
            sha256Hex = sha256Hex,
            exifTimestamp = exifTimestamp,
            hasGpsMetadata = gpsLat != null && gpsLng != null,
            gpsLat = gpsLat,
            gpsLng = gpsLng
        )
    }

    private fun computeBitmapDHash(bytes: ByteArray): Long? {
        return runCatching {
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            val scaled = decoded.scale(9, 8)
            val pixels = IntArray(9 * 8)
            scaled.getPixels(pixels, 0, 9, 0, 0, 9, 8)
            val luma = IntArray(9 * 8) { i ->
                val c = pixels[i]
                val r = (c shr 16) and 0xFF
                val g = (c shr 8) and 0xFF
                val b = c and 0xFF
                (299 * r + 587 * g + 114 * b) / 1000
            }
            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()
            computeDHashFromLuminanceGrid(luma)
        }.getOrNull()
    }

    private fun computeByteHistogramDHash(bytes: ByteArray): Long {
        if (bytes.isEmpty()) return 0L
        val grid = IntArray(9 * 8)
        val step = maxOf(1, bytes.size / 72)
        for (i in 0 until 72) {
            val idx = (i * step).coerceAtMost(bytes.lastIndex)
            grid[i] = bytes[idx].toInt() and 0xFF
        }
        return computeDHashFromLuminanceGrid(grid)
    }

    private fun loadBytesForEvidence(context: Context, uriString: String): ByteArray? {
        return runCatching {
            when {
                uriString == "drawable://img_evidence_before" ->
                    loadDrawableBytes(context, R.drawable.img_evidence_before)
                uriString == "drawable://img_evidence_after" ->
                    loadDrawableBytes(context, R.drawable.img_evidence_after)
                uriString.startsWith("content://") || uriString.startsWith("file://") ->
                    context.contentResolver.openInputStream(uriString.toUri())?.use { it.readBytes() }
                else -> null
            }
        }.getOrNull()
    }

    private fun loadDrawableBytes(context: Context, @DrawableRes resId: Int): ByteArray? {
        val assetBytes = runCatching {
            val tv = TypedValue()
            context.resources.getValue(resId, tv, true)
            val assetPath = tv.string?.toString()
            if (!assetPath.isNullOrBlank() && tv.assetCookie != 0) {
                context.assets.openNonAssetFd(tv.assetCookie, assetPath).createInputStream().use {
                    it.readBytes()
                }
            } else null
        }.getOrNull()
        if (assetBytes != null && assetBytes.isNotEmpty()) return assetBytes

        return runCatching {
            val bitmap = BitmapFactory.decodeResource(context.resources, resId) ?: return null
            ByteArrayOutputStream().use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.toByteArray()
            }
        }.getOrNull()
    }
}
