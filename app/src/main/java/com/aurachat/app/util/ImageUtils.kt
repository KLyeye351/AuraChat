package com.aurachat.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.util.Base64
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

object ImageUtils {

    data class CameraCaptureTarget(
        val uri: Uri,
        val file: File
    )

    /**
     * 创建用于系统相机 TakePicture 的临时文件与 FileProvider Uri。
     */
    fun createCameraCaptureTarget(context: Context): CameraCaptureTarget {
        val cameraDir = File(context.cacheDir, "camera").apply { mkdirs() }
        val photoFile = File(cameraDir, "capture_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile
        )
        return CameraCaptureTarget(uri = uri, file = photoFile)
    }

    /**
     * 将相机拍摄的临时照片旋转校正、等比压缩并持久化保存到应用私有目录。
     */
    suspend fun persistCameraPhoto(
        context: Context,
        tempFile: File,
        maxDimension: Int = 1280
    ): String? = withContext(Dispatchers.IO) {
        if (!tempFile.exists() || tempFile.length() == 0L) return@withContext null
        try {
            val bitmap = decodeScaledBitmapFromFile(tempFile, maxDimension) ?: return@withContext null
            val rotated = applyExifRotationFromFile(bitmap, tempFile)
            val savedPath = saveBitmapToAppStorage(context, rotated)
            if (rotated !== bitmap) rotated.recycle()
            bitmap.recycle()
            savedPath
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    /**
     * 将从相册选择的 Uri 图片旋转校正、等比压缩并持久化保存到应用私有目录。
     */
    suspend fun persistImageFromUri(
        context: Context,
        uri: Uri,
        maxDimension: Int = 1280
    ): String? = withContext(Dispatchers.IO) {
        try {
            val bitmap = decodeScaledBitmapFromUri(context, uri, maxDimension) ?: return@withContext null
            val rotated = applyExifRotationFromUri(context, bitmap, uri)
            val savedPath = saveBitmapToAppStorage(context, rotated)
            if (rotated !== bitmap) rotated.recycle()
            bitmap.recycle()
            savedPath
        } catch (_: Exception) {
            null
        }
    }

    /**
     * 将本地图片编码为无换行 Base64 JPEG 字符串，用于多模态视觉 API 请求。
     */
    suspend fun encodeImageToBase64(
        filePath: String,
        maxDimension: Int = 1280,
        quality: Int = 82
    ): String? = withContext(Dispatchers.IO) {
        val file = File(filePath)
        if (!file.exists()) return@withContext null
        try {
            val bitmap = decodeScaledBitmapFromFile(file, maxDimension) ?: return@withContext null
            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            bitmap.recycle()
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    fun deleteImageFiles(paths: List<String>) {
        paths.forEach { path ->
            runCatching {
                val file = File(path)
                if (file.exists()) file.delete()
            }
        }
    }

    private fun saveBitmapToAppStorage(context: Context, bitmap: Bitmap): String {
        val imagesDir = File(context.filesDir, "chat_images").apply { mkdirs() }
        val targetFile = File(imagesDir, "img_${UUID.randomUUID()}.jpg")
        FileOutputStream(targetFile).use { fos ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 86, fos)
            fos.flush()
        }
        return targetFile.absolutePath
    }

    private fun decodeScaledBitmapFromFile(file: File, maxDimension: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)

        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, options) ?: return null
        return scaleDownIfNeeded(decoded, maxDimension)
    }

    private fun decodeScaledBitmapFromUri(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)

        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        } ?: return null
        return scaleDownIfNeeded(decoded, maxDimension)
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        if (width <= 0 || height <= 0) return 1
        var sample = 1
        val largest = max(width, height)
        while (largest / (sample * 2) >= maxDim) {
            sample *= 2
        }
        return sample
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val targetW = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        if (scaled !== bitmap) bitmap.recycle()
        return scaled
    }

    private fun applyExifRotationFromFile(bitmap: Bitmap, file: File): Bitmap {
        val orientation = runCatching {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        return rotateBitmapByExif(bitmap, orientation)
    }

    private fun applyExifRotationFromUri(context: Context, bitmap: Bitmap, uri: Uri): Bitmap {
        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        return rotateBitmapByExif(bitmap, orientation)
    }

    private fun rotateBitmapByExif(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}
