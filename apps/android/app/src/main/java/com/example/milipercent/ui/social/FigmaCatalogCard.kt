package com.example.milipercent.ui.social

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.milipercent.R
import com.example.milipercent.data.social.ReviewSummary
import com.example.milipercent.model.BenefitStatus
import com.example.milipercent.ui.BenefitListItem
import com.example.milipercent.ui.map.MapAsset
import com.example.milipercent.ui.map.MapGreen
import com.example.milipercent.ui.map.MapInk
import com.example.milipercent.ui.map.MapMuted
import com.example.milipercent.ui.map.mapDistanceLabel
import com.example.milipercent.ui.map.mapSourceLabel
import java.util.Locale

@Composable
internal fun FigmaCatalogCard(
    item: BenefitListItem,
    favorite: Boolean,
    summary: ReviewSummary?,
    photoUrl: String?,
    onRequestPhoto: (String) -> Unit,
    onOpen: () -> Unit,
    onFavorite: () -> Unit,
) {
    val b = item.benefit
    LaunchedEffect(b.id) { onRequestPhoto(b.id) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.White)
        .clickable(onClick = onOpen).testTag("catalog_card_${b.id}").padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(88.dp).clip(RoundedCornerShape(8.dp))) {
                StoreImage(b.category, photoUrl, Modifier.size(88.dp))
                Text(mapSourceLabel(b), color = MapGreen, fontSize = 9.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.BottomStart).padding(4.dp)
                        .background(Color.White.copy(alpha = .94f), RoundedCornerShape(4.dp)).padding(horizontal = 5.dp, vertical = 2.dp))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(b.name, color = MapInk, fontSize = 16.sp, lineHeight = 24.sp,
                        fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f))
                    Box(Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onFavorite)
                        .semantics { contentDescription = if (favorite) "${b.name} 찜 해제" else "${b.name} 찜하기" }
                        .testTag("catalog_favorite_${b.id}"), contentAlignment = Alignment.Center) {
                        MapAsset(if (favorite) R.drawable.catalog_figma_heart_filled else R.drawable.catalog_figma_heart, 19.406.dp, 20.432.dp)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(b.category, color = MapMuted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text(mapDistanceLabel(item.distanceKm), color = MapGreen, fontSize = 12.sp)
                }
                if (summary != null && summary.count > 0) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    MapAsset(R.drawable.catalog_figma_star, 13.02.dp, 18.84.dp)
                    Text(String.format(Locale.KOREA, "%.1f (%d)", summary.average, summary.count), fontSize = 11.sp, color = MapMuted)
                }
                Text(benefitLabel(b), color = Color(0xFFFF403E), fontSize = 11.sp, lineHeight = 15.sp,
                    fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.background(Color(0xFFFFEEEF), RoundedCornerShape(5.dp)).padding(horizontal = 7.dp, vertical = 4.dp))
                Text(if (b.status == BenefitStatus.ACTIVE) b.eligibleTarget?.takeIf { it.isNotBlank() } ?: "이용 가능" else "확인 필요",
                    color = if (b.status == BenefitStatus.ACTIVE) MapGreen else Color(0xFFAC681E), fontSize = 10.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.background(Color(0xFFEDF6F2), RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 3.dp))
            }
        }
        Row(Modifier.fillMaxWidth().background(Color(0xFFEDF6F2), RoundedCornerShape(6.dp)).padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MapAsset(R.drawable.catalog_figma_requirement, 13.02.dp, 18.84.dp)
            Text(catalogRequirement(item), color = MapGreen, fontSize = 11.sp, lineHeight = 15.sp,
                maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        }
        if (b.latitude == null || b.longitude == null) Text("위치 확인 필요 · 지도 핀 미표시", fontSize = 10.sp, color = Color(0xFFAC681E))
    }
}
