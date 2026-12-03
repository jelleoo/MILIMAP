package com.example.milipercent.ui.social

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.milipercent.R
import com.example.milipercent.model.Benefit
import com.example.milipercent.model.BenefitStatus
import com.example.milipercent.ui.Canvas
import com.example.milipercent.ui.Navy
import com.example.milipercent.ui.PrimaryDark
import com.example.milipercent.ui.map.MapAsset
import com.example.milipercent.ui.map.MapMuted
import com.example.milipercent.ui.map.MapSystemBars
import com.example.milipercent.ui.map.mapDistanceLabel
import java.util.Locale

/** Original Figma 56:5220. Every merchant/offer/review field remains real repository data. */
@Composable
internal fun FigmaBenefitDetail(
    benefit: Benefit,
    state: SharedContentState,
    favorite: Boolean,
    distanceKm: Double?,
    onBack: () -> Unit,
    onFavorite: () -> Unit,
    onCall: () -> Unit,
    onMap: () -> Unit,
    onShare: () -> Unit,
    onReviews: () -> Unit,
    onReport: () -> Unit,
    onRequestPhoto: (String) -> Unit,
    onRequestReviewPhoto: (String) -> Unit,
    mapPreview: (@Composable (Modifier) -> Unit)? = null,
    photoUploader: @Composable () -> Unit = {},
) {
    MapSystemBars()
    LaunchedEffect(benefit.id) { onRequestPhoto(benefit.id) }
    Column(Modifier.fillMaxSize().background(Canvas).testTag("expanded_detail")) {
        Row(Modifier.fillMaxWidth().height(56.dp).background(Color.White).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp).testTag("navigate_back")) {
                Icon(painterResource(R.drawable.ic_milispot_back), stringResource(R.string.navigate_back), Modifier.size(28.dp), tint = PrimaryDark)
            }
            Text(stringResource(R.string.detail_title), fontSize = 20.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold, color = Navy)
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth().testTag("detail_content"), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            item(key = "hero") {
                Box(Modifier.fillMaxWidth().height(256.dp).testTag("detail_hero")) {
                    StoreImage(benefit.category, state.photoUrls["business:${benefit.id}"], Modifier.fillMaxSize(), RectangleShape)
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0x3314172B), Color(0xCC14172B)))))
                    Row(Modifier.align(Alignment.TopStart).padding(16.dp).clip(CircleShape).background(Color(0xFF0CEFD3)).padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        MapAsset(R.drawable.detail_figma_source, 14.667.dp, 14.dp)
                        Text(benefit.sourceLabel.ifBlank { stringResource(R.string.detail_source_unknown) }, color = PrimaryDark, fontSize = 11.sp, lineHeight = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        val summary = state.summaries[benefit.id]
                        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (summary != null && summary.count > 0) {
                                MapAsset(R.drawable.detail_figma_star, 15.dp, 14.25.dp)
                                Text(String.format(Locale.KOREA, "%.1f", summary.average), color = Color(0xFFFFC600), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                Text(stringResource(R.string.detail_review_count, summary.count), color = Color.White, fontSize = 11.sp)
                            } else Text(stringResource(R.string.detail_no_rating), color = Color.White, fontSize = 12.sp)
                        }
                        Row(Modifier.background(Color.White.copy(alpha = .2f), RoundedCornerShape(8.dp)).padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            MapAsset(R.drawable.detail_figma_status, 11.667.dp, 11.667.dp)
                            Text(detailStatus(benefit.status), color = Color.White, fontSize = 11.sp)
                        }
                    }
                }
            }
            item(key = "store") {
                Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(benefit.category, color = Color(0xFF585C7D), fontSize = 11.sp, letterSpacing = .55.sp)
                            Text(benefit.name, color = Navy, fontSize = 24.sp, lineHeight = 31.2.sp, fontWeight = FontWeight.Medium)
                        }
                        Box(Modifier.size(44.dp).clip(CircleShape).background(Color(0xFFF1F3F5)).clickable(onClick = onShare).testTag("detail_share").semantics { contentDescription = "혜택 공유" }, contentAlignment = Alignment.Center) { MapAsset(R.drawable.detail_figma_share, 16.438.dp, 18.083.dp) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                        MapAsset(R.drawable.detail_figma_pin, 12.dp, 15.dp)
                        Text(benefit.address.ifBlank { stringResource(R.string.detail_address_unknown) }, color = Color(0xFF4B4D4F), fontSize = 13.sp, lineHeight = 19.sp)
                    }
                    Row(Modifier.padding(start = 24.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        MapAsset(R.drawable.detail_figma_distance, 7.583.dp, 12.542.dp)
                        Text(if (distanceKm == null) stringResource(R.string.detail_distance_unknown) else stringResource(R.string.detail_distance, mapDistanceLabel(distanceKm)), color = Color(0xFF00A99A), fontSize = 11.sp)
                    }
                }
            }
            item(key = "offer") { DetailOfferCard(benefit, Modifier.padding(horizontal = 16.dp)) }
            item(key = "eligibility") { DetailEligibilityCard(benefit, Modifier.padding(horizontal = 16.dp)) }
            item(key = "location") { DetailLocationCard(benefit, onMap, mapPreview, Modifier.padding(horizontal = 16.dp)) }
            item(key = "reviews") { DetailReviewSection(benefit.id, state, onReviews, onRequestReviewPhoto, Modifier.padding(horizontal = 16.dp)) }
            item(key = "report") {
                Text(stringResource(R.string.detail_report), color = PrimaryDark, fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable(onClick = onReport).testTag("detail_report").padding(vertical = 16.dp))
            }
            item(key = "uploader") { photoUploader() }
        }
        DetailActionBar(favorite, !benefit.phone.isNullOrBlank(), onFavorite, onCall, onMap)
    }
}

