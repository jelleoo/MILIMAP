package com.example.milipercent.ui.map

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.TextPaint
import android.text.TextUtils
import com.example.milipercent.R
import com.naver.maps.map.overlay.OverlayImage
import kotlin.math.ceil

/** Native map bitmap for Figma's text capsule; data is never baked into a static screenshot. */
internal fun createFigmaMarkerIcon(context: Context, item: BenefitMapItem, selected: Boolean): OverlayImage {
    val density = context.resources.displayMetrics.density
    fun dp(value: Float) = value * density
    val ink = Color.rgb(20, 23, 43)
    val mint = Color.rgb(12, 239, 211)
    val accent = categoryAccentColorInt(item.category)
    val title = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = dp(11f); typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        color = if (selected) Color.WHITE else Color.rgb(24, 26, 28)
    }
    val name = TextUtils.ellipsize(item.name, title, dp(if (selected) 133f else 112f), TextUtils.TruncateAt.END).toString()
    val badge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = dp(if (selected) 12f else 14f); typeface = Typeface.DEFAULT_BOLD
        color = if (selected) mint else accent
    }
    val label = item.benefitLabel
    val nameWidth = title.measureText(name)
    val labelWidth = badge.measureText(label)
    val bodyWidth = if (selected) dp(28f) + maxOf(nameWidth + dp(34f), labelWidth) + dp(12f)
        else dp(28f) + nameWidth + dp(8f) + labelWidth + dp(16f)
    val bodyHeight = dp(if (selected) 43f else 32f)
    val inset = dp(6f)
    val bitmap = Bitmap.createBitmap(ceil(bodyWidth + inset * 2).toInt(), ceil(bodyHeight + dp(if (selected) 25f else 22f)).toInt(), Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val left = inset; val top = dp(4f); val right = left + bodyWidth; val bottom = top + bodyHeight
    paint.color = if (selected) ink else Color.WHITE
    paint.setShadowLayer(dp(4f), 0f, dp(2f), Color.argb(55, 15, 61, 50))
    canvas.drawRoundRect(RectF(left, top, right, bottom), dp(12f), dp(12f), paint)
    paint.clearShadowLayer()
    val center = bitmap.width / 2f
    val pointer = Path().apply { moveTo(center - dp(5f), bottom - dp(1f)); lineTo(center, bottom + dp(5f)); lineTo(center + dp(5f), bottom - dp(1f)); close() }
    canvas.drawPath(pointer, paint)
    if (selected) {
        // Original Figma crown, unmodified and kept at its source aspect ratio.
        val crown = BitmapFactory.decodeResource(context.resources, R.drawable.map_figma_selected)
        canvas.drawBitmap(crown, null, RectF(left + dp(11f), top + dp(10f), left + dp(24.02f), top + dp(28.84f)), null)
        canvas.drawText(name, left + dp(31f), top + dp(17f), title)
        canvas.drawText(label, left + dp(31f), top + dp(33f), badge)
        paint.color = Color.rgb(255, 64, 62)
        canvas.drawRoundRect(RectF(right - dp(31f), top + dp(7f), right - dp(5f), top + dp(22f)), dp(8f), dp(8f), paint)
        val selectedText = Paint(title).apply { color = Color.WHITE; textSize = dp(9f); typeface = Typeface.DEFAULT_BOLD }
        canvas.drawText("선택", right - dp(27f), top + dp(18f), selectedText)
        paint.color = Color.argb(75, 12, 239, 211); canvas.drawCircle(center, bottom + dp(11f), dp(9f), paint)
        paint.color = Color.rgb(0, 107, 93); canvas.drawCircle(center, bottom + dp(11f), dp(5f), paint)
    } else {
        paint.color = accent; canvas.drawCircle(left + dp(12f), top + dp(16f), dp(3.5f), paint)
        canvas.drawText(name, left + dp(21f), top + dp(20f), title)
        val badgeLeft = left + dp(28f) + nameWidth
        paint.color = (accent and 0x00FFFFFF) or (0x12 shl 24)
        canvas.drawRoundRect(RectF(badgeLeft, top + dp(5f), right - dp(6f), bottom - dp(5f)), dp(5f), dp(5f), paint)
        canvas.drawText(label, badgeLeft + dp(5f), top + dp(21f), badge)
    }
    return OverlayImage.fromBitmap(bitmap)
}
