package com.example.milipercent.ui.social

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.milipercent.R
import com.example.milipercent.data.local.BenefitSourceType
import com.example.milipercent.model.BenefitStatus
import com.example.milipercent.ui.BenefitListItem
import com.example.milipercent.ui.map.MapAsset
import com.example.milipercent.ui.map.MapGreen
import com.example.milipercent.ui.map.MapInk
import com.example.milipercent.ui.map.MapMuted
import com.example.milipercent.ui.map.mapDistanceLabel
import com.example.milipercent.ui.map.mapSourceLabel
import com.example.milipercent.ui.map.toMapItemOrNull

@Composable
internal fun FigmaSavedCard(item: BenefitListItem, onOpen: () -> Unit, onRemove: () -> Unit, onReport: () -> Unit) {
    val benefit = item.benefit
    val hasCoordinates = benefit.toMapItemOrNull() != null
    val removeLabel = stringResource(R.string.saved_remove, benefit.name)
    Column(Modifier.fillMaxWidth().shadow(1.dp, RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp))
        .background(Color.White).clickable(onClick = onOpen).testTag("saved_card_${benefit.id}").padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(benefit.category, fontSize = 11.sp, color = Color(0xFF151936), maxLines = 1,
                        modifier = Modifier.background(Color(0xFFDFE0FF), CircleShape).padding(horizontal = 8.dp, vertical = 2.dp))
                    if (hasCoordinates && item.distanceKm != null) Row(Modifier.background(Color(0xFFEDFDF4), CircleShape).padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        MapAsset(R.drawable.saved_figma_pin, 11.02.dp, 14.84.dp)
                        Text(mapDistanceLabel(item.distanceKm), fontSize = 11.sp, color = Color(0xFF00B96B), fontWeight = FontWeight.Bold)
                    } else Row(Modifier.weight(1f, fill = false).background(if (benefit.sourceType == BenefitSourceType.MMA_API) Color(0xFFFFCF4F) else Color(0xFFEDF6F2), CircleShape).padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        if (benefit.sourceType == BenefitSourceType.MMA_API) MapAsset(R.drawable.saved_figma_award, 11.02.dp, 14.84.dp)
                        Text(mapSourceLabel(benefit), fontSize = 11.sp, color = if (benefit.sourceType == BenefitSourceType.MMA_API) Color(0xFF735800) else MapGreen, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Text(benefit.name, color = MapInk, fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(benefitLabel(benefit), color = Color(0xFF4B4D4F), fontSize = 13.sp, lineHeight = 18.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                if (benefit.status != BenefitStatus.ACTIVE) Text(stringResource(if (benefit.status == BenefitStatus.ENDED) R.string.saved_ended else R.string.saved_verify), color = Color(0xFFAC681E), fontSize = 11.sp)
            }
            Box(Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onRemove).semantics { contentDescription = removeLabel }.testTag("saved_remove_${benefit.id}"), contentAlignment = Alignment.Center) {
                MapAsset(R.drawable.saved_figma_heart, 18.125.dp, 16.979.dp)
            }
        }
        if (!hasCoordinates) Row(Modifier.fillMaxWidth().background(Color(0xFFEDF6F2), RoundedCornerShape(8.dp)).padding(start = 10.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MapAsset(R.drawable.saved_figma_warning, 13.02.dp, 18.84.dp)
            Text(stringResource(R.string.saved_no_coordinates), fontSize = 11.sp, color = Color(0xFF765A00), modifier = Modifier.weight(1f))
            Row(Modifier.heightIn(min = 40.dp).clip(CircleShape).clickable(onClick = onReport).testTag("saved_report_${benefit.id}").padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.saved_report_address), fontSize = 11.sp, color = MapGreen)
                MapAsset(R.drawable.saved_figma_arrow, 11.02.dp, 14.84.dp)
            }
        } else Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            MapAsset(R.drawable.saved_figma_check, 11.02.dp, 14.84.dp)
            Text(catalogRequirement(item), color = MapMuted, fontSize = 11.sp, lineHeight = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        }
    }
}
