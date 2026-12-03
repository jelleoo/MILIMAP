package com.example.milipercent.ui.map

import androidx.activity.compose.LocalActivity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.milipercent.R
import com.example.milipercent.model.BenefitDistrict
import com.example.milipercent.model.GeoBounds
import com.example.milipercent.model.GeoPoint
import com.example.milipercent.ui.BenefitMap
import com.example.milipercent.ui.MiliSpotUiState
import com.example.milipercent.ui.destinationCenters
import com.example.milipercent.ui.orderedCategories

internal val MapInk = Color(0xFF14172B)
internal val MapGreen = Color(0xFF006B5D)
internal val MapMuted = Color(0xFF7E8082)
internal val MapPale = Color(0xFFF1F3F5)

/** Presentation around the existing map/camera state; never owns location or repository data. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FigmaMapScreen(
    state: MiliSpotUiState,
    onSearchTextChanged: (String) -> Unit,
    onSearch: () -> Unit,
    onClearSearch: () -> Unit,
    onPresetSelected: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onDistrictSelected: (BenefitDistrict) -> Unit,
    onBenefitSelected: (String) -> Unit,
    onMapBenefitSelected: (String?) -> Unit,
    onMapCameraIdle: (GeoPoint, GeoBounds, Boolean, Double) -> Unit,
    onCameraRequestApplied: (Long) -> Unit,
    onSearchInMapBounds: () -> Unit,
    onFavorite: (String) -> Unit,
    onRefresh: () -> Unit,
    onCurrentLocation: () -> Unit,
    onNotifications: () -> Unit,
    onAccount: () -> Unit,
    unreadNotifications: Boolean = false,
    photoUrls: Map<String, String> = emptyMap(),
    onRequestPhoto: (String) -> Unit = {},
) {
    MapSystemBars()
    var regions by rememberSaveable { mutableStateOf(false) }
    var list by rememberSaveable { mutableStateOf(false) }
    var official by rememberSaveable { mutableStateOf(false) }
    var discountFirst by rememberSaveable { mutableStateOf(false) }
    var previewHeight by remember { mutableIntStateOf(304) }
    val density = LocalDensity.current.density
    val keyboard = LocalSoftwareKeyboardController.current
    val items = remember(state.visibleBenefits, official, discountFirst) {
        mapPresentationItems(state.visibleBenefits, official, discountFirst)
    }
    val mapItems = remember(items, state.showMapMarkers) {
        if (state.showMapMarkers) items.mapNotNull { it.benefit.toMapItemOrNull() } else emptyList()
    }
    val preview = items.firstOrNull { it.benefit.id == state.selectedMapBenefitId }
    val selectedId = preview?.benefit?.id?.takeIf { id -> mapItems.any { it.id == id } }
    BackHandler(enabled = preview != null && !regions && !list) { onMapBenefitSelected(null) }
    fun submit() { keyboard?.hide(); onSearch() }

    Column(Modifier.fillMaxSize().testTag("figma_map")) {
        MapLocationHeader(state.locationLabel, unreadNotifications, { regions = true }, onNotifications, onAccount)
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().testTag("map_slot")) {
            val compact = maxHeight < 420.dp
            BenefitMap(
                benefits = mapItems, center = state.center, currentLocation = state.currentLocation,
                cameraRequestId = state.cameraRequestId, cameraTarget = state.cameraTarget,
                appliedCameraRequestId = state.appliedCameraRequestId, lastCameraSnapshot = state.lastCameraSnapshot,
                selectedBenefitId = selectedId, onSelect = onMapBenefitSelected,
                onMapBlankClick = { onMapBenefitSelected(null) }, onCameraRequestApplied = onCameraRequestApplied,
                onCameraIdle = onMapCameraIdle, figmaMarkers = true,
                bottomOverlayHeightDp = if (preview != null) previewHeight + 8 else 0, modifier = Modifier.fillMaxSize(),
            )
            Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xFFF2FBF8), Color.Transparent))).padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth().shadow(6.dp, CircleShape).background(Color.White, CircleShape).height(48.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MapAsset(R.drawable.map_figma_search, 13.848.dp, 13.83.dp)
                    BasicTextField(
                        value = state.searchText, onValueChange = onSearchTextChanged,
                        modifier = Modifier.weight(1f).testTag("benefit_search"), singleLine = true,
                        textStyle = TextStyle(fontFamily = com.example.milipercent.ui.WantedSans, color = Color(0xFF181A1C), fontSize = 13.sp, fontWeight = FontWeight.Medium),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { submit() }),
                        decorationBox = { inner -> Box { if (state.searchText.isEmpty()) Text("지역이나 가게 검색", color = MapMuted, fontSize = 13.sp); inner() } },
                    )
                    if (state.searchText.isNotEmpty()) {
                        Text("검색", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MapGreen, modifier = Modifier.clip(CircleShape).clickable { submit() }.padding(vertical = 10.dp, horizontal = 2.dp))
                    }
                }
                LazyRow(Modifier.fillMaxWidth().testTag("category_filter"), contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item { MapFilterChip("전체", state.selectedCategory == "전체", { onCategorySelected("전체"); official = false }) }
                    item { MapFilterChip("나라사랑가게", official, { official = !official; onMapBenefitSelected(null) }, R.drawable.map_figma_check) }
                    items(orderedCategories(state.benefits).filter { it != "전체" }) { category ->
                        val icon = when (category) { "음식" -> R.drawable.map_figma_food; "문화·여가" -> R.drawable.map_figma_culture; "숙박" -> R.drawable.map_figma_lodging; else -> null }
                        MapFilterChip(category, state.selectedCategory == category, { onCategorySelected(category) }, icon)
                    }
                    item { MapFilterChip(if (discountFirst) "할인율순" else "거리순", discountFirst, { discountFirst = !discountFirst }) }
                }
            }
            if (state.isSearchInMapBoundsAvailable) {
                Row(Modifier.align(Alignment.TopCenter).padding(top = 112.dp).shadow(6.dp, CircleShape).background(Color.White, CircleShape).clip(CircleShape).clickable(onClick = onSearchInMapBounds).testTag("search_in_map_bounds").padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MapAsset(R.drawable.map_figma_refresh, 13.02.dp, 18.84.dp)
                    Text("이 지역 재검색", fontSize = 11.sp, color = Color(0xFF181A1C), fontWeight = FontWeight.Medium)
                }
            }
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 8.dp).onSizeChanged { previewHeight = (it.height / density).toInt() }, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.align(Alignment.End), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.size(48.dp).shadow(4.dp, CircleShape).background(Color.White, CircleShape).clip(CircleShape).clickable(onClick = onCurrentLocation).testTag("current_location"), contentAlignment = Alignment.Center) {
                        if (state.isLocationFocusPending) CircularProgressIndicator(Modifier.size(18.dp), color = MapGreen, strokeWidth = 2.dp)
                        else MapAsset(R.drawable.map_figma_target, 14.855.dp, 14.855.dp, "현재 위치로 이동")
                    }
                    Box(Modifier.height(40.dp).widthIn(min = 64.dp).shadow(3.dp, CircleShape).background(Color.White, CircleShape).clip(CircleShape).clickable { list = true }.testTag("toggle_sheet").padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                        Text("목록", color = MapInk, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
                if (preview != null && compact) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White).clickable { onBenefitSelected(preview.benefit.id) }.testTag("benefit_card_${preview.benefit.id}").padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(preview.benefit.name, color = MapInk, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text("상세정보 ›", color = MapGreen, fontSize = 11.sp)
                }
                else if (preview != null) FigmaMapBenefitCard(preview, preview.benefit.id in state.favoriteIds, photoUrls["business:${preview.benefit.id}"], onRequestPhoto, { onFavorite(preview.benefit.id) }, { onBenefitSelected(preview.benefit.id) })
            }
            if (state.isRefreshing) CircularProgressIndicator(Modifier.align(Alignment.TopCenter).padding(top = 120.dp).size(18.dp), color = MapGreen, strokeWidth = 2.dp)
        }
    }
    if (regions) ModalBottomSheet(onDismissRequest = { regions = false }, containerColor = Color.White) {
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 570.dp).testTag("district_filter"), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            item { Text("어디에서 혜택을 찾을까요?", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = MapInk) }
            item { Text("지역 검색은 등록 주소와 해당 지역 중심 주변을 함께 찾습니다. 현재 위치 버튼은 기기의 위치로 돌아갑니다.", fontSize = 12.sp, lineHeight = 18.sp, color = MapMuted) }
            item { TextButton(onClick = { onCurrentLocation(); regions = false }) { Text("현재 위치에서 찾기") } }
            item { Text("자주 찾는 지역", fontWeight = FontWeight.Bold) }
            item { LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) { items(listOf("홍대", "성수", "잠실", "강남역", "신촌", "파주", "인천")) { label -> MapFilterChip(label, state.activeSearch == label, { onPresetSelected(label); regions = false }) } } }
            item { Text("서울 지역 필터", fontWeight = FontWeight.Bold) }
            items(BenefitDistrict.entries.chunked(3)) { row -> Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { row.forEach { district -> Box(Modifier.weight(1f)) { MapFilterChip(district.displayName, state.selectedDistrict == district, { onDistrictSelected(district); regions = false }) } } } }
            item { TextButton(onClick = { onRefresh(); regions = false }) { Text(if (state.refreshFailed) "혜택 정보 다시 불러오기" else "혜택 정보 새로고침") } }
            if (state.searchText.isNotBlank() || state.activeSearch.isNotBlank()) item { TextButton(onClick = { onClearSearch(); regions = false }) { Text("검색 지우기") } }
        }
    }
    if (list) ModalBottomSheet(onDismissRequest = { list = false }, containerColor = Color.White) {
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 640.dp), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item { Text("이 지역 혜택 ${items.size}곳", color = MapInk, fontSize = 22.sp, fontWeight = FontWeight.Bold) }
            item { Text("좌표가 확인되지 않은 업소도 목록에서 확인할 수 있어요. 지도는 한 번에 최대 300개 마커를 표시합니다.", color = MapMuted, fontSize = 12.sp) }
            item { Text("전체 등록 ${state.benefits.size}곳 중 현재 검색 범위의 결과입니다. 지도를 넓힌 뒤 ‘이 지역 재검색’을 누르면 범위를 다시 찾습니다.", color = MapMuted, fontSize = 12.sp) }
            if (items.isEmpty()) item {
                Text("이 조건의 등록 혜택이 없어요", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = MapInk)
                Row { TextButton(onClick = { onDistrictSelected(BenefitDistrict.ALL); onCategorySelected("전체"); official = false; onClearSearch(); list = false }) { Text("필터 초기화") }; TextButton(onClick = { list = false; regions = true }) { Text("지역 선택") } }
            }
            items(items, key = { it.benefit.id }) { item ->
                FigmaMapBenefitCard(item, item.benefit.id in state.favoriteIds, photoUrls["business:${item.benefit.id}"], onRequestPhoto, { onFavorite(item.benefit.id) }, { list = false; onBenefitSelected(item.benefit.id) })
            }
        }
    }
}

@Composable
internal fun MapLocationHeader(label: String, unread: Boolean, onRegion: () -> Unit, onNotifications: () -> Unit, onAccount: () -> Unit, showAccount: Boolean = true) {
    Row(Modifier.fillMaxWidth().height(56.dp).background(Color.White).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.clip(CircleShape).background(MapPale).clickable(onClick = onRegion).testTag("toggle_filters").padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                MapAsset(R.drawable.map_figma_location, 14.592.dp, 14.609.dp)
                Text(label, color = Color(0xFF181A1C), fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 166.dp))
                MapAsset(R.drawable.map_figma_down, 13.02.dp, 18.84.dp)
            }
        }
        Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onNotifications).testTag("map_notifications"), contentAlignment = Alignment.Center) {
            MapAsset(R.drawable.map_figma_bell, 14.75.dp, 18.313.dp, "알림")
            if (unread) Box(Modifier.align(Alignment.TopEnd).padding(9.dp).size(5.dp).background(Color(0xFFFF403E), CircleShape))
        }
        if (showAccount) Box(Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onAccount), contentAlignment = Alignment.Center) {
            Box(Modifier.size(32.dp).background(MapPale, CircleShape), contentAlignment = Alignment.Center) { Icon(painterResource(R.drawable.ic_milispot_account), "내 계정", Modifier.size(18.0833.dp), tint = MapMuted) }
        }
    }
}

@Composable
internal fun MapAsset(resource: Int, width: Dp, height: Dp, description: String? = null) {
    Image(painterResource(resource), description, Modifier.size(width, height))
}

@Composable
private fun MapFilterChip(label: String, selected: Boolean, onClick: () -> Unit, resource: Int? = null) {
    val dark = selected && label == "전체"
    Row(Modifier.height(31.dp).clip(CircleShape).background(if (dark) MapInk else if (selected) Color(0xFFBFE8DE) else Color.White.copy(alpha = .96f)).clickable(onClick = onClick).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (resource != null) {
            val size = when (resource) { R.drawable.map_figma_check -> 9.508.dp to 7.015.dp; R.drawable.map_figma_food -> 9.375.dp to 12.5.dp; R.drawable.map_figma_lodging -> 13.75.dp to 9.375.dp; else -> 10.dp to 11.25.dp }
            MapAsset(resource, size.first, size.second)
        }
        Text(label, color = if (dark) Color.White else Color(0xFF181A1C), fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Suppress("DEPRECATION")
@Composable
internal fun MapSystemBars() {
    val activity = LocalActivity.current
    val view = LocalView.current
    DisposableEffect(activity, view) {
        val window = activity?.window
        val oldStatus = window?.statusBarColor
        val oldNav = window?.navigationBarColor
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val oldLightStatus = controller?.isAppearanceLightStatusBars
        val oldLightNav = controller?.isAppearanceLightNavigationBars
        window?.statusBarColor = android.graphics.Color.WHITE
        window?.navigationBarColor = android.graphics.Color.WHITE
        controller?.isAppearanceLightStatusBars = true
        controller?.isAppearanceLightNavigationBars = true
        onDispose {
            if (oldStatus != null) window.statusBarColor = oldStatus
            if (oldNav != null) window.navigationBarColor = oldNav
            if (oldLightStatus != null) controller.isAppearanceLightStatusBars = oldLightStatus
            if (oldLightNav != null) controller.isAppearanceLightNavigationBars = oldLightNav
        }
    }
}
