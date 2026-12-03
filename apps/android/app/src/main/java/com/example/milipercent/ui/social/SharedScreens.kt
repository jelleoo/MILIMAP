package com.example.milipercent.ui.social

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.milipercent.data.social.PhotoPreparation
import com.example.milipercent.data.social.ReportDraft
import com.example.milipercent.data.social.ReviewDraft
import com.example.milipercent.data.social.SharedReview
import com.example.milipercent.data.social.SocialValidation
import com.example.milipercent.model.Benefit
import com.example.milipercent.ui.Muted
import com.example.milipercent.ui.Navy
import com.example.milipercent.ui.PrimaryDark
import com.example.milipercent.ui.PrimarySoft
import kotlinx.coroutines.launch
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.jsonArray


@Composable
internal fun ReviewListScreen(benefit: Benefit?, state: SharedContentState, vm: SocialViewModel, onWrite: (SharedReview?) -> Unit, mineOnly: Boolean = false) {
    val reviews = if (mineOnly) state.myReviews else state.reviews[benefit?.id].orEmpty()
    var flagId by remember { mutableStateOf<String?>(null) }
    var reason by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<SharedReview?>(null) }
    LaunchedEffect(benefit?.id) { benefit?.let { vm.loadReviews(it.id) } }
    LazyColumn(Modifier.fillMaxSize().testTag("review_list"), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            SectionCard {
                Text(benefit?.name ?: "내가 쓴 후기", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                val summary = state.summaries[benefit?.id]
                Text(if (summary == null) "후기 정보를 확인해 보세요" else "★ ${summary.average}  ·  후기 ${summary.count}개", color = PrimaryDark, fontSize = 19.sp)
                if (benefit != null) MintButton("나도 후기 남기기", enabled = !state.busy) { onWrite(reviews.firstOrNull { it.userId == state.user?.id }) }
                TextButton(onClick = { if (benefit != null) vm.loadReviews(benefit.id) else vm.refresh() }, enabled = !state.busy) { Text("후기 새로고침") }
            }
        }
        if (reviews.isEmpty()) item { Text(if (state.busy) "후기를 확인하고 있어요…" else "저장된 후기가 없습니다. 연결 상태를 확인하거나 첫 후기를 남겨주세요.", color = Muted, modifier = Modifier.padding(12.dp)) }
        items(reviews, key = SharedReview::id) { review ->
            SectionCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) { Text(review.displayName, fontWeight = FontWeight.Bold); Text("★".repeat(review.rating), color = Color(0xFFFFB300)) }
                Text(review.content, fontSize = 14.sp)
                if (review.photos.isNotEmpty()) LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(review.photos, key = { it.id }) { photo ->
                        LaunchedEffect(photo.path) { vm.requestReviewPhoto(photo.path) }
                        StoreImage("기타", state.photoUrls[photo.path], Modifier.size(100.dp))
                    }
                }
                Text("방문일 ${review.visitedOn} · ${review.usedBenefit}", color = Muted, fontSize = 11.sp)
                Row {
                    if (review.userId == state.user?.id) {
                        if (review.status == "PUBLISHED") TextButton(onClick = { onWrite(review) }) { Text("수정") } else Pill("운영팀 숨김 처리")
                        TextButton(onClick = { deleting = review }, enabled = !state.busy) { Text("삭제") }
                    } else TextButton(onClick = { flagId = review.id }) { Text("신고") }
                }
            }
        }
    }
    if (flagId != null) AlertDialog(onDismissRequest = { flagId = null }, title = { Text("후기 신고") }, text = { OutlinedTextField(reason, { reason = it }, label = { Text("신고 사유 (5자 이상)") }) }, confirmButton = { TextButton(onClick = { vm.flagReview(flagId!!, reason); flagId = null; reason = "" }, enabled = !state.busy) { Text("신고 보내기") } }, dismissButton = { TextButton(onClick = { flagId = null }) { Text("취소") } })
    if (deleting != null) AlertDialog(onDismissRequest = { deleting = null }, title = { Text("후기를 삭제할까요?") }, text = { Text("후기와 첨부 사진을 삭제합니다. 되돌릴 수 없습니다.") }, confirmButton = { TextButton(onClick = { deleting?.let(vm::deleteReview); deleting = null }, enabled = !state.busy) { Text("삭제") } }, dismissButton = { TextButton(onClick = { deleting = null }) { Text("취소") } })
}

