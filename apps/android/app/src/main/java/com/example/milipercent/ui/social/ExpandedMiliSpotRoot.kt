package com.example.milipercent.ui.social

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.milipercent.R
import com.example.milipercent.model.Benefit
import com.example.milipercent.model.BenefitStatus
import com.example.milipercent.model.LocalUser
import com.example.milipercent.ui.AccountScreen
import com.example.milipercent.ui.AdminScreen
import com.example.milipercent.ui.BenefitListItem
import com.example.milipercent.ui.Canvas
import com.example.milipercent.ui.MiliSpotUiState
import com.example.milipercent.ui.MiliSpotViewModel
import com.example.milipercent.ui.Muted
import com.example.milipercent.ui.Navy
import com.example.milipercent.ui.PrimaryBlue
import com.example.milipercent.ui.PrimaryDark
import com.example.milipercent.ui.map.openNaverMap
import com.example.milipercent.ui.map.FigmaMapScreen
import java.util.Locale
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

private enum class MainTab(val label: String, val icon: Int) {
    HOME("홈", R.drawable.ic_milispot_home),
    MAP("지도탐색", R.drawable.ic_milispot_explore),
    BENEFITS("혜택찾기", R.drawable.ic_milispot_benefits),
    SAVED("찜", R.drawable.ic_milispot_heart),
    ACCOUNT("마이밀리", R.drawable.ic_milispot_account),
}

