package com.example.milipercent.ui.map

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.milipercent.R
import com.example.milipercent.ui.BenefitListItem
import com.example.milipercent.ui.social.StoreImage

@Composable
internal fun FigmaMapBenefitCard(
    item: BenefitListItem,
    favorite: Boolean,
    photoUrl: String?,
    onRequestPhoto: (String) -> Unit,
    onFavorite: () -> Unit,
    onOpen: () -> Unit,
) {
    val benefit = item.benefit
    val context = LocalContext.current
    LaunchedEffect(benefit.id) { onRequestPhoto(benefit.id) }
    Column(
        Modifier.fillMaxWidth().shadow(10.dp, RoundedCornerShape(16.dp)).background(Color.White, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp)).clickable(onClick = onOpen).testTag("benefit_card_${benefit.id}").padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(benefit.category, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.background(MapInk, CircleShape).padding(horizontal = 8.dp, vertical = 4.dp))
            MapAsset(R.drawable.map_figma_distance, 8.667.dp, 10.292.dp)
            Text(mapDistanceLabel(item.distanceKm), color = MapMuted, fontSize = 11.sp, modifier = Modifier.weight(1f))
            Box(Modifier.size(32.dp).clip(CircleShape).clickable(onClick = onFavorite), contentAlignment = Alignment.Center) {
                if (favorite) MapAsset(R.drawable.map_figma_heart, 15.406.dp, 14.432.dp, "찜 해제")
                else Icon(painterResource(R.drawable.ic_milispot_heart), "찜하기", Modifier.size(15.406.dp, 14.432.dp), tint = MapMuted)
            }
        }
        HorizontalDivider(color = Color(0xFFF1F3F5))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(benefit.name, fontSize = 20.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold, color = Color(0xFF181A1C), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    MapAsset(R.drawable.map_figma_source, 11.dp, 10.5.dp)
                    Text(mapSourceLabel(benefit), color = MapInk, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.background(Color(0xFFF0F0FF), RoundedCornerShape(3.dp)).padding(horizontal = 4.dp, vertical = 1.dp))
                }
                Text(benefit.address.ifBlank { "주소 확인 필요" }, color = Color(0xFF55585B), fontSize = 12.sp, lineHeight = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            StoreImage(benefit.category, photoUrl, Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)))
        }
        Row(Modifier.clip(RoundedCornerShape(6.dp)).background(Color(0xFFFFEEEF)).padding(horizontal = 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            MapAsset(R.drawable.map_figma_ticket, 11.667.dp, 9.333.dp)
            Text(benefit.benefitDescription.ifBlank { "방문 전 혜택 내용 확인" }, color = Color(0xFFFF403E), fontSize = 12.sp, fontWeight = FontWeight.Bold, lineHeight = 17.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Row(Modifier.fillMaxWidth().background(MapPale, RoundedCornerShape(8.dp)).padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MapAsset(R.drawable.map_figma_info, 11.667.dp, 11.667.dp)
            val condition = benefit.usageCondition?.trim()?.takeIf { it.isNotEmpty() && it !in setOf("없음", "미상", "-") }
            Text(condition ?: "대상·할인 조건은 방문 전 업소에 확인해 주세요.", color = Color(0xFF66686A), fontSize = 10.sp, lineHeight = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val phone = benefit.phone?.filter { it.isDigit() || it == '+' }.orEmpty()
            Box(Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(MapPale).clickable(enabled = phone.isNotBlank()) {
                runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phone, null))) }
                    .onFailure { Toast.makeText(context, "전화 앱을 열 수 없습니다.", Toast.LENGTH_SHORT).show() }
            }, contentAlignment = Alignment.Center) { MapAsset(R.drawable.map_figma_phone, 12.267.dp, 12.271.dp, if (phone.isBlank()) "전화번호 없음" else "전화하기") }
            Row(Modifier.weight(1f).height(44.dp).shadow(3.dp, RoundedCornerShape(12.dp)).background(MapGreen, RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp)).clickable { context.openNaverMap(benefit) }.padding(horizontal = 10.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                MapAsset(R.drawable.map_figma_route, 12.415.dp, 12.418.dp)
                Text("네이버 지도에서 보기", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 5.dp), maxLines = 1)
            }
            Row(Modifier.height(44.dp).background(MapInk, RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp)).clickable(onClick = onOpen).padding(horizontal = 13.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("상세정보", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                MapAsset(R.drawable.map_figma_chevron, 4.317.dp, 7.dp)
            }
        }
    }
}
