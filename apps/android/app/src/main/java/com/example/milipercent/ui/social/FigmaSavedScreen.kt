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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.milipercent.R
import com.example.milipercent.data.local.BenefitSourceType
import com.example.milipercent.ui.BenefitListItem
import com.example.milipercent.ui.MiliSpotUiState
import com.example.milipercent.ui.destinationCenters
import com.example.milipercent.ui.map.MapAsset
import com.example.milipercent.ui.map.MapGreen
import com.example.milipercent.ui.map.MapInk
import com.example.milipercent.ui.map.MapLocationHeader
import com.example.milipercent.ui.map.MapMuted
import com.example.milipercent.ui.map.MapSystemBars

/** Figma 56:5453, backed by the existing account-specific favorites; no demo saved merchants. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FigmaSavedScreen(
    core: MiliSpotUiState,
    items: List<BenefitListItem>,
    isSignedIn: Boolean,
    isLegacy: Boolean,
    isAdmin: Boolean,
    isLoading: Boolean,
    unavailableCount: Int,
    unread: Boolean,
    onOpen: (String) -> Unit,
    onRemove: (String) -> Unit,
    onLogin: () -> Unit,
    onMap: () -> Unit,
    onReport: () -> Unit,
    onAdmin: () -> Unit,
    onNotifications: () -> Unit,
    onPreset: (String) -> Unit,
    onCurrentLocation: () -> Unit,
) {
    MapSystemBars()
    var sort by rememberSaveable { mutableStateOf(SavedSort.DISTANCE) }
    var sorting by rememberSaveable { mutableStateOf(false) }
    var regions by rememberSaveable { mutableStateOf(false) }
    var adminInfo by rememberSaveable { mutableStateOf(false) }
    val sorted = remember(items, sort) { savedPresentationItems(items, sort) }
    Column(Modifier.fillMaxSize().background(Color(0xFFF2FBF8)).testTag("figma_saved")) {
        MapLocationHeader(core.locationLabel, unread, { regions = true }, onNotifications, onLogin, showAccount = false)
        LazyColumn(Modifier.fillMaxSize().testTag("benefit_catalog"), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(Modifier.size(20.dp).background(Color(0xFF0CEFD3), CircleShape), contentAlignment = Alignment.Center) { Text("M", fontSize = 11.sp, color = MapGreen) }
                            Text(stringResource(R.string.saved_kicker), color = MapGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = .5.sp)
                        }
                        Text(stringResource(if (isLegacy) R.string.saved_local_title else R.string.saved_title), color = MapInk, fontSize = 20.sp, lineHeight = 27.sp, fontWeight = FontWeight.Medium)
                    }
                    Row(Modifier.heightIn(min = 40.dp).clip(CircleShape).background(MapInk).clickable(onClick = onReport).testTag("saved_report").padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        MapAsset(R.drawable.saved_figma_plus, 11.667.dp, 11.667.dp)
                        Text(stringResource(R.string.saved_report), fontSize = 12.sp, color = Color.White)
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().background(Color(0xFFE7F0EC), RoundedCornerShape(12.dp)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.weight(1f).heightIn(min = 40.dp).background(Color.White, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        MapAsset(R.drawable.saved_figma_segment_heart, 11.667.dp, 10.704.dp)
                        Text(stringResource(R.string.saved_tab), fontSize = 13.sp, color = MapInk, modifier = Modifier.padding(start = 3.dp, end = 4.dp))
                        Text(if (isLoading && items.isEmpty()) "…" else (items.size + unavailableCount).toString(), fontSize = 11.sp, color = Color(0xFFFF403E), modifier = Modifier.background(Color(0xFFFFEEEF), CircleShape).padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                    Row(Modifier.weight(1f).heightIn(min = 40.dp).clip(RoundedCornerShape(8.dp)).clickable { if (isAdmin) onAdmin() else adminInfo = true }.testTag("saved_admin").padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        MapAsset(R.drawable.saved_figma_manage, 10.5.dp, 9.333.dp)
                        Text(stringResource(R.string.saved_admin), fontSize = 13.sp, color = MapMuted, modifier = Modifier.padding(start = 5.dp, end = 8.dp))
                        Box(Modifier.size(6.dp).background(MapGreen, CircleShape))
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().background(Color(0xFFFFF5ED), RoundedCornerShape(12.dp)).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                    MapAsset(R.drawable.saved_figma_notice, 13.604.dp, 15.604.dp)
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(if (items.any { it.benefit.sourceType == BenefitSourceType.MMA_API }) R.string.saved_mma_notice else R.string.saved_notice), color = MapInk, fontSize = 13.sp, lineHeight = 19.sp)
                        Text(stringResource(R.string.saved_notice_body), color = Color(0xFF4B4D4F), fontSize = 11.sp, lineHeight = 15.sp)
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (isLoading && sorted.isEmpty()) stringResource(R.string.saved_loading) else stringResource(R.string.saved_count, sorted.size + unavailableCount), fontSize = 11.sp, color = MapMuted, modifier = Modifier.weight(1f))
                    Row(Modifier.heightIn(min = 40.dp).clip(CircleShape).clickable { sorting = true }.testTag("saved_sort").padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(stringResource(if (sort == SavedSort.DISTANCE) R.string.saved_distance_sort else R.string.saved_name_sort), fontSize = 11.sp, color = Color(0xFF4B4D4F))
                        MapAsset(R.drawable.saved_figma_down, 11.02.dp, 14.84.dp)
                    }
                }
            }
            if (unavailableCount > 0) item { Text(stringResource(R.string.saved_unavailable, unavailableCount), color = MapMuted, fontSize = 12.sp) }
            if (sorted.isEmpty()) item {
                Column(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(12.dp)).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    when {
                        isLoading -> { CircularProgressIndicator(Modifier.size(24.dp), color = MapGreen); Text(stringResource(R.string.saved_loading), color = MapMuted, fontSize = 13.sp) }
                        !isSignedIn -> {
                            Text(stringResource(R.string.saved_guest_title), color = MapInk, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Text(stringResource(R.string.saved_guest_body), color = MapMuted, fontSize = 13.sp, lineHeight = 20.sp)
                            SavedAction(stringResource(R.string.saved_login), "saved_login", onLogin)
                        }
                        unavailableCount > 0 -> Text(stringResource(R.string.saved_missing), color = MapMuted, fontSize = 14.sp)
                        else -> { Text(stringResource(R.string.saved_empty), color = MapInk, fontSize = 17.sp, fontWeight = FontWeight.Bold); Text(stringResource(R.string.saved_empty_body), color = MapMuted, fontSize = 13.sp); SavedAction(stringResource(R.string.saved_find), "saved_find", onMap) }
                    }
                }
            }
            items(sorted, key = { it.benefit.id }) { item -> FigmaSavedCard(item, { onOpen(item.benefit.id) }, { onRemove(item.benefit.id) }, onReport) }
            item {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp).background(Color(0xFFE1EAE6), RoundedCornerShape(12.dp)).padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MapAsset(R.drawable.saved_figma_compass, 13.604.dp, 13.604.dp)
                    Text(stringResource(R.string.saved_map_body), color = MapInk, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    SavedAction(stringResource(R.string.saved_map), "saved_map", onMap)
                }
            }
        }
    }
    if (sorting) ModalBottomSheet(onDismissRequest = { sorting = false }, containerColor = Color.White) {
        Column(Modifier.fillMaxWidth().padding(20.dp)) {
            Text(stringResource(R.string.saved_sort_title), color = MapInk, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            SavedSort.entries.forEach { value -> TextButton(onClick = { sort = value; sorting = false }, modifier = Modifier.fillMaxWidth().testTag("saved_sort_${value.name}")) { Text(stringResource(if (value == SavedSort.DISTANCE) R.string.saved_distance_sort else R.string.saved_name_sort), color = MapGreen) } }
        }
    }
    if (adminInfo) AlertDialog(onDismissRequest = { adminInfo = false }, title = { Text(stringResource(R.string.saved_admin)) }, text = { Text(stringResource(R.string.saved_admin_body)) }, confirmButton = { TextButton(onClick = { adminInfo = false }) { Text(stringResource(R.string.saved_ok)) } })
    if (regions) ModalBottomSheet(onDismissRequest = { regions = false }, containerColor = Color.White) {
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 480.dp), contentPadding = PaddingValues(20.dp)) {
            item { Text(stringResource(R.string.saved_region_title), color = MapInk, fontSize = 20.sp, fontWeight = FontWeight.Bold) }
            item { Text(stringResource(R.string.saved_region_body), color = MapMuted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 8.dp)) }
            item { TextButton(onClick = { onCurrentLocation(); regions = false }) { Text(stringResource(R.string.saved_current_location), color = MapGreen) } }
            items(destinationCenters.keys.toList()) { label -> TextButton(onClick = { onPreset(label); regions = false }, modifier = Modifier.fillMaxWidth()) { Text(label, color = MapGreen) } }
        }
    }
}

@Composable
private fun SavedAction(label: String, tag: String, onClick: () -> Unit) {
    Box(Modifier.heightIn(min = 40.dp).clip(CircleShape).background(MapGreen).clickable(onClick = onClick).testTag(tag).padding(horizontal = 12.dp, vertical = 4.dp), contentAlignment = Alignment.Center) {
        Text(label, fontSize = 11.sp, color = Color.White)
    }
}
