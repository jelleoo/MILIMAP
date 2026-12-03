package com.example.milipercent.data.social

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object PhotoPreparation {
    /** Decoding and JPEG re-encoding deliberately does not copy EXIF/location/device metadata. */
    suspend fun prepare(context: Context, uris: List<Uri>): List<ByteArray> = withContext(Dispatchers.IO) {
        require(uris.size <= 3) { "사진은 최대 3장입니다." }
        uris.map { uri ->
            require(uri.scheme == "content") { "사진 선택기에서 이미지를 선택해 주세요." }
            val type = context.contentResolver.getType(uri)
            require(type in setOf("image/jpeg", "image/png", "image/webp")) { "JPG·PNG·WebP 사진만 첨부할 수 있습니다." }
            val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (true) {
                    val n = input.read(buffer)
                    if (n < 0) break
                    require(out.size() + n <= 25 * 1024 * 1024) { "원본 사진은 25MB 이하여야 합니다." }
                    out.write(buffer, 0, n)
                }
                out.toByteArray()
            } ?: error("사진을 읽을 수 없습니다.")
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
            require(bounds.outWidth in 1..30000 && bounds.outHeight in 1..30000) { "올바른 사진 파일이 아닙니다." }
            var sample = 1
            while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2
            val bitmap = BitmapFactory.decodeByteArray(raw, 0, raw.size, BitmapFactory.Options().apply { inSampleSize = sample }) ?: error("사진을 해석하지 못했습니다.")
            try {
                ByteArrayOutputStream().use { out ->
                    check(bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)) { "사진을 변환하지 못했습니다." }
                    require(out.size() <= 5 * 1024 * 1024) { "변환한 사진이 5MB를 초과합니다." }
                    out.toByteArray()
                }
            } finally { bitmap.recycle() }
        }
    }
}
