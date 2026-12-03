package com.example.milipercent.ui.social

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.milipercent.R
import com.example.milipercent.model.BenefitDistrict
import com.example.milipercent.ui.BenefitListItem
import com.example.milipercent.ui.MiliSpotUiState
import com.example.milipercent.ui.createBenefitListItems
import com.example.milipercent.ui.orderedCategories
import com.example.milipercent.ui.map.MapAsset
import com.example.milipercent.ui.map.MapGreen
import com.example.milipercent.ui.map.MapInk
import com.example.milipercent.ui.map.MapLocationHeader
import com.example.milipercent.ui.map.MapMuted
import com.example.milipercent.ui.map.MapPale
import com.example.milipercent.ui.map.MapSystemBars
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Figma 56:4918. Prototype merchant claims are replaced by the existing repository state. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FigmaBenefitCatalog(
    core: MiliSpotUiState,
    shared: SharedContentState,
    onOpen: (String) -> Unit,
    onFavorite: (String) -> Unit,
    onSearchText: (String) -> Unit,
    onSearch: () -> Unit,
    onClearSearch: () -> Unit,
    onCategory: (String) -> Unit,
    onDistrict: (BenefitDistrict) -> Unit,
    onPreset: (String) -> Unit,
    onCurrentLocation: () -> Unit,
    onMap: () -> Unit,
    onNotifications: () -> Unit,
    onAccount: () -> Unit,
    onRequestPhoto: (String) -> Unit,
) {
    MapSystemBars()
    var official by rememberSaveable { mutableStateOf(false) }
    var active by rememberSaveable { mutableStateOf(false) }
    var sort by rememberSaveable { mutableStateOf(CatalogSort.DISTANCE) }
    var sorting by rememberSaveable { mutableStateOf(false) }
    var regions by rememberSaveable { mutableStateOf(false) }
    var guidance by rememberSaveable { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val visible = remember(core.visibleBenefits, official, active, sort) { catalogItems(core.visibleBenefits, official, active, sort) }
    // Category counts use the SAME existing search scope, before category selection, not the entire DB.
    val scopeRows by produceState<List<BenefitListItem>?>(null, core.benefits, core.activeSearch,
        core.selectedDistrict, core.center, core.currentLocation, core.searchBounds) {
        value = null
        value = withContext(Dispatchers.Default) {
            createBenefitListItems(core.benefits, "전체", core.selectedDistrict, core.activeSearch,
                core.center, core.currentLocation, core.searchBounds)
        }
    }
    val counts = remember(scopeRows, official, active) {
        scopeRows?.let { catalogCategoryCounts(catalogItems(it, official, active)) }
    }
    fun submit() { keyboard?.hide(); onSearch() }
    val scopeLabel = when {
        core.activeSearch.isNotBlank() -> core.activeSearch
        core.selectedDistrict != BenefitDistrict.ALL -> core.selectedDistrict.displayName
        core.searchBounds != null -> "이 지역"
        else -> core.locationLabel
    }
    Column(Modifier.fillMaxSize().background(Color(0xFFF2FBF8)).testTag("figma_catalog")) {
        MapLocationHeader(core.locationLabel, shared.notifications.any { it.readAt == null }, { regions = true }, onNotifications, onAccount)
        // The original catalogue has no search field. Keep the existing search as one compact line.
        Row(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.fillMaxWidth().height(44.dp).clip(CircleShape).background(MapPale).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                MapAsset(R.drawable.map_figma_search, 13.848.dp, 13.83.dp)
                BasicTextField(core.searchText, onSearchText, Modifier.weight(1f).testTag("catalog_search"), singleLine = true,
                    textStyle = TextStyle(fontFamily = com.example.milipercent.ui.WantedSans, color = MapInk, fontSize = 13.sp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { submit() }),
                    decorationBox = { inner -> Box { if (core.searchText.isEmpty()) Text("지역이나 가게 검색", color = MapMuted, fontSize = 13.sp); inner() } })
                if (core.searchText.isNotBlank()) TextButton(onClick = { submit() }, modifier = Modifier.testTag("catalog_submit")) { Text("검색", color = MapGreen, fontSize = 12.sp) }
            }
        }
        LazyRow(Modifier.fillMaxWidth().height(45.dp).background(Color.White).testTag("catalog_categories"), contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            items(orderedCategories(core.benefits)) { category ->
                val selected = category == core.selectedCategory
                Box(Modifier.width(IntrinsicSize.Max).height(45.dp).clickable { if (!selected) onCategory(category) }.testTag("catalog_category_$category")) {
                    Row(Modifier.align(Alignment.Center).padding(bottom = 3.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(category, fontSize = 14.sp, color = if (selected) MapInk else MapMuted, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                        Text(if (counts == null || core.isLoading) "…" else (counts[category] ?: 0).toString(), color = MapGreen, fontSize = 11.sp)
                    }
                    if (selected) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp).background(MapInk))
                }
            }
        }
        LazyRow(Modifier.fillMaxWidth().height(47.dp).background(Color.White), contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
            item { CatalogFilter(sort.label, true, true, { sorting = true }, "catalog_sort") }
            item { CatalogFilter("나라사랑가게", official, false, { official = !official }, "catalog_official") }
            item { CatalogFilter("이용 가능", active, false, { active = !active }, "catalog_active") }
            if (official || active) item { TextButton(onClick = { official = false; active = false }) { Text("초기화", color = MapMuted, fontSize = 12.sp) } }
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth().testTag("benefit_catalog"), contentPadding = PaddingValues(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFFFFF5ED)).padding(horizontal = 12.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    MapAsset(R.drawable.catalog_figma_notice, 16.327.dp, 12.431.dp)
                    Text("혜택 이용 전, 매장에 대상·조건을 한 번 더 확인해 주세요.", color = Color(0xFFB07C4F), fontSize = 12.sp, lineHeight = 18.sp, modifier = Modifier.weight(1f))
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (core.isLoading) "$scopeLabel 혜택 불러오는 중" else "$scopeLabel 군인 혜택 ${visible.size}곳", fontSize = 17.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold, color = MapInk, modifier = Modifier.weight(1f))
                    TextButton(onClick = { guidance = true }, modifier = Modifier.testTag("catalog_guidance")) {
                        MapAsset(R.drawable.catalog_figma_info, 13.02.dp, 18.84.dp)
                        Text("이용 안내", fontSize = 11.sp, color = MapGreen, modifier = Modifier.padding(start = 3.dp))
                    }
                }
            }
            if (core.isLoading && visible.isEmpty()) item { Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(24.dp), color = MapGreen) } }
            else if (visible.isEmpty()) item {
                Column(Modifier.padding(horizontal = 16.dp).fillMaxWidth().background(Color.White, RoundedCornerShape(12.dp)).padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("이 조건의 혜택이 아직 없어요", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = MapInk)
                    Text("필터를 바꾸거나 지도에서 찾을 지역을 조정해 보세요.", color = MapMuted, fontSize = 12.sp)
                    Row { TextButton(onClick = { official = false; active = false; onClearSearch() }, modifier = Modifier.testTag("catalog_reset")) { Text("검색·필터 초기화", color = MapGreen) }; TextButton(onClick = onMap) { Text("지도에서 찾기", color = MapGreen) } }
                }
            }
            items(visible, key = { it.benefit.id }) { item ->
                Box(Modifier.padding(horizontal = 16.dp)) {
                    FigmaCatalogCard(item, item.benefit.id in core.favoriteIds, shared.summaries[item.benefit.id],
                        shared.photoUrls["business:${item.benefit.id}"], onRequestPhoto, { onOpen(item.benefit.id) }, { onFavorite(item.benefit.id) })
                }
            }
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.size(40.dp).background(MapPale, CircleShape), contentAlignment = Alignment.Center) { MapAsset(R.drawable.catalog_figma_pin, 16.dp, 20.dp) }
                    Text("다른 지역의 혜택도 살펴보세요", color = MapMuted, fontSize = 13.sp)
                    Row(Modifier.heightIn(min = 44.dp).clickable(onClick = onMap).testTag("catalog_map"), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("지도로 범위 조정하기", color = MapGreen, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        MapAsset(R.drawable.catalog_figma_arrow, 13.02.dp, 18.84.dp)
                    }
                }
            }
        }
    }
    if (sorting) ModalBottomSheet(onDismissRequest = { sorting = false }, containerColor = Color.White) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("정렬", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MapInk)
            CatalogSort.entries.forEach { option -> TextButton(onClick = { sort = option; sorting = false }, modifier = Modifier.fillMaxWidth().testTag("catalog_sort_${option.name}")) { Text(option.label, color = MapGreen) } }
        }
    }
    if (regions) ModalBottomSheet(onDismissRequest = { regions = false }, containerColor = Color.White) {
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 540.dp), contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item { Text("어디에서 혜택을 찾을까요?", fontSize = 20.sp, fontWeight = FontWeight.Bold) }
            item { TextButton(onClick = { onCurrentLocation(); regions = false }) { Text("현재 위치에서 찾기", color = MapGreen) } }
            item { LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(listOf("홍대", "성수", "잠실", "강남역", "파주", "인천")) { p -> TextButton(onClick = { onPreset(p); regions = false }) { Text(p, color = MapGreen) } } } }
            items(BenefitDistrict.entries) { district -> TextButton(onClick = { onDistrict(district); regions = false }, modifier = Modifier.fillMaxWidth()) { Text(district.displayName, color = MapGreen) } }
        }
    }
    if (guidance) AlertDialog(onDismissRequest = { guidance = false }, title = { Text("혜택 이용 안내") },
        text = { Text("출처와 최근 확인일은 상세 화면에서 볼 수 있어요. ‘이용 가능’은 등록된 상태를 뜻하며 현장 이용을 보장하지 않습니다. 대상·인증 방법·제외 품목과 혜택 유지 여부는 방문 전 매장에 확인해 주세요. 사진과 후기는 등록된 정보가 있을 때만 표시합니다.") },
        confirmButton = { TextButton(onClick = { guidance = false }) { Text("확인") } })
}

@Composable
private fun CatalogFilter(label: String, selected: Boolean, sort: Boolean, onClick: () -> Unit, tag: String) {
    Row(Modifier.heightIn(min = 40.dp).clip(CircleShape).background(if (sort) Color(0xFF181A1C) else if (selected) Color(0xFFE6FFF8) else Color(0xFFF1F3F5))
        .clickable(onClick = onClick).testTag(tag).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (sort) MapAsset(R.drawable.catalog_figma_sort, 13.02.dp, 18.84.dp)
        else if (selected) MapAsset(R.drawable.catalog_figma_check, 11.02.dp, 14.84.dp)
        Text(label, fontSize = 13.sp, color = if (sort) Color.White else if (selected) MapGreen else Color(0xFF4B4D4F), fontWeight = FontWeight.Medium)
        if (sort) MapAsset(R.drawable.catalog_figma_down, 11.02.dp, 14.84.dp)
        else if (selected) MapAsset(R.drawable.catalog_figma_close, 11.02.dp, 14.84.dp)
    }
}
