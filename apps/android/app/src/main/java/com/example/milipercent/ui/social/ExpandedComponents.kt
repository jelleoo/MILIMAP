package com.example.milipercent.ui.social

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.milipercent.R
import com.example.milipercent.model.Benefit
import com.example.milipercent.ui.Canvas
import com.example.milipercent.ui.Muted
import com.example.milipercent.ui.Navy
import com.example.milipercent.ui.PrimaryBlue
import com.example.milipercent.ui.PrimaryDark
import com.example.milipercent.ui.PrimarySoft
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun DesignIcon(@DrawableRes resource: Int, label: String?, modifier: Modifier = Modifier, color: Color = PrimaryDark) {
    Icon(painterResource(resource), label, modifier.size(20.dp), tint = color)
}

@Composable
internal fun MintButton(label: String, enabled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier.fillMaxWidth().padding(bottom = 4.dp).background(Navy, RoundedCornerShape(9.dp)).padding(bottom = 3.dp)) {
        Button(onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().height(48.dp), shape = RoundedCornerShape(9.dp), colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue, contentColor = PrimaryDark)) {
            Text(label, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
internal fun Pill(label: String, selected: Boolean = false, onClick: (() -> Unit)? = null) {
    Text(label, fontSize = 11.sp, fontWeight = FontWeight.Medium, color = if (selected) Color.White else PrimaryDark,
        modifier = Modifier.clip(RoundedCornerShape(40.dp)).background(if (selected) PrimaryDark else PrimarySoft)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 12.dp, vertical = 7.dp))
}

@Composable
internal fun SectionCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Card(modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
    }
}

internal fun categoryEmoji(category: String): String = when (category) {
    "음식" -> "🍔"; "카페" -> "☕"; "미용·뷰티" -> "💈"; "병원" -> "🏥"
    "문화·여가", "문화·영화" -> "🎬"; "숙박" -> "🛏️"; "놀이공원" -> "🎢"; "교통·복지" -> "🏛️"; else -> "📍"
}

@Composable
internal fun StoreImage(category: String, imageUrl: String?, modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(10.dp)) {
    val bitmap by produceState<Bitmap?>(null, imageUrl) {
        value = null
        if (imageUrl != null) value = withContext(Dispatchers.IO) { runCatching { loadTrustedBitmap(imageUrl) }.getOrNull() }
    }
    Box(modifier.clip(shape).background(PrimarySoft), contentAlignment = Alignment.Center) {
        if (bitmap != null) Image(bitmap!!.asImageBitmap(), "업소에서 제공한 사진", Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        else Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(categoryEmoji(category), fontSize = 30.sp)
            Text("사진 준비 중", fontSize = 9.sp, color = Muted)
        }
    }
}

private fun loadTrustedBitmap(value: String): Bitmap? {
    val uri = URI(value)
    require(uri.scheme == "https" && uri.host?.endsWith(".supabase.co") == true && uri.rawUserInfo == null)
    val c = URL(value).openConnection() as HttpURLConnection
    try {
        c.instanceFollowRedirects = false; c.connectTimeout = 10_000; c.readTimeout = 15_000
        require(c.responseCode == 200)
        val bytes = c.inputStream.use { input ->
            val out = ByteArrayOutputStream(); val buffer = ByteArray(8192)
            while (true) { val n = input.read(buffer); if (n < 0) break; require(out.size() + n <= 5 * 1024 * 1024); out.write(buffer, 0, n) }
            out.toByteArray()
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        require(bounds.outWidth in 1..30_000 && bounds.outHeight in 1..30_000)
        val options = BitmapFactory.Options()
        while (bounds.outWidth / options.inSampleSize > 1200 || bounds.outHeight / options.inSampleSize > 1200) options.inSampleSize *= 2
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    } finally { c.disconnect() }
}

internal fun verifiedDiscount(text: String): Int? {
    val matches = Regex("(?<![0-9.])([0-9]{1,2}|100)\\s*%").findAll(text).mapNotNull { it.groupValues[1].toIntOrNull() }.toList()
    return matches.singleOrNull()?.takeIf { it in 1..100 }
}

internal fun benefitLabel(benefit: Benefit): String = benefit.benefitDescription.takeIf { it.isNotBlank() } ?: "방문 전 혜택 확인"
