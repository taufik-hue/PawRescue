package com.pawrescue.app.utils

import android.content.Context
import android.graphics.*
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import com.pawrescue.app.R
import com.pawrescue.app.data.repository.InputProblem
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object Photos {
    suspend fun jpeg(context: Context, uri: Uri): ByteArray =
        withContext(Dispatchers.IO) {
            val raw =
                context.contentResolver.openInputStream(uri)?.use { input ->
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        if (out.size() + n > 16 * 1024 * 1024)
                            throw InputProblem(R.string.photo_limit)
                        out.write(buf, 0, n)
                    }
                    out.toByteArray()
                } ?: throw InputProblem(R.string.image_error)
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(raw, 0, raw.size, opts)
            if (opts.outWidth <= 0 || opts.outHeight <= 0) throw InputProblem(R.string.image_error)
            opts.inJustDecodeBounds = false
            opts.inSampleSize = 1
            while (maxOf(opts.outWidth, opts.outHeight) / opts.inSampleSize > 1600) opts
                .inSampleSize *= 2
            val bmp =
                BitmapFactory.decodeByteArray(raw, 0, raw.size, opts)
                    ?: throw InputProblem(R.string.image_error)
            val exif = runCatching { ExifInterface(raw.inputStream()) }.getOrNull()
            val matrix =
                Matrix().apply {
                    if (exif?.isFlipped == true) postScale(-1f, 1f)
                    postRotate((exif?.rotationDegrees ?: 0).toFloat())
                }
            val upright = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, matrix, true)
            if (upright !== bmp) bmp.recycle()
            var image = upright
            try {
                val out = ByteArrayOutputStream()
                while (true) {
                    out.reset()
                    if (!image.compress(Bitmap.CompressFormat.JPEG, 80, out))
                        throw InputProblem(R.string.image_error)
                    if (out.size() <= 200 * 1024) break
                    val smaller = Bitmap.createScaledBitmap(
                        image, (image.width / 2).coerceAtLeast(1),
                        (image.height / 2).coerceAtLeast(1), true
                    )
                    image.recycle()
                    image = smaller
                }
                out.toByteArray()
            } finally {
                image.recycle()
            }
        }
}
