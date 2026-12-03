package com.example.milipercent.ui.social

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.milipercent.R
import com.example.milipercent.model.Benefit
import com.example.milipercent.model.BenefitStatus
import com.example.milipercent.ui.BenefitListItem
import com.example.milipercent.ui.PrimaryDark
import com.example.milipercent.ui.map.MapAsset
import com.example.milipercent.ui.map.MapInk
import com.example.milipercent.ui.map.MapMuted
import com.example.milipercent.ui.map.mapDistanceLabel
import com.example.milipercent.ui.map.mapSourceLabel
import java.util.Locale

internal data class HomeCategory(val label: String, val category: String, val background: Color, val badge: Color, val ink: Color)

internal val homeCategories = listOf(
    HomeCategory("음식", "음식", Color(0xFFFFF5ED), Color(0xFFFFEEEF), Color(0xFFFF403E)),
    HomeCategory("카페", "카페", Color(0xFFFFDF95), Color(0xFFEFC142).copy(alpha = .4f), Color(0xFF735800)),
    HomeCategory("병원", "병원", Color(0xFFEDFDF4), Color(0xFFEDFDF4), Color(0xFF00B96B)),
    HomeCategory("미용·뷰티", "미용·뷰티", Color(0xFFFFEEEF), Color(0xFFFFEEEF), Color(0xFFFF403E)),
    HomeCategory("문화·여가", "문화·여가", Color(0xFFDFE0FF), Color(0xFFEDF0FF), MapInk),
    HomeCategory("숙박", "숙박", Color(0xFFE6FFF8), Color(0xFFE7F0EC), PrimaryDark),
    HomeCategory("기타", "기타", Color(0xFFF1F3F5), Color(0xFFDCE4E1), Color(0xFF4B4D4F)),
    HomeCategory("전체", "전체", Color(0xFFD5D7FE), Color(0xFFC1C4E9).copy(alpha = .4f), Color(0xFF595D7D)),
)

/** Keep DB keys as labels and callback values; do not invent prototype-only categories. */
internal fun homeCategoriesFor(benefits: List<Benefit>): List<HomeCategory> {
    val known = homeCategories.map { it.category }.toSet()
    val extra = benefits.asSequence().filter { it.status != BenefitStatus.ENDED }
        .map { it.category }.filter { it.isNotBlank() && it !in known }.distinct().sorted()
        .map { HomeCategory(it, it, Color(0xFFF1F3F5), Color(0xFFDCE4E1), Color(0xFF4B4D4F)) }.toList()
    return homeCategories.dropLast(1) + extra + homeCategories.last()
}

internal fun homeCategoryTileCount(counts: Map<String, Int>, category: String): Int =
    if (category == "전체") counts.values.sum() else counts[category] ?: 0

internal fun homeCategoryCounts(benefits: List<Benefit>): Map<String, Int> =
    benefits.asSequence().filter { it.status != BenefitStatus.ENDED }.groupingBy { it.category }.eachCount()

@Composable
internal fun HomeCategories(benefits: List<Benefit>, onCategory: (String) -> Unit, modifier: Modifier = Modifier, isLoading: Boolean = false) {
    val counts = remember(benefits) { homeCategoryCounts(benefits) }
    val categories = remember(benefits) { homeCategoriesFor(benefits) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.home_categories_title), fontSize = 20.sp, fontWeight = FontWeight.Medium, color = Color(0xFF181A1C))
            Text(stringResource(R.string.home_counts_registered), fontSize = 11.sp, color = MapMuted)
        }
        categories.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { category ->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).clickable { onCategory(category.category) }.testTag("home_category_${category.category}").padding(bottom = 2.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Box(Modifier.size(56.dp).shadow(1.dp, RoundedCornerShape(16.dp)).background(category.background, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) { Text(if (category.category == "전체") "🗂️" else categoryEmoji(category.category), fontSize = 32.sp) }
                        Text(category.label, color = Color(0xFF181A1C), fontSize = 12.sp, maxLines = 1)
                        Text(if (isLoading) "확인 중" else "등록 ${homeCategoryTileCount(counts, category.category)}곳", color = category.ink, fontSize = 10.sp, modifier = Modifier.background(category.badge, RoundedCornerShape(4.dp)).padding(horizontal = 4.dp, vertical = 1.dp))
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
internal fun HomeTip(modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().shadow(4.dp, RoundedCornerShape(16.dp)).background(MapInk, RoundedCornerShape(16.dp)).padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.home_tip_tag), color = Color(0xFF0CEFD3), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.background(PrimaryDark, CircleShape).padding(horizontal = 8.dp, vertical = 2.dp))
            Text(stringResource(R.string.home_tip_title), color = Color.White, fontSize = 17.sp, lineHeight = 21.25.sp, fontWeight = FontWeight.Medium)
            Text(stringResource(R.string.home_tip_description), color = Color(0xFFB1B3B5), fontSize = 11.sp, lineHeight = 15.sp)
        }
        Box(Modifier.size(64.dp).background(PrimaryDark.copy(alpha = .2f), CircleShape), contentAlignment = Alignment.Center) { MapAsset(R.drawable.home_figma_medal, 18.133.dp, 30.733.dp) }
    }
}

@Composable
internal fun HomeStoreCard(item: BenefitListItem, shared: SharedContentState, favorite: Boolean, onRequestPhoto: (String) -> Unit, onOpen: () -> Unit, onFavorite: () -> Unit) {
    val benefit = item.benefit
    LaunchedEffect(benefit.id) { onRequestPhoto(benefit.id) }
    Column(Modifier.width(240.dp).shadow(2.dp, RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp)).background(Color.White).clickable(onClick = onOpen).testTag("home_store_${benefit.id}")) {
        Box(Modifier.fillMaxWidth().height(128.dp)) {
            StoreImage(benefit.category, shared.photoUrls["business:${benefit.id}"], Modifier.fillMaxSize())
            // The requested photo discount overlay is intentionally removed; the body has the actual offer.
            Box(Modifier.align(Alignment.TopEnd).padding(8.dp).size(32.dp).clip(CircleShape).background(Color.White).clickable(onClick = onFavorite), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_milispot_heart), if (favorite) "찜 해제" else "찜하기", Modifier.size(18.125.dp, 16.9792.dp), tint = if (favorite) Color(0xFFFF403E) else MapMuted)
            }
            Row(Modifier.align(Alignment.BottomEnd).padding(8.dp).clip(RoundedCornerShape(6.dp)).background(MapInk.copy(alpha = .8f)).padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                MapAsset(R.drawable.home_figma_verified, 11.02.dp, 14.84.dp)
                Text(mapSourceLabel(benefit), color = Color.White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(142.dp))
            }
        }
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(benefit.category, fontSize = 11.sp, color = MapMuted, modifier = Modifier.weight(1f))
                val summary = shared.summaries[benefit.id]
                if (summary != null && summary.count > 0) Row(verticalAlignment = Alignment.CenterVertically) { MapAsset(R.drawable.home_figma_star, 11.02.dp, 14.84.dp); Text(String.format(Locale.KOREA, "%.1f (%d)", summary.average, summary.count), color = Color(0xFF00C9B9), fontSize = 11.sp) }
                else Text("후기 준비 중", color = MapMuted, fontSize = 10.sp)
            }
            Text(benefit.name, color = Color(0xFF181A1C), fontSize = 17.sp, lineHeight = 23.8.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(benefitLabel(benefit), color = Color(0xFF4B4D4F), fontSize = 13.sp, lineHeight = 18.85.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Row(Modifier.fillMaxWidth().padding(top = 9.dp).background(Color(0xFFEDF6F2), RoundedCornerShape(8.dp)).padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                MapAsset(R.drawable.home_figma_distance, 11.02.dp, 14.84.dp)
                Text(mapDistanceLabel(item.distanceKm), color = MapMuted, fontSize = 10.sp, modifier = Modifier.weight(1f))
                Text(if (benefit.status == BenefitStatus.ACTIVE) "이용 가능" else "확인 필요", color = if (benefit.status == BenefitStatus.ACTIVE) Color(0xFF00B96B) else Color(0xFFCC8100), fontSize = 10.sp)
            }
        }
    }
}