@Composable
private fun DetailActionBar(favorite: Boolean, hasPhone: Boolean, onFavorite: () -> Unit, onCall: () -> Unit, onMap: () -> Unit) {
    Row(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFF1F3F5)).clickable(onClick = onFavorite).testTag("detail_favorite").semantics { contentDescription = if (favorite) "찜 해제" else "찜하기"; selected = favorite }, verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            if (favorite) MapAsset(R.drawable.detail_figma_heart, 18.125.dp, 16.979.dp) else Icon(painterResource(R.drawable.ic_milispot_heart), null, Modifier.size(18.125.dp, 16.979.dp), tint = MapMuted)
            Text(if (favorite) stringResource(R.string.detail_saved) else stringResource(R.string.detail_save), fontSize = 10.sp, color = MapMuted)
        }
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFF1F3F5)).clickable(enabled = hasPhone, onClick = onCall).testTag("detail_call").semantics { contentDescription = "전화" }, contentAlignment = Alignment.Center) { MapAsset(R.drawable.detail_figma_phone, 16.396.dp, 16.417.dp) }
        Box(Modifier.weight(1f).background(Navy, RoundedCornerShape(12.dp)).padding(bottom = 4.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clip(RoundedCornerShape(12.dp)).background(PrimaryDark).clickable(onClick = onMap).testTag("detail_map").padding(horizontal = 10.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
                MapAsset(R.drawable.detail_figma_route, 16.667.dp, 16.667.dp)
                Text(stringResource(R.string.detail_open_map), color = Color.White, fontSize = 13.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

internal fun detailStatus(status: BenefitStatus): String = when (status) { BenefitStatus.ACTIVE -> "이용 가능"; BenefitStatus.ENDED -> "종료"; else -> "확인 필요" }

internal fun detailHasCoordinates(benefit: Benefit): Boolean = benefit.latitude?.let { it.isFinite() && it in -90.0..90.0 } == true && benefit.longitude?.let { it.isFinite() && it in -180.0..180.0 } == true