/** UI routes do not own accounts or data. Both repositories retain their own identities. */
@Composable
fun ExpandedMiliSpotRoot(core: MiliSpotUiState, shared: SharedContentState, vm: MiliSpotViewModel, social: SocialViewModel, onCurrentLocation: () -> Unit) {
    var tabName by rememberSaveable { mutableStateOf(MainTab.MAP.name) }
    val tab = MainTab.valueOf(tabName)
    var page by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }
    var legacyMode by rememberSaveable { mutableStateOf(false) }
    var preferences by remember { mutableStateOf(false) }
    var privacy by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    val cloud = shared.user != null && !legacyMode
    val favorites = if (cloud) shared.favorites else if (legacyMode) core.favoriteIds else emptySet()
    val user = if (cloud) shared.user?.let { LocalUser(-1, it.email, it.displayName, false) } else if (legacyMode) core.user else null
    // This presentation identity is never passed to a local account/favorite repository.
    val shown = core.copy(user = user, favoriteIds = favorites)
    LaunchedEffect(shared.user?.id) { if (shared.user != null) legacyMode = false }
    val selected = selectedId?.let { id -> core.benefits.firstOrNull { it.id == id } }
    fun open(id: String) { selectedId = id; page = "detail"; vm.selectBenefit(id) }
    fun favorite(id: String) {
        when {
            cloud -> social.toggleFavorite(id)
            legacyMode && core.user != null -> vm.toggleFavorite(id)
            else -> { tabName = MainTab.ACCOUNT.name; page = null; social.showMessage("찜을 저장하려면 로그인해 주세요.") }
        }
    }
    fun goBack() {
        page = when (page) { "reviews", "write" -> if (selected != null) "detail" else null; "legacyAdmin" -> "legacy"; else -> null }
        if (page == null) vm.closeDetail()
    }
    BackHandler(enabled = page != null || tab != MainTab.MAP) { if (page != null) goBack() else tabName = MainTab.MAP.name }
    LaunchedEffect(core.transientMessage) { core.transientMessage?.let { snackbar.showSnackbar(it); vm.clearMessage() } }
    LaunchedEffect(shared.message) { shared.message?.let { snackbar.showSnackbar(it); social.clearMessage() } }
    Scaffold(
        containerColor = Canvas,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            if (page != null && (page != "detail" || selected == null)) {
                Row(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (page != null) IconButton(onClick = ::goBack, modifier = Modifier.size(48.dp).testTag("navigate_back")) { Icon(painterResource(R.drawable.ic_milispot_back), stringResource(R.string.navigate_back), Modifier.size(28.dp), tint = PrimaryDark) }
                    Column(Modifier.weight(1f)) {
                        Text(if (page == null) "MILISPOT" else when (page) { "detail" -> "혜택 상세"; "reviews" -> "전우들의 후기"; "write" -> "후기 작성"; "report" -> "혜택 제보"; "notifications" -> "알림"; "admin" -> "운영 관리"; "legacy", "legacyAdmin" -> "기기 계정 · 기존 데이터"; else -> "내 후기" }, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, color = PrimaryDark)
                        if (page == null) Text(core.locationLabel, color = Muted, fontSize = 10.sp)
                    }
                    TextButton(onClick = { page = "notifications" }) { Text("♧ 알림", color = Navy) }
                }
            }
        },
        bottomBar = {
            if (page == null) {
                Row(Modifier.fillMaxWidth().background(Color.White).navigationBarsPadding().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
                    MainTab.entries.forEach { item ->
                        val iconSize = when (item) {
                            MainTab.HOME -> 14.75.dp to 16.6042.dp
                            MainTab.SAVED -> 18.125.dp to 16.9792.dp
                            MainTab.BENEFITS -> 18.1042.dp to 18.0833.dp
                            else -> 18.0833.dp to 18.0833.dp
                        }
                        Column(Modifier.weight(1f).height(64.dp).selectable(tab == item, onClick = { tabName = item.name }).testTag("tab_${item.name.lowercase(Locale.ROOT)}").padding(top = 14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(painterResource(item.icon), null, Modifier.size(iconSize.first, iconSize.second), tint = if (tab == item) PrimaryDark else Color(0xFF7E8082))
                            Text(item.label, fontSize = 10.sp, fontWeight = if (tab == item) FontWeight.Medium else FontWeight.Normal, color = if (tab == item) PrimaryDark else Color(0xFF7E8082))
                        }
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (page) {
                "detail" -> if (selected != null) ExpandedBenefitDetail(selected, core, shared, social, selected.id in favorites, ::goBack, { favorite(selected.id) }, { page = "reviews" }, { page = "report" }) else MissingBenefit()
                "reviews" -> ReviewListScreen(selected, shared, social, onWrite = { review ->
                    if (shared.user == null) { page = null; tabName = MainTab.ACCOUNT.name; social.showMessage("후기를 쓰려면 서버 계정으로 로그인해 주세요.") }
                    else { editingId = review?.id; page = "write" }
                })
                "write" -> if (selected != null) ReviewWriteScreen(selected, (shared.reviews[selected.id].orEmpty() + shared.myReviews).firstOrNull { it.id == editingId }, shared, social) { page = "reviews" } else MissingBenefit()
                "myReviews" -> ReviewListScreen(null, shared, social, onWrite = { review -> selectedId = review?.businessId; editingId = review?.id; page = "write" }, mineOnly = true)
                "report" -> ReportScreen(shared, social)
                "notifications" -> NotificationScreen(shared, social)
                "admin" -> SharedAdminScreen(shared, social)
                "legacyAdmin" -> AdminScreen(core.user, core.adminBenefits, vm::saveAdmin, vm::endAdminBenefit, vm::deleteManualBenefit)
                "legacy" -> Column(Modifier.fillMaxSize()) {
                    Text("이전 버전의 계정·찜은 이 기기에 그대로 남아 있습니다. 서버 로그인과 별개이며 자동 이전하지 않습니다.", Modifier.padding(16.dp), fontSize = 12.sp, color = Muted)
                    if (core.user != null) {
                        Row { TextButton(onClick = { legacyMode = true; page = null; tabName = MainTab.SAVED.name }) { Text("이 기기 찜 보기") }; if (core.user.isAdmin) TextButton(onClick = { page = "legacyAdmin" }) { Text("기기 혜택 관리") } }
                        if (shared.user != null) TextButton(onClick = { social.importLegacyFavorites(core.favoriteIds) }, enabled = !shared.busy) { Text("내 서버 계정으로 찜 복사 · 원본 유지") }
                    }
                    AccountScreen(core.user, vm::register, vm::login, vm::logout, Modifier.weight(1f))
                }
                else -> when (tab) {
                    MainTab.MAP -> FigmaMapScreen(shown,
                        onSearchTextChanged = vm::updateSearchText, onSearch = vm::submitSearch, onClearSearch = vm::clearSearch,
                        onPresetSelected = vm::selectPreset, onCategorySelected = vm::selectCategory, onDistrictSelected = vm::selectDistrict,
                        onBenefitSelected = ::open, onMapBenefitSelected = vm::selectMapBenefit, onMapCameraIdle = vm::onMapCameraIdle,
                        onCameraRequestApplied = vm::markCameraRequestApplied, onSearchInMapBounds = vm::searchInCurrentMapBounds,
                        onFavorite = ::favorite, onRefresh = { vm.refresh(); social.refresh() }, onCurrentLocation = onCurrentLocation,
                        onNotifications = { page = "notifications" }, onAccount = { tabName = MainTab.ACCOUNT.name },
                        unreadNotifications = shared.notifications.any { it.readAt == null }, photoUrls = shared.photoUrls, onRequestPhoto = social::requestBusinessPhoto)
                    MainTab.HOME -> FigmaHomeScreen(shown, shared, favorites, ::open, ::favorite,
                        onSearch = { vm.submitSearch(); tabName = MainTab.BENEFITS.name }, onSearchText = vm::updateSearchText,
                        onCategory = { vm.selectCategory(it); tabName = MainTab.BENEFITS.name }, onMap = { tabName = MainTab.MAP.name }, onSettings = { preferences = true },
                        onSaved = { tabName = MainTab.SAVED.name }, onCatalog = { tabName = MainTab.BENEFITS.name }, onNotifications = { page = "notifications" },
                        onAccount = { tabName = MainTab.ACCOUNT.name }, onPreset = vm::selectPreset, onRequestPhoto = social::requestBusinessPhoto)
                    MainTab.BENEFITS -> FigmaBenefitCatalog(shown, shared, ::open, ::favorite,
                        onSearchText = vm::updateSearchText, onSearch = vm::submitSearch, onClearSearch = vm::clearSearch,
                        onCategory = vm::selectCategory, onDistrict = vm::selectDistrict, onPreset = vm::selectPreset,
                        onCurrentLocation = onCurrentLocation, onMap = { tabName = MainTab.MAP.name },
                        onNotifications = { page = "notifications" }, onAccount = { tabName = MainTab.ACCOUNT.name },
                        onRequestPhoto = social::requestBusinessPhoto)
                    MainTab.SAVED -> {
                        val saved = remember(cloud, legacyMode, core.benefits, favorites, core.currentLocation, core.center, core.savedBenefits) {
                            if (cloud) cloudSavedItems(core.benefits, favorites, core.currentLocation ?: core.center) else if (legacyMode) core.savedBenefits else emptyList()
                        }
                        val unavailable = remember(cloud, favorites, core.benefits) { if (cloud) (favorites - core.benefits.map { it.id }.toSet()).size else 0 }
                        FigmaSavedScreen(shown, saved, user != null, legacyMode, user?.isAdmin == true,
                            core.isLoading || shared.busy, unavailable, shared.notifications.any { it.readAt == null },
                            onOpen = ::open, onRemove = ::favorite, onLogin = { tabName = MainTab.ACCOUNT.name },
                            onMap = { tabName = MainTab.MAP.name }, onReport = { page = "report" },
                            onAdmin = { if (cloud && shared.user?.isAdmin == true) page = "admin" else if (legacyMode && core.user?.isAdmin == true) page = "legacyAdmin" },
                            onNotifications = { page = "notifications" }, onPreset = vm::selectPreset, onCurrentLocation = onCurrentLocation)
                    }
                    MainTab.ACCOUNT -> FigmaAccountScreen(core, shared,
                        onLogin = { email, password -> social.login(email, password) },
                        onRegister = { email, name, password, type -> social.register(email, name, password, type) },
                        onLogout = { social.logout() }, onRefresh = { social.refresh() }, onLegacy = { page = "legacy" },
                        onSaved = { legacyMode = false; tabName = MainTab.SAVED.name },
                        onMyReviews = { selectedId = null; page = "myReviews" }, onReports = { page = "report" },
                        onSettings = { preferences = true }, onAdmin = { if (shared.user?.isAdmin == true) page = "admin" },
                        onNotifications = { page = "notifications" })
                }
            }
            if (shared.busy) CircularProgressIndicator(Modifier.align(Alignment.TopCenter).padding(top = 4.dp).size(20.dp), color = PrimaryDark, strokeWidth = 2.dp)
        }
    }
    if (preferences) PreferencesDialog(shared, social) { preferences = false }
    if (privacy) AlertDialog(onDismissRequest = { privacy = false }, title = { Text("개인정보 안내") }, text = { Text("공유 계정과 게시물은 연결된 서버에 저장됩니다. 위치는 서버로 전송하지 않으며 지도 탐색에만 사용합니다.") }, confirmButton = { TextButton(onClick = { privacy = false }) { Text("확인") } })
}

@Composable private fun MissingBenefit() { Text("혜택을 다시 선택해 주세요.", Modifier.padding(24.dp), color = Muted) }

@Composable private fun SearchBox(value: String, onValue: (String) -> Unit, onSearch: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedTextField(value, onValue, Modifier.weight(1f), singleLine = true, placeholder = { Text("지역·업소·혜택 검색", fontSize = 12.sp) }, shape = RoundedCornerShape(50.dp))
        TextButton(onClick = onSearch) { Text("검색", color = PrimaryDark, fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun BenefitCatalog(core: MiliSpotUiState, shared: SharedContentState, social: SocialViewModel, list: List<BenefitListItem>, title: String, onOpen: (String) -> Unit, onFavorite: (String) -> Unit, onSearchText: ((String) -> Unit)? = null, onSearch: (() -> Unit)? = null, onCategory: ((String) -> Unit)? = null) {
    LazyColumn(Modifier.fillMaxSize().testTag("benefit_catalog"), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text(title, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold) }
        if (onSearchText != null && onSearch != null) item { SearchBox(core.searchText, onSearchText, onSearch) }
        if (onCategory != null) item { LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(listOf("전체", "음식", "카페", "미용·뷰티", "병원", "문화·여가", "숙박", "기타")) { c -> Pill(c, core.selectedCategory == c) { onCategory(c) } } } }
        item { Text("${list.size}곳 · 좌표가 없는 혜택도 목록에서 확인할 수 있어요", color = Muted, fontSize = 11.sp) }
        if (list.isEmpty()) item { SectionCard { Text("아직 보여드릴 혜택이 없어요", fontWeight = FontWeight.Bold); Text("검색 지역·카테고리를 바꾸거나 마음에 드는 혜택에 ♡를 눌러보세요.", color = Muted, fontSize = 12.sp) } }
        items(list, key = { it.benefit.id }) { item ->
            val b = item.benefit
            SectionCard(Modifier.clickable { onOpen(b.id) }) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    BenefitPhoto(b, shared, social, Modifier.size(80.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) { Text(b.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis); Text("${b.category} · ${b.district.orEmpty()}", color = Muted, fontSize = 11.sp); ReviewBadge(shared.summaries[b.id]); item.distanceKm?.let { Text(String.format(Locale.KOREA, "%.1f km", it), fontSize = 10.sp, color = Muted) } }
                    TextButton(onClick = { onFavorite(b.id) }) { Text(if (b.id in core.favoriteIds) "♥" else "♡", color = PrimaryDark, fontSize = 24.sp) }
                }
                Text(benefitLabel(b), fontWeight = FontWeight.Bold, color = PrimaryDark, maxLines = 3, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) { Pill(if (b.status == BenefitStatus.ACTIVE) "이용 가능" else if (b.status == BenefitStatus.ENDED) "종료" else "확인 필요"); Pill(b.eligibleTarget?.take(14) ?: "대상 확인 필요") }
            }
        }
    }
}

@Composable private fun BenefitPhoto(b: Benefit, state: SharedContentState, vm: SocialViewModel, modifier: Modifier) {
    LaunchedEffect(b.id) { vm.requestBusinessPhoto(b.id) }
    StoreImage(b.category, state.photoUrls["business:${b.id}"], modifier)
}

@Composable private fun ReviewBadge(summary: com.example.milipercent.data.social.ReviewSummary?) { Text(if (summary == null || summary.count == 0) "후기 정보 확인하기" else String.format(Locale.KOREA, "★ %.1f · 후기 %d", summary.average, summary.count), fontSize = 10.sp, color = Muted) }

@Composable
private fun ExpandedBenefitDetail(b: Benefit, core: MiliSpotUiState, shared: SharedContentState, social: SocialViewModel, favorite: Boolean, onBack: () -> Unit, onFavorite: () -> Unit, onReviews: () -> Unit, onReport: () -> Unit) {
    val context = LocalContext.current
    LaunchedEffect(b.id) { social.loadReviews(b.id) }
    val point = remember(b) { if (detailHasCoordinates(b)) com.example.milipercent.model.GeoPoint(requireNotNull(b.latitude), requireNotNull(b.longitude)) else null }
    val mapItem = remember(b) { if (point != null) com.example.milipercent.ui.map.BenefitMapItem(b.id, b.name, b.category, point.latitude, point.longitude) else null }
    val preview: (@Composable (Modifier) -> Unit)? = if (point != null && mapItem != null && com.example.milipercent.BuildConfig.NAVER_MAP_NCP_KEY_ID.isNotBlank()) {
        { modifier -> com.example.milipercent.ui.BenefitMap(listOf(mapItem), point, null, 0L, { context.openNaverMap(b) }, modifier = modifier) }
    } else null
    fun openMap() { if (!context.openNaverMap(b)) social.showMessage("네이버 지도를 열 수 없습니다.") }
    FigmaBenefitDetail(b, shared, favorite, if (point != null) core.currentLocation?.let { com.example.milipercent.ui.distanceKm(it, b) } else null,
        onBack = onBack, onFavorite = onFavorite,
        onCall = { val phone = b.phone?.filter { it.isDigit() || it == '+' }; if (!phone.isNullOrBlank()) runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", phone, null))) }.onFailure { social.showMessage("전화 앱을 열 수 없습니다.") } },
        onMap = ::openMap,
        onShare = { runCatching { context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, listOf(b.name, b.address, benefitLabel(b)).filter { it.isNotBlank() }.joinToString("\n")) }, "혜택 공유")) }.onFailure { social.showMessage("공유 화면을 열 수 없습니다.") } },
        onReviews = onReviews, onReport = onReport, onRequestPhoto = social::requestBusinessPhoto,
        onRequestReviewPhoto = social::requestReviewPhoto, mapPreview = preview,
        photoUploader = { BusinessPhotoUploader(b.id, shared, social) })
}

