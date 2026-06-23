package com.edgeai.cheatingdetection

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ImageSaver(private val context: Context) {

    fun saveCheatingImageWithOverlay(
        originalBitmap: Bitmap,
        trackedBoxes: List<TrackedDetection>,
        targetTrackId: Int,
        onSaved: (uri: Uri?) -> Unit
    ) {
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val markedBitmap = drawDetectionsOnBitmap(
                    originalBitmap = originalBitmap,
                    trackedBoxes = trackedBoxes,
                    targetTrackId = targetTrackId
                )

                val savedUri = saveToGallery(
                    bitmap = markedBitmap,
                    trackId = targetTrackId
                )

                withContext(Dispatchers.Main) {
                    onSaved(savedUri)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error saving cheating image", e)

                withContext(Dispatchers.Main) {
                    onSaved(null)
                }
            }
        }
    }

    private fun drawDetectionsOnBitmap(
        originalBitmap: Bitmap,
        trackedBoxes: List<TrackedDetection>,
        targetTrackId: Int
    ): Bitmap {
        val mutableBitmap = originalBitmap.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(mutableBitmap)

        val scaleX = mutableBitmap.width.toFloat() / 640f
        val scaleY = mutableBitmap.height.toFloat() / 640f

        val boxPaint = Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = mutableBitmap.width * 0.008f
            isAntiAlias = true
        }

        val textBgPaint = Paint().apply {
            color = Color.parseColor("#CC000000")
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        val textPaint = Paint().apply {
            color = Color.WHITE
            style = Paint.Style.FILL
            textSize = mutableBitmap.width * 0.035f
            isAntiAlias = true
        }

        val bounds = Rect()

        for (tracked in trackedBoxes) {
            val box = tracked.box

            val isTarget = tracked.trackId == targetTrackId
            val isHighCheating = box.className.equals("cheating", ignoreCase = true) && box.cnf >= 0.60f

            if (!isTarget && !isHighCheating) {
                continue
            }

            val left = box.x1 * scaleX
            val top = box.y1 * scaleY
            val right = box.x2 * scaleX
            val bottom = box.y2 * scaleY

            boxPaint.strokeWidth = if (tracked.trackId == targetTrackId) {
                mutableBitmap.width * 0.012f
            } else {
                mutableBitmap.width * 0.006f
            }

            boxPaint.color = when {
                tracked.trackId == targetTrackId -> Color.YELLOW
                box.className.equals("cheating", ignoreCase = true) -> Color.RED
                else -> Color.GREEN
            }

            canvas.drawRect(left, top, right, bottom, boxPaint)

            val prefix = if (tracked.trackId == targetTrackId) {
                "SAVED"
            } else {
                "ID ${tracked.trackId}"
            }

            val text = "$prefix - ${box.className.uppercase()} ${(box.cnf * 100).toInt()}%"
            textPaint.getTextBounds(text, 0, text.length, bounds)

            val textWidth = bounds.width()
            val textHeight = bounds.height()

            var textTopY = top

            if (textTopY < textHeight + 20f) {
                textTopY = textHeight + 20f
            }

            val bgRect = RectF(
                left,
                textTopY - textHeight - 20f,
                left + textWidth + 30f,
                textTopY
            )

            canvas.drawRect(bgRect, textBgPaint)
            canvas.drawText(text, left + 15f, textTopY - 10f, textPaint)
        }

        val timeStampPaint = Paint().apply {
            color = Color.YELLOW
            textSize = mutableBitmap.width * 0.03f
            style = Paint.Style.FILL
            isAntiAlias = true
        }

        val sdf = SimpleDateFormat("dd MMM yyyy, HH:mm:ss", Locale.getDefault())
        val timestampText = "Bukti deteksi cheating - ID $targetTrackId: ${sdf.format(Date())}"

        canvas.drawText(
            timestampText,
            25f,
            mutableBitmap.height - 35f,
            timeStampPaint
        )

        return mutableBitmap
    }

    private suspend fun saveToGallery(
        bitmap: Bitmap,
        trackId: Int
    ): Uri? = withContext(Dispatchers.IO) {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.getDefault()).format(Date())
        val fileName = "CHEATING_ID_${trackId}_$timeStamp.jpg"

        var outputStream: OutputStream? = null
        var imageUri: Uri? = null

        val resolver = context.contentResolver

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/CheatingDetections"
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }

            val imageCollection =
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)

            imageUri = resolver.insert(imageCollection, contentValues)

            if (imageUri != null) {
                try {
                    outputStream = resolver.openOutputStream(imageUri)

                    if (outputStream != null) {
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 92, outputStream)
                    }

                    contentValues.clear()
                    contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)

                    resolver.update(imageUri, contentValues, null, null)
                } catch (e: Exception) {
                    resolver.delete(imageUri, null, null)
                    imageUri = null
                    Log.e(TAG, "Failed writing image output stream", e)
                }
            }
        } else {
            val imagesDir =
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                    .toString() + "/CheatingDetections"

            val fileDir = File(imagesDir)

            if (!fileDir.exists()) {
                fileDir.mkdirs()
            }

            val imageFile = File(fileDir, fileName)
            imageUri = Uri.fromFile(imageFile)

            try {
                outputStream = FileOutputStream(imageFile)
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, outputStream)

                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DATA, imageFile.absolutePath)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                }

                resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            } catch (e: Exception) {
                Log.e(TAG, "Failed writing image file", e)
                imageUri = null
            }
        }

        try {
            outputStream?.flush()
            outputStream?.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error closing file stream", e)
        }

        return@withContext imageUri
    }

    companion object {
        private const val TAG = "ImageSaver"
    }
}