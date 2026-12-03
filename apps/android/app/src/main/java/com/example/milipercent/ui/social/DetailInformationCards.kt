package com.example.milipercent.ui.social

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.milipercent.R
import com.example.milipercent.model.Benefit
import com.example.milipercent.ui.Navy
import com.example.milipercent.ui.PrimaryDark
import com.example.milipercent.ui.PrimarySoft
import com.example.milipercent.ui.map.MapAsset
import com.example.milipercent.ui.map.MapMuted

@Composable
internal fun DetailOfferCard(b: Benefit, modifier: Modifier) {
    Box(modifier.fillMaxWidth().background(Navy, RoundedCornerShape(12.dp)).padding(bottom = 4.dp).testTag("detail_offer")) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Brush.linearGradient(listOf(Color(0xFFE6FFF8), Color.White, PrimarySoft))).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MapAsset(R.drawable.detail_figma_benefit, 8.333.dp, 16.667.dp)
                Text(stringResource(R.string.detail_offer_title), color = Navy, fontSize = 17.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                Text(detailStatus(b.status), color = Color.White, fontSize = 11.sp, modifier = Modifier.background(Color(0xFFFF403E), CircleShape).padding(horizontal = 8.dp, vertical = 2.dp))
            }
            Column(Modifier.fillMaxWidth().background(Color.White.copy(alpha = .9f), RoundedCornerShape(8.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(R.string.detail_offer_content), color = Color(0xFF585C7D), fontSize = 11.sp)
                Text(benefitLabel(b), color = Color(0xFFFF403E), fontSize = 20.sp, lineHeight = 27.sp, fontWeight = FontWeight.Medium)
            }
            Row(Modifier.fillMaxWidth().background(Color(0x330CEFD3), RoundedCornerShape(8.dp)).padding(12.dp), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MapAsset(R.drawable.detail_figma_bonus, 16.667.dp, 17.833.dp)
                DetailField(stringResource(R.string.detail_conditions), b.usageCondition)
            }
        }
    }
}

@Composable
internal fun DetailEligibilityCard(b: Benefit, modifier: Modifier) {
    Column(modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(12.dp)).padding(16.dp).testTag("detail_eligibility"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DetailCardTitle(R.drawable.detail_figma_eligibility, stringResource(R.string.detail_eligibility_title))
        Column(Modifier.fillMaxWidth().background(Color(0xFFF1F3F5), RoundedCornerShape(8.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            DetailField(stringResource(R.string.detail_target), b.eligibleTarget)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { MapAsset(R.drawable.detail_figma_check, 15.dp, 17.dp); DetailField(stringResource(R.string.detail_verification), b.verificationMethod) }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { MapAsset(R.drawable.detail_figma_requirement, 15.dp, 17.dp); DetailField(stringResource(R.string.detail_phone), b.phone) }
        Row(Modifier.fillMaxWidth().background(Color(0xFFFFF5ED), RoundedCornerShape(8.dp)).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MapAsset(R.drawable.detail_figma_warning, 15.dp, 17.dp)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.detail_before_visit), color = Color(0xFFFF8400), fontSize = 11.sp, fontWeight = FontWeight.Medium)
                Text(stringResource(R.string.detail_caution), color = Color(0xFF4B4D4F), fontSize = 11.sp, lineHeight = 16.sp)
            }
        }
        DetailField(stringResource(R.string.detail_source), b.sourceLabel)
        DetailField(stringResource(R.string.detail_verified_date), b.lastVerifiedAt)
    }
}

@Composable
internal fun DetailLocationCard(b: Benefit, onMap: () -> Unit, mapPreview: (@Composable (Modifier) -> Unit)?, modifier: Modifier) {
    Column(modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(12.dp)).padding(16.dp).testTag("detail_location"), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DetailCardTitle(R.drawable.detail_figma_map, stringResource(R.string.detail_location_title))
        Box(Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(8.dp)).background(PrimarySoft), contentAlignment = Alignment.Center) {
            if (detailHasCoordinates(b) && mapPreview != null) mapPreview(Modifier.fillMaxSize())
            else Text(stringResource(if (detailHasCoordinates(b)) R.string.detail_location_external else R.string.detail_no_coordinates), color = MapMuted, fontSize = 12.sp, modifier = Modifier.align(if (detailHasCoordinates(b)) Alignment.TopCenter else Alignment.Center).padding(16.dp))
            if (detailHasCoordinates(b)) Row(Modifier.align(Alignment.Center).clip(CircleShape).background(Color(0xFF14172B)).clickable(onClick = onMap).testTag("detail_location_open").padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                MapAsset(R.drawable.detail_figma_map_pin, 10.dp, 13.333.dp)
                Text(stringResource(R.string.detail_location_action), color = Color.White, fontSize = 11.sp)
            }
        }
        Text(b.address.ifBlank { stringResource(R.string.detail_address_unknown) }, color = MapMuted, fontSize = 11.sp, lineHeight = 16.sp)
        if (!detailHasCoordinates(b)) Text(stringResource(R.string.detail_search_address), color = PrimaryDark, fontSize = 11.sp)
    }
}

@Composable
internal fun DetailCardTitle(asset: Int, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(32.dp).background(if (asset == R.drawable.detail_figma_eligibility) Color(0xFFEDF0FF) else Color(0xFFE6FFF8), CircleShape), contentAlignment = Alignment.Center) {
            if (asset == R.drawable.detail_figma_eligibility) MapAsset(asset, 12.dp, 15.dp) else MapAsset(asset, 13.5.dp, 13.5.dp)
        }
        Text(title, color = Navy, fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
internal fun DetailField(label: String, value: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, color = Color(0xFF585C7D), fontSize = 11.sp)
        Text(value?.takeIf { it.isNotBlank() } ?: stringResource(R.string.detail_unknown), color = Navy, fontSize = 13.sp, lineHeight = 19.sp)
    }
}