@Composable
internal fun ReviewWriteScreen(benefit: Benefit, editing: SharedReview?, state: SharedContentState, vm: SocialViewModel, onSaved: () -> Unit = {}) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var rating by rememberSaveable(benefit.id, editing?.id) { mutableStateOf(editing?.rating ?: 0) }
    var content by rememberSaveable(benefit.id, editing?.id) { mutableStateOf(editing?.content.orEmpty()) }
    var visited by rememberSaveable(benefit.id, editing?.id) { mutableStateOf(editing?.visitedOn ?: SocialValidation.today()) }
    var used by rememberSaveable(benefit.id, editing?.id) { mutableStateOf(editing?.usedBenefit.orEmpty()) }
    var photos by remember { mutableStateOf<List<Uri>>(emptyList()) }
    LaunchedEffect(state.reviewSaved) { if (state.reviewSaved == benefit.id) { photos = emptyList(); vm.consumeReviewSaved(); onSaved() } }
    var preparing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(3)) { photos = it.take(3) }
    LazyColumn(Modifier.fillMaxSize().testTag("review_write"), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { SectionCard { Text(benefit.name, fontSize = 20.sp, fontWeight = FontWeight.Bold); Text("실제 이용 경험을 전우들에게 나눠주세요.", fontSize = 12.sp, color = Muted) } }
        item { SectionCard { Text("방문은 어떠셨나요?", fontWeight = FontWeight.Bold); Row { (1..5).forEach { value -> TextButton(onClick = { rating = value }, enabled = !state.busy && !preparing, modifier = Modifier.weight(1f)) { Text(if (rating >= value) "★" else "☆", color = Color(0xFFFFB300), fontSize = 28.sp) } } } } }
        item {
            SectionCard {
                OutlinedTextField(visited, { visited = it }, Modifier.fillMaxWidth(), label = { Text("방문일 · YYYY-MM-DD") }, singleLine = true)
                OutlinedTextField(used, { used = it }, Modifier.fillMaxWidth(), label = { Text("이용한 혜택") })
                OutlinedTextField(content, { content = it }, Modifier.fillMaxWidth().height(180.dp), label = { Text("전우에게 남길 후기 (10~2,000자)") })
            }
        }
        item {
            SectionCard {
                TextButton(onClick = { picker.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, enabled = !state.busy && !preparing) { Text("사진 추가 · ${photos.size}/3장") }
                if (photos.isNotEmpty()) TextButton(onClick = { photos = emptyList() }) { Text("선택한 사진 제거") }
                Text("기존 사진 ${editing?.photos?.size ?: 0}장 포함 최대 3장. 얼굴·군 신분증·휴가증 사진은 올리지 마세요. 업로드 전에 위치 메타데이터를 제거합니다.", fontSize = 11.sp, color = Muted)
            }
        }
        item {
            error?.let { Text(it, color = Color.Red) }
            MintButton(if (preparing || state.busy) "저장 중…" else "후기 등록하기", enabled = !state.busy && !preparing && state.user != null) {
                preparing = true; error = null
                scope.launch {
                    try {
                        val draft = ReviewDraft(benefit.id, rating, content, visited, used)
                        SocialValidation.review(draft)
                        require(photos.size + (editing?.photos?.size ?: 0) <= 3) { "기존 사진 포함 최대 3장입니다." }
                        val prepared = PhotoPreparation.prepare(context, photos)
                        vm.submitReview(draft, prepared)
                    } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; error = e.message }
                    finally { preparing = false }
                }
            }
            if (state.user == null) Text("서버 계정으로 로그인한 뒤 후기를 작성할 수 있어요.", color = Muted)
        }
    }
}

