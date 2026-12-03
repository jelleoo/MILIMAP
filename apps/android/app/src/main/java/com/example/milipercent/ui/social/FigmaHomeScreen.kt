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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.milipercent.R
import com.example.milipercent.data.social.SocialValidation
import com.example.milipercent.ui.MiliSpotUiState
import com.example.milipercent.ui.PrimaryBlue
import com.example.milipercent.ui.PrimaryDark
import com.example.milipercent.ui.destinationCenters
import com.example.milipercent.ui.map.MapAsset
import com.example.milipercent.ui.map.MapInk
import com.example.milipercent.ui.map.MapLocationHeader
import com.example.milipercent.ui.map.MapMuted
import com.example.milipercent.ui.map.MapSystemBars
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

/** Figma layout with actual account/benefit state; no prototype identities or coupon claims. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FigmaHomeScreen(
    core: MiliSpotUiState,
    shared: SharedContentState,
    favorites: Set<String>,
    onOpen: (String) -> Unit,
    onFavorite: (String) -> Unit,
    onSearch: () -> Unit,
    onSearchText: (String) -> Unit,
    onCategory: (String) -> Unit,
    onMap: () -> Unit,
    onSettings: () -> Unit,
    onSaved: () -> Unit,
    onCatalog: () -> Unit,
    onNotifications: () -> Unit,
    onAccount: () -> Unit,
    onPreset: (String) -> Unit,
    onRequestPhoto: (String) -> Unit,
) {
    MapSystemBars()
    var regions by rememberSaveable { mutableStateOf(false) }
    var authInfo by rememberSaveable { mutableStateOf(false) }
    val near = core.visibleBenefits.take(8)
    val keyboard = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()
    val showMapShortcut by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 } }
    fun search() { keyboard?.hide(); onSearch() }
    val userName = shared.user?.displayName ?: core.user?.displayName ?: stringResource(R.string.home_guest_name)
    val days = shared.preferences["discharge"]?.jsonPrimitive?.contentOrNull?.let(SocialValidation::daysUntil)

    Column(Modifier.fillMaxSize()) {
        MapLocationHeader(core.locationLabel, shared.notifications.any { it.readAt == null }, { regions = true }, onNotifications, onAccount)
        Box(Modifier.weight(1f)) {
            LazyColumn(Modifier.fillMaxSize().testTag("expanded_home"), state = listState, contentPadding = PaddingValues(bottom = 84.dp)) {
                item {
                    Column {
                        HomeHero(core.searchText, core.locationLabel, onSearchText, ::search, { regions = true }, onSettings, { authInfo = true })
                        HomePass(userName, days, core.visibleBenefits.size, favorites.size, core.isLoading || core.isLocationSearchPending, onSettings, { authInfo = true }, onSaved,
                            Modifier.padding(horizontal = 16.dp).offset(y = (-16).dp))
                    }
                }
                item { HomeCategories(core.benefits, onCategory, Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp), isLoading = core.isLoading) }
                item { HomeTip(Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp)) }
                item {
                    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                MapAsset(R.drawable.home_figma_hot, 9.333.dp, 10.5.dp)
                                Text(stringResource(R.string.home_stores_kicker), color = Color(0xFFFF403E), fontSize = 13.sp)
                            }
                            Text(stringResource(R.string.home_stores_title), fontSize = 24.sp, lineHeight = 31.2.sp, fontWeight = FontWeight.Medium, color = Color(0xFF181A1C))
                        }
                        Box(Modifier.heightIn(min = 40.dp).clickable(onClick = onCatalog).testTag("home_see_all"), contentAlignment = Alignment.Center) {
                            MapAsset(R.drawable.home_figma_all, 72.94.dp, 18.84.dp, "검색 범위 혜택 전체 보기")
                        }
                    }
                }
                item {
                    LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(near, key = { it.benefit.id }) { item -> HomeStoreCard(item, shared, item.benefit.id in favorites, onRequestPhoto, { onOpen(item.benefit.id) }, { onFavorite(item.benefit.id) }) }
                    }
                    if (near.isEmpty()) Text(if (core.isLoading || core.isLocationSearchPending) "주변 혜택을 불러오고 있어요…" else stringResource(R.string.home_missing_benefits), Modifier.padding(16.dp), color = MapMuted, fontSize = 13.sp)
                }
                item { Text(if (core.isLoading) "등록 혜택을 확인하고 있어요" else "현재 검색 ${core.visibleBenefits.size}곳 · 전체 등록 ${core.benefits.size}곳", Modifier.padding(16.dp), fontSize = 11.sp, color = MapMuted) }
            }
            if (showMapShortcut) Row(Modifier.align(Alignment.BottomEnd).padding(16.dp).shadow(10.dp, CircleShape).clip(CircleShape).background(Color(0xFF181A1C)).clickable(onClick = onMap).testTag("home_map_shortcut").padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MapAsset(R.drawable.home_figma_map, 16.417.dp, 16.458.dp)
                Text(stringResource(R.string.home_map_shortcut), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Box(Modifier.size(8.dp).background(PrimaryDark, CircleShape))
            }
        }
    }
    if (authInfo) AlertDialog(onDismissRequest = { authInfo = false }, title = { Text(stringResource(R.string.home_auth_dialog_title)) }, text = { Text(stringResource(R.string.home_auth_dialog_body)) }, confirmButton = { TextButton(onClick = { authInfo = false }) { Text("확인") } })
    if (regions) ModalBottomSheet(onDismissRequest = { regions = false }, containerColor = Color.White) {
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 480.dp), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Text("휴가 갈 지역을 골라보세요", color = MapInk, fontSize = 21.sp, fontWeight = FontWeight.Bold) }
            item { Text("선택한 지역의 검색 범위로 홈과 지도를 함께 바꿉니다.", color = MapMuted, fontSize = 12.sp) }
            items(destinationCenters.keys.toList()) { place -> Text(place, Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onPreset(place); regions = false }.padding(12.dp), color = PrimaryDark, fontSize = 15.sp) }
        }
    }
}

@Composable
private fun HomeHero(value: String, location: String, onValue: (String) -> Unit, onSearch: () -> Unit, onRegion: () -> Unit, onSettings: () -> Unit, onAuth: () -> Unit) {
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)).background(PrimaryBlue)) {
        Box(Modifier.align(Alignment.TopStart).offset(x = 32.dp, y = 8.dp).size(64.dp).background(Color.White.copy(alpha = .2f), CircleShape))
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).clip(CircleShape).background(Color.White.copy(alpha = .8f)).clickable(onClick = onRegion).padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    MapAsset(R.drawable.home_figma_clock, 13.02.dp, 18.84.dp)
                    Text(stringResource(R.string.home_destination), fontSize = 11.sp, color = Color(0xFF4B4D4F))
                    Text(location, fontSize = 11.sp, color = MapInk, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    MapAsset(R.drawable.home_figma_down, 13.02.dp, 18.84.dp)
                }
                Row(Modifier.clip(CircleShape).background(MapInk).clickable(onClick = onAuth).padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    MapAsset(R.drawable.home_figma_shield, 13.02.dp, 18.84.dp)
                    Text(stringResource(R.string.home_auth_pending), color = Color.White, fontSize = 10.sp)
                }
            }
            Column {
                Text(stringResource(R.string.home_hero_first), color = Color(0xFF181A1C), fontSize = 24.sp, lineHeight = 33.sp, fontWeight = FontWeight.Medium)
                Text(stringResource(R.string.home_hero_second), color = PrimaryDark, fontSize = 24.sp, lineHeight = 33.sp, fontWeight = FontWeight.Medium)
            }
            Row(Modifier.fillMaxWidth().shadow(5.dp, CircleShape).background(Color.White, CircleShape).heightIn(min = 52.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MapAsset(R.drawable.home_figma_search, 16.292.dp, 16.271.dp)
                BasicTextField(value, onValue, Modifier.weight(1f).testTag("home_search"), singleLine = true, textStyle = TextStyle(fontFamily = com.example.milipercent.ui.WantedSans, color = MapInk, fontSize = 14.sp), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { onSearch() }), decorationBox = { inner -> Box { if (value.isEmpty()) Text(stringResource(R.string.home_search_hint), color = Color(0xFFB1B3B5), fontSize = 14.sp); inner() } })
                if (value.isNotBlank()) Text("검색", fontSize = 12.sp, color = PrimaryDark, fontWeight = FontWeight.Bold, modifier = Modifier.clickable(onClick = onSearch).padding(vertical = 12.dp))
                Box(Modifier.size(32.dp).clip(CircleShape).clickable(onClick = onSettings).testTag("home_settings"), contentAlignment = Alignment.Center) { MapAsset(R.drawable.home_figma_filters, 13.565.dp, 13.848.dp, "휴가 준비 설정") }
            }
        }
    }
}

@Composable
private fun HomePass(name: String, days: Long?, count: Int, savedCount: Int, isLoading: Boolean, onSettings: () -> Unit, onAuth: () -> Unit, onSaved: () -> Unit, modifier: Modifier) {
    Box(modifier.shadow(2.dp, RoundedCornerShape(12.dp)).clip(RoundedCornerShape(12.dp)).background(Color.White)) {
        Box(Modifier.fillMaxWidth().height(6.dp).background(Brush.horizontalGradient(listOf(PrimaryDark, Color(0xFFFF8400)))))
        Column(Modifier.fillMaxWidth().heightIn(min = 200.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Row(Modifier.background(Color(0xFFFFF5ED), CircleShape).padding(horizontal = 6.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) { MapAsset(R.drawable.home_figma_pass_tag, 11.02.dp, 14.84.dp); Text(stringResource(R.string.home_pass_tag), color = Color(0xFFFF8400), fontSize = 10.sp) }
                        Text(stringResource(R.string.home_military_target), color = MapInk, fontSize = 9.sp, modifier = Modifier.background(Color(0xFFEDF0FF), CircleShape).padding(horizontal = 5.dp, vertical = 3.dp))
                    }
                    Text(stringResource(R.string.home_greeting, name), color = Color(0xFF181A1C), fontSize = 20.sp, lineHeight = 27.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(if (isLoading) "혜택 범위를 확인하고 있어요" else stringResource(R.string.home_pass_scope, count), color = MapMuted, fontSize = 12.sp, lineHeight = 18.sp)
                }
                Column(Modifier.widthIn(min = 64.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFF1F3F5)).clickable(onClick = onSettings).testTag("home_dday").padding(horizontal = 10.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.home_dday_title), color = MapMuted, fontSize = 12.sp, lineHeight = 18.sp)
                    Text(if (days == null) stringResource(R.string.home_dday_empty) else if (days == 0L) "D-DAY" else if (days > 0) "D-$days" else "D+${-days}", color = Color(0xFFFF403E), fontSize = if (days == null) 12.sp else 20.sp, fontWeight = FontWeight.Bold)
                }
            }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(0xFFEDF6F2)), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).clickable(onClick = onAuth).testTag("home_auth_info").padding(horizontal = 8.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) { MapAsset(R.drawable.home_figma_qr, 12.733.dp, 12.733.dp); Text(stringResource(R.string.home_auth_action), fontSize = 12.sp, color = MapInk) }
                Text("|", color = Color(0xFFB1B3B5))
                Row(Modifier.weight(1f).clickable(onClick = onSaved).testTag("home_saved").padding(horizontal = 8.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) { MapAsset(R.drawable.home_figma_coupon, 13.604.dp, 13.604.dp); Text(stringResource(R.string.home_saved_action), fontSize = 12.sp, color = MapInk); Text(savedCount.toString(), color = Color.White, fontSize = 10.sp, modifier = Modifier.background(Color(0xFFFF403E), CircleShape).padding(horizontal = 5.dp)) }
            }
        }
    }
}
