package com.example.milipercent.ui.social

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.milipercent.data.social.ManagedBusiness
import com.example.milipercent.data.social.PhotoPreparation
import com.example.milipercent.ui.Muted
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun ManagedBusinessEditor(row: ManagedBusiness?, state: SharedContentState, vm: SocialViewModel, onClose: () -> Unit) {
    val id = remember(row?.id) { row?.id ?: "cloud_${UUID.randomUUID()}" }
    var name by remember { mutableStateOf(row?.name.orEmpty()) }
    var address by remember { mutableStateOf(row?.address.orEmpty()) }
    var description by remember { mutableStateOf(row?.description.orEmpty()) }
    var category by remember { mutableStateOf(row?.category ?: "기타") }
    var status by remember { mutableStateOf(row?.status ?: "NEEDS_VERIFICATION") }
    var source by remember { mutableStateOf(row?.sourceUrl.orEmpty()) }
    var verified by remember { mutableStateOf(row?.verifiedAt.orEmpty()) }
    var phone by remember { mutableStateOf(row?.phone.orEmpty()) }
    var target by remember { mutableStateOf(row?.eligibleTarget.orEmpty()) }
    var condition by remember { mutableStateOf(row?.usageCondition.orEmpty()) }
    var verification by remember { mutableStateOf(row?.verificationMethod.orEmpty()) }
    var latitude by remember { mutableStateOf(row?.latitude?.toString().orEmpty()) }
    var longitude by remember { mutableStateOf(row?.longitude?.toString().orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(if (row == null) "공유 혜택 등록" else "공유 혜택 수정", fontWeight = FontWeight.Bold, fontSize = 19.sp)
        Text("공식 API/내장 데이터는 수정하지 않습니다. 좌표는 지도/API로 검증한 경우만 입력해 주세요.", fontSize = 11.sp, color = Muted)
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("공식 상호명") })
        OutlinedTextField(address, { address = it }, Modifier.fillMaxWidth(), label = { Text("주소 · 지점") })
        OutlinedTextField(description, { description = it }, Modifier.fillMaxWidth(), label = { Text("확인한 혜택 내용") })
        LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) { items(listOf("음식", "카페", "미용·뷰티", "병원", "문화·여가", "숙박", "기타")) { c -> Pill(c, category == c) { category = c } } }
        OutlinedTextField(target, { target = it }, Modifier.fillMaxWidth(), label = { Text("적용 대상") })
        OutlinedTextField(condition, { condition = it }, Modifier.fillMaxWidth(), label = { Text("이용 조건") })
        OutlinedTextField(verification, { verification = it }, Modifier.fillMaxWidth(), label = { Text("인증 방법") })
        OutlinedTextField(phone, { phone = it }, Modifier.fillMaxWidth(), label = { Text("전화번호") })
        OutlinedTextField(source, { source = it }, Modifier.fillMaxWidth(), label = { Text("근거 URL · https") })
        OutlinedTextField(verified, { verified = it }, Modifier.fillMaxWidth(), label = { Text("실제 확인일 · YYYY-MM-DD") })
        OutlinedTextField(latitude, { latitude = it }, Modifier.fillMaxWidth(), label = { Text("검증된 위도 · 선택") })
        OutlinedTextField(longitude, { longitude = it }, Modifier.fillMaxWidth(), label = { Text("검증된 경도 · 선택") })
        if (row != null) LazyRow(horizontalArrangement = Arrangement.spacedBy(5.dp)) { items(listOf("NEEDS_VERIFICATION" to "확인 필요", "ACTIVE" to "이용 가능", "ENDED" to "종료")) { (value, label) -> Pill(label, value == status) { status = value } } }
        error?.let { Text(it, color = com.example.milipercent.ui.Danger, fontSize = 12.sp) }
        MintButton("공유 서버에 저장", enabled = !state.busy) {
            try {
                fun coordinate(value: String): Double? = if (value.isBlank()) null else value.toDoubleOrNull() ?: error("좌표는 숫자로 입력해 주세요.")
                val value = ManagedBusiness(id, name.trim(), address.trim(), category, description.trim(), sourceUrl = source.trim().ifBlank { null }, verifiedAt = verified.ifBlank { null }, status = status,
                    latitude = coordinate(latitude), longitude = coordinate(longitude), phone = phone.ifBlank { null }, eligibleTarget = target.ifBlank { null }, usageCondition = condition.ifBlank { null }, verificationMethod = verification.ifBlank { null })
                value.validate(); vm.saveManaged(value, row == null && state.managed.none { it.id == id })
            } catch (e: Exception) { error = e.message }
        }
        TextButton(onClick = onClose) { Text("편집 닫기") }
    }
}

@Composable
internal fun BusinessPhotoUploader(businessId: String, state: SharedContentState, vm: SocialViewModel) {
    if (state.user?.isAdmin != true) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf<Uri?>(null) }
    var rights by remember { mutableStateOf(false) }
    var preparing by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { selected = it; rights = false }
    TextButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, enabled = !state.busy && !preparing) { Text("운영팀 · 업소 사진 추가") }
    if (selected != null) AlertDialog(onDismissRequest = { if (!preparing) selected = null }, title = { Text("업소 사진 사용 확인") }, text = { Column {
        Text("직접 촬영했거나 업소가 제공한 사용 허락이 있는 사진만 등록해 주세요. 얼굴·신분증·휴가증은 올리지 마세요.", fontSize = 12.sp)
        Checkbox(rights, { rights = it }); Text("공개 사용 권한을 확인했습니다.", fontSize = 12.sp)
    } }, confirmButton = { TextButton(enabled = rights && !preparing && !state.busy, onClick = {
        preparing = true
        scope.launch { try { val jpeg = PhotoPreparation.prepare(context, listOfNotNull(selected)).single(); vm.uploadBusinessPhoto(businessId, jpeg); selected = null } catch (e: Exception) { if (e is CancellationException) throw e; vm.showMessage(e.message ?: "사진을 준비하지 못했습니다.") } finally { preparing = false } }
    }) { Text(if (preparing) "사진 준비 중…" else "등록") } }, dismissButton = { TextButton(onClick = { selected = null }, enabled = !preparing) { Text("취소") } })
}