@Composable
internal fun ReportScreen(state: SharedContentState, vm: SocialViewModel) {
    var kind by rememberSaveable { mutableStateOf("NEW") }
    var name by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var content by rememberSaveable { mutableStateOf("") }
    var source by rememberSaveable { mutableStateOf("") }
    LazyColumn(Modifier.fillMaxSize().testTag("benefit_report"), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("함께 채우는 군인 혜택", fontSize = 24.sp, fontWeight = FontWeight.Bold) }
        item { LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(listOf("NEW" to "새 혜택", "ERROR" to "정보 오류", "ENDED" to "혜택 종료")) { (value, label) -> Pill(label, kind == value) { kind = value } } } }
        item { SectionCard {
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("업소명 · 공식 상호") })
            OutlinedTextField(address, { address = it }, Modifier.fillMaxWidth(), label = { Text("주소 · 지점") })
            OutlinedTextField(content, { content = it }, Modifier.fillMaxWidth().height(150.dp), label = { Text("혜택·적용 대상·확인한 내용") })
            OutlinedTextField(source, { source = it }, Modifier.fillMaxWidth(), label = { Text("출처 URL · 공식 홈페이지/SNS") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
            MintButton("운영팀에 제보 보내기", enabled = !state.busy && state.user != null) { vm.submitReport(ReportDraft(kind, name, address, content, source)) }
            Text("제보는 운영팀 검토 후 반영합니다. 즉시 공개되거나 공식 데이터로 자동 승격되지 않습니다.", fontSize = 11.sp, color = Muted)
            if (state.user == null) Text("제보하려면 서버 계정으로 로그인해 주세요.", color = Muted)
        } }
        item { Text("내 제보 처리 내역", fontSize = 18.sp, fontWeight = FontWeight.Bold) }
        items(state.reports, key = { it.id }) { report -> SectionCard { Text(report.businessName, fontWeight = FontWeight.Bold); Pill(reportStatus(report.status)); Text(report.description, fontSize = 13.sp); if (report.moderatorNote.isNotBlank()) Text("운영팀: ${report.moderatorNote}", fontSize = 12.sp, color = PrimaryDark) } }
    }
}

internal fun reportStatus(value: String): String = when (value) {
    "SUBMITTED" -> "접수됨"; "IN_REVIEW" -> "검토 중"; "NEEDS_INFO" -> "보완 필요"; "APPROVED_FOR_RELEASE" -> "검수 완료 · 반영 대기"; "REJECTED" -> "반려"; else -> "확인 필요"
}

@Composable
internal fun NotificationScreen(state: SharedContentState, vm: SocialViewModel) {
    LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("알림함", fontSize = 24.sp, fontWeight = FontWeight.Bold) }
        if (state.notifications.isEmpty()) item { Text(if (state.user == null) "로그인하면 제보 처리 결과를 확인할 수 있어요." else "아직 도착한 알림이 없습니다.", color = Muted) }
        items(state.notifications, key = { it.id }) { note -> SectionCard(Modifier.clickable { vm.readNotification(note.id) }) { if (note.readAt == null) Pill("새 알림"); Text(note.title, fontWeight = FontWeight.Bold); Text(note.body, fontSize = 13.sp) } }
    }
}

@Composable
internal fun PreferencesDialog(state: SharedContentState, vm: SocialViewModel, onClose: () -> Unit) {
    var discharge by remember { mutableStateOf(state.preferences["discharge"]?.jsonPrimitive?.contentOrNull.orEmpty()) }
    var region by remember { mutableStateOf(state.preferences["region"]?.jsonPrimitive?.contentOrNull.orEmpty()) }
    var categories by remember { mutableStateOf(state.preferences["categories"]?.jsonArray?.mapNotNull { it.jsonPrimitive.contentOrNull }?.toSet().orEmpty()) }
    AlertDialog(onDismissRequest = onClose, title = { Text("휴가 준비 설정") }, text = { Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(region, { region = it }, label = { Text("관심 지역 · 예: 성수") })
        OutlinedTextField(discharge, { discharge = it }, label = { Text("전역일 · YYYY-MM-DD (선택)") })
        Text("관심 카테고리", fontSize = 12.sp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) { items(listOf("음식", "카페", "미용·뷰티", "병원", "문화·여가", "숙박")) { c -> Pill(c, c in categories) { categories = if (c in categories) categories - c else categories + c } } }
        Text("전역일은 직접 입력한 날짜로 계산합니다. 군번이나 부대명은 수집하지 않습니다.", fontSize = 11.sp, color = Muted)
    } }, confirmButton = { TextButton(onClick = { vm.savePreferences(discharge, region, categories); onClose() }, enabled = !state.busy) { Text("저장") } }, dismissButton = { TextButton(onClick = onClose) { Text("취소") } })
}
