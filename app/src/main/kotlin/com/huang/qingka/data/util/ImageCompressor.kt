package com.huang.qingka.data.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class PreparedMealImage(
  val jpegBytes: ByteArray,
  val savedFilePath: String,
)

@Singleton
class ImageCompressor @Inject constructor(
  @param:ApplicationContext private val context: Context,
) {

  fun createTempCameraUri(): Uri {
    val dir = File(context.cacheDir, "camera").apply { mkdirs() }
    val cutoff = System.currentTimeMillis() - 60 * 60 * 1000L
    dir.listFiles()?.forEach { old ->
      if (old.isFile && old.lastModified() < cutoff) {
        runCatching { old.delete() }
      }
    }
    val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
  }

  fun deletePhotoIfOwned(path: String?) {
    if (path.isNullOrBlank()) return
    runCatching {
      val photosDir = File(context.filesDir, "photos").canonicalFile
      val target = File(path).canonicalFile
      if (target.parentFile == photosDir && target.exists()) {
        target.delete()
      }
    }
  }

  suspend fun compressAndSave(uri: Uri, maxSidePx: Int = 1024, quality: Int = 80): PreparedMealImage =
    withContext(Dispatchers.IO) {
      val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        ?: throw IllegalStateException("无法读取所选图片")

      val rotationDegrees = readExifRotation(rawBytes)

      val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
      BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
      val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxSidePx)

      val decoded = BitmapFactory.decodeByteArray(
        rawBytes,
        0,
        rawBytes.size,
        BitmapFactory.Options().apply { inSampleSize = sampleSize },
      ) ?: throw IllegalStateException("图片解码失败")

      val oriented = if (rotationDegrees != 0) {
        val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
        Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
          if (it !== decoded) decoded.recycle()
        }
      } else {
        decoded
      }

      val maxSide = max(oriented.width, oriented.height)
      val finalBitmap = if (maxSide > maxSidePx) {
        val ratio = maxSidePx.toFloat() / maxSide.toFloat()
        val w = (oriented.width * ratio).roundToInt().coerceAtLeast(1)
        val h = (oriented.height * ratio).roundToInt().coerceAtLeast(1)
        Bitmap.createScaledBitmap(oriented, w, h, true).also {
          if (it !== oriented) oriented.recycle()
        }
      } else {
        oriented
      }

      val baos = ByteArrayOutputStream()
      finalBitmap.compress(Bitmap.CompressFormat.JPEG, quality, baos)
      finalBitmap.recycle()
      val jpegBytes = baos.toByteArray()

      val photoDir = File(context.filesDir, "photos").apply { mkdirs() }
      val savedFile = File(photoDir, "meal_${System.currentTimeMillis()}.jpg")
      FileOutputStream(savedFile).use { it.write(jpegBytes) }

      PreparedMealImage(jpegBytes = jpegBytes, savedFilePath = savedFile.absolutePath)
    }

  /**
   * Generates a lightweight, recognizable sample food image (bowl of rice + fried egg)
   * for testing vision model connectivity in AI Settings.
   */
  fun createSampleTestMealJpeg(): ByteArray {
    val size = 384
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    // Warm tabletop
    canvas.drawColor(Color.parseColor("#F5EFE6"))

    // Ceramic bowl shadow + rim
    paint.color = Color.parseColor("#DDD5C8")
    canvas.drawCircle(size / 2f, size / 2f + 10f, 138f, paint)
    paint.color = Color.WHITE
    canvas.drawCircle(size / 2f, size / 2f, 136f, paint)

    // Steamed white rice mound
    paint.color = Color.parseColor("#FBFBF7")
    canvas.drawCircle(size / 2f, size / 2f, 114f, paint)
    paint.color = Color.parseColor("#ECEAE2")
    for (i in 0..45) {
      val angle = i * 0.72
      val r = 18f + (i % 5) * 19f
      val gx = size / 2f + (kotlin.math.cos(angle) * r).toFloat()
      val gy = size / 2f + (kotlin.math.sin(angle) * r).toFloat()
      canvas.drawOval(RectF(gx - 6f, gy - 3f, gx + 6f, gy + 3f), paint)
    }

    // Sunny-side-up fried egg on top
    paint.color = Color.parseColor("#FFFDF5")
    canvas.drawOval(RectF(126f, 118f, 258f, 232f), paint)
    paint.color = Color.parseColor("#FFB703")
    canvas.drawCircle(196f, 174f, 32f, paint)
    paint.color = Color.parseColor("#FFD166")
    canvas.drawCircle(186f, 164f, 10f, paint)

    // Broccoli florets beside the egg
    paint.color = Color.parseColor("#2D9A54")
    canvas.drawCircle(128f, 224f, 22f, paint)
    canvas.drawCircle(146f, 238f, 18f, paint)
    paint.color = Color.parseColor("#3BB268")
    canvas.drawCircle(132f, 218f, 14f, paint)

    val out = ByteArrayOutputStream()
    bmp.compress(Bitmap.CompressFormat.JPEG, 82, out)
    bmp.recycle()
    return out.toByteArray()
  }

  private fun readExifRotation(bytes: ByteArray): Int =
    runCatching {
      val exif = ExifInterface(bytes.inputStream())
      when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90
        ExifInterface.ORIENTATION_ROTATE_180 -> 180
        ExifInterface.ORIENTATION_ROTATE_270 -> 270
        else -> 0
      }
    }.getOrDefault(0)

  private fun computeInSampleSize(width: Int, height: Int, maxSide: Int): Int {
    var sample = 1
    var w = width
    var h = height
    while (max(w, h) / 2 >= maxSide) {
      w /= 2
      h /= 2
      sample *= 2
    }
    return sample
  }
}