@Composable
private fun SharedAdminScreen(state: SharedContentState, vm: SocialViewModel) {
    if (state.user?.isAdmin != true) { Text("서버 운영팀 권한이 필요합니다. 기기 관리자와는 별개입니다.", Modifier.padding(24.dp), color = Muted); return }
    var note by rememberSaveable { mutableStateOf("") }
    var editing by remember { mutableStateOf<com.example.milipercent.data.social.ManagedBusiness?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var editorSession by remember { mutableStateOf(0) }
    var deleting by remember { mutableStateOf<String?>(null) }
    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Text("운영 검수함", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold); Text("검수 완료는 배포 승인이나 공식 데이터 자동 변경이 아닙니다.", fontSize = 12.sp, color = Muted); TextButton(onClick = vm::refresh, enabled = !state.busy) { Text("새로고침") }; OutlinedTextField(note, { note = it }, label = { Text("처리 메모 · 사용자에게 전달") }) }
        item { MintButton("공유 혜택 직접 등록", enabled = !state.busy) { editing = null; editorSession++; showEditor = true } }
        if (showEditor) item { SectionCard { androidx.compose.runtime.key(editorSession) { ManagedBusinessEditor(editing, state, vm) { showEditor = false } } } }
        items(state.managed, key = { "managed:${it.id}" }) { row -> SectionCard { Text(row.name, fontWeight = FontWeight.Bold); Text(row.description, fontSize = 12.sp); Row { TextButton(onClick = { editing = row; editorSession++; showEditor = true }) { Text("수정 · 종료") }; TextButton(onClick = { deleting = row.id }, enabled = !state.busy) { Text("삭제") } }; BusinessPhotoUploader(row.id, state, vm) } }
        item { Text("혜택 제보 ${state.reportQueue.size}건", fontWeight = FontWeight.Bold) }
        items(state.reportQueue, key = { it.id }) { report -> SectionCard {
            Text(report.businessName, fontWeight = FontWeight.Bold); Pill(reportStatus(report.status)); Text(report.description, fontSize = 12.sp)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(listOf("IN_REVIEW", "NEEDS_INFO", "APPROVED_FOR_RELEASE", "REJECTED")) { status -> Pill(reportStatus(status), onClick = { if (!state.busy) vm.moderateReport(report.id, status, note) }) } }
        } }
        item { Text("후기 신고 ${state.flags.size}건", fontWeight = FontWeight.Bold) }
        items(state.flags) { flag -> val id = flag["review_id"]?.jsonPrimitive?.contentOrNull; SectionCard { Text(flag["reason"]?.jsonPrimitive?.contentOrNull.orEmpty()); Text(id.orEmpty(), fontSize = 10.sp, color = Muted); Row { TextButton(onClick = { id?.let { vm.moderateReview(it, true) } }, enabled = !state.busy) { Text("후기 숨김") }; TextButton(onClick = { id?.let { vm.moderateReview(it, false) } }, enabled = !state.busy) { Text("숨김 해제") } } } }
    }
    if (deleting != null) AlertDialog(onDismissRequest = { deleting = null }, title = { Text("공유 혜택을 삭제할까요?") }, text = { Text("후기나 찜이 있는 혜택은 삭제가 제한됩니다. 종료 처리로 보존하는 것을 권장합니다.") }, confirmButton = { TextButton(onClick = { deleting?.let(vm::deleteManaged); deleting = null }, enabled = !state.busy) { Text("삭제") } }, dismissButton = { TextButton(onClick = { deleting = null }) { Text("취소") } })
}
