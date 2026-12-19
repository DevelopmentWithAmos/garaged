package com.example.features.vehicles

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.example.data.models.VehiclePhotoReference
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

object VehiclePhotoStorageHelper {
    const val MAX_UPLOAD_BYTES = 5L * 1024L * 1024L // 5 MB limit after compression
    private const val MAX_DIM_PX = 1280

    fun saveCompressedFromUri(
        context: Context,
        garageId: String,
        vehicleId: String,
        uri: Uri,
        category: String,
        caption: String,
        uploadedByName: String
    ): Result<VehiclePhotoReference> = runCatching {
        val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        } ?: error("Could not read selected image.")
        saveCompressedBitmap(context, garageId, vehicleId, rawBitmap, category, caption, uploadedByName)
    }

    fun saveCompressedBitmap(
        context: Context,
        garageId: String,
        vehicleId: String,
        source: Bitmap,
        category: String,
        caption: String,
        uploadedByName: String
    ): VehiclePhotoReference {
        val scaled = scaleDown(source, MAX_DIM_PX)
        val baos = ByteArrayOutputStream()
        var quality = 82
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        while (baos.size() > MAX_UPLOAD_BYTES && quality > 40) {
            baos.reset()
            quality -= 12
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        }
        val bytes = baos.toByteArray()
        require(bytes.size <= MAX_UPLOAD_BYTES) { "Image exceeds 5 MB limit even after compression." }

        val safeGarage = garageId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "default" }
        val safeVehicle = vehicleId.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "draft" }
        val dir = File(context.filesDir, "vehicle_photos/$safeGarage/$safeVehicle").apply { mkdirs() }
        val photoId = "ph_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val file = File(dir, "$photoId.jpg")
        FileOutputStream(file).use { it.write(bytes) }

        return VehiclePhotoReference(
            id = photoId,
            category = category,
            localPath = file.absolutePath,
            storageStatus = "LOCAL_ONLY", // Firebase Storage cloud upload requires manual console setup
            mimeType = "image/jpeg",
            sizeBytes = bytes.size.toLong(),
            caption = caption.trim().take(120),
            uploadedAtMs = System.currentTimeMillis(),
            uploadedByName = uploadedByName
        )
    }

    fun decodeBitmapFromUri(context: Context, uri: Uri): Bitmap? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        }
    }.getOrNull()

    fun loadLocalBitmap(localPath: String): Bitmap? = runCatching {
        if (localPath.isBlank()) return null
        val file = File(localPath)
        if (!file.exists()) return null
        BitmapFactory.decodeFile(file.absolutePath)
    }.getOrNull()

    private fun scaleDown(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = minOf(maxDim.toFloat() / w, maxDim.toFloat() / h)
        return Bitmap.createScaledBitmap(bitmap, (w * ratio).toInt().coerceAtLeast(1), (h * ratio).toInt().coerceAtLeast(1), true)
    }
}
