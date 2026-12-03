package com.example.milipercent.ui.social

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.milipercent.data.social.AppNotification
import com.example.milipercent.data.social.ManagedBusiness
import com.example.milipercent.data.social.BenefitReport
import com.example.milipercent.data.social.CloudFailure
import com.example.milipercent.data.social.ReportDraft
import com.example.milipercent.data.social.ReviewDraft
import com.example.milipercent.data.social.ReviewSummary
import com.example.milipercent.data.social.SharedFavorite
import com.example.milipercent.data.social.SharedReview
import com.example.milipercent.data.social.SharedUser
import com.example.milipercent.data.social.SocialRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class SharedContentState(
    val user: SharedUser? = null,
    val configured: Boolean = false,
    val busy: Boolean = false,
    val message: String? = null,
    val favorites: Set<String> = emptySet(),
    val summaries: Map<String, ReviewSummary> = emptyMap(),
    val reviews: Map<String, List<SharedReview>> = emptyMap(),
    val myReviews: List<SharedReview> = emptyList(),
    val reports: List<BenefitReport> = emptyList(),
    val notifications: List<AppNotification> = emptyList(),
    val reportQueue: List<BenefitReport> = emptyList(),
    val flags: List<JsonObject> = emptyList(),
    val preferences: JsonObject = JsonObject(emptyMap()),
    val photoUrls: Map<String, String> = emptyMap(),
    val managed: List<ManagedBusiness> = emptyList(),
    val reviewSaved: String? = null,
)

class SocialViewModel(private val repository: SocialRepository) : ViewModel() {
    private val _state = MutableStateFlow(SharedContentState(configured = repository.configured))
    val state = _state.asStateFlow()
    private var privateJob: Job? = null
    private var preferenceJob: Job? = null
    private val photoRequests = mutableSetOf<String>()
    private val photoCheckedAt = mutableMapOf<String, Long>()
    private val reviewRequests = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            repository.observePublic().collectLatest { rows ->
                val cache = rows.associate { it.name to it.payload }
                val summaries = cache["summaries"]?.let { repository.remote.json.decodeFromString<List<ReviewSummary>>(it) }.orEmpty()
                val reviews = cache.filterKeys { it.startsWith("reviews:") }.mapKeys { it.key.removePrefix("reviews:") }
                    .mapValues { repository.remote.json.decodeFromString<List<SharedReview>>(it.value) }
                val managed = cache["managed"]?.let { repository.remote.json.decodeFromString<List<ManagedBusiness>>(it) }.orEmpty()
                _state.update { it.copy(summaries = summaries.associateBy(ReviewSummary::businessId), reviews = reviews, managed = managed) }
            }
        }
        viewModelScope.launch {
            repository.user.collectLatest { user ->
                privateJob?.cancel()
                preferenceJob?.cancel()
                photoRequests.clear()
                photoCheckedAt.clear()
                _state.update { current -> current.copy(user = user, favorites = emptySet(), myReviews = emptyList(), reports = emptyList(), notifications = emptyList(), reportQueue = emptyList(), flags = emptyList(), preferences = JsonObject(emptyMap()), photoUrls = emptyMap(), reviewSaved = null) }
                observePreferences(user?.id ?: "device")
                if (user != null) privateJob = viewModelScope.launch {
                    repository.observePrivate(user.id).collectLatest { rows ->
                        if (repository.user.value?.id != user.id) return@collectLatest
                        val c = rows.associate { it.name to it.payload }
                        fun <T> read(key: String, parse: (String) -> T): T? = c[key]?.let(parse)
                        val favorites = read("favorites") { repository.remote.json.decodeFromString<List<SharedFavorite>>(it) }.orEmpty().map { it.businessId }.toSet()
                        val reviews = read("myReviews") { repository.remote.json.decodeFromString<List<SharedReview>>(it) }.orEmpty()
                        val reports = read("reports") { repository.remote.json.decodeFromString<List<BenefitReport>>(it) }.orEmpty()
                        val notifications = read("notifications") { repository.remote.json.decodeFromString<List<AppNotification>>(it) }.orEmpty()
                        val queue = if (user.isAdmin) read("reportQueue") { repository.remote.json.decodeFromString<List<BenefitReport>>(it) }.orEmpty() else emptyList()
                        val flags = if (user.isAdmin) read("flagQueue") { repository.remote.json.parseToJsonElement(it).jsonArray.map { e -> e.jsonObject } }.orEmpty() else emptyList()
                        _state.update { if (it.user?.id == user.id) it.copy(favorites = favorites, myReviews = reviews, reports = reports, notifications = notifications, reportQueue = queue, flags = flags) else it }
                    }
                }
            }
        }
        if (repository.configured) {
            launchAction { repository.restore(); if (repository.user.value != null) repository.refreshPersonal(); repository.refreshPublic(); null }
        }
    }

    private fun observePreferences(scope: String) {
        preferenceJob = viewModelScope.launch {
            repository.observePreferences(scope).collectLatest { rows ->
                val value = rows.firstOrNull { it.name == "preferences" }?.payload
                _state.update { it.copy(preferences = value?.let { text -> repository.remote.json.parseToJsonElement(text).jsonObject } ?: JsonObject(emptyMap())) }
            }
        }
    }

    private fun launchAction(block: suspend () -> String?) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true, message = null) }
        viewModelScope.launch {
            try { val message = block(); if (message != null) _state.update { it.copy(message = message) } }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { _state.update { it.copy(message = e.message?.take(300) ?: "처리하지 못했습니다. 연결을 확인하고 다시 시도해 주세요.") } }
            finally { _state.update { it.copy(busy = false) } }
        }
    }

    fun clearMessage() { _state.update { it.copy(message = null) } }
    fun showMessage(message: String) { _state.update { it.copy(message = message) } }
    fun login(email: String, password: String) = launchAction { repository.login(email, password); repository.refreshPersonal(); "로그인되었습니다." }
    fun register(email: String, name: String, password: String, militaryType: String) = launchAction {
        if (repository.register(email, name, password, militaryType)) { repository.refreshPersonal(); "회원가입되었습니다." }
        else "이메일로 인증 링크를 보냈습니다. 인증을 마친 뒤 로그인해 주세요."
    }
    fun logout() = launchAction { repository.logout(); "로그아웃되었습니다." }
    fun refresh() = launchAction { repository.refreshPublic(); if (repository.user.value != null) repository.refreshPersonal(); "최신 정보를 확인했습니다." }
    fun loadReviews(id: String) {
        if (!repository.configured || !reviewRequests.add(id)) return
        viewModelScope.launch {
            try { repository.loadReviews(id) }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { showMessage("후기를 새로 불러오지 못했습니다. 저장된 후기는 유지합니다.") }
            finally { reviewRequests.remove(id) }
        }
    }
    fun toggleFavorite(id: String) = launchAction { repository.toggleFavorite(id); null }
    fun submitReview(draft: ReviewDraft, photos: List<ByteArray>) = launchAction {
        val result = repository.submitReview(draft, photos)
        _state.update { it.copy(reviewSaved = draft.businessId) }
        result
    }
    fun consumeReviewSaved() { _state.update { it.copy(reviewSaved = null) } }
    fun deleteReview(review: SharedReview) = launchAction { repository.deleteReview(review); "후기를 삭제했습니다." }
    fun flagReview(id: String, reason: String) = launchAction { repository.flagReview(id, reason); "신고를 접수했습니다." }
    fun submitReport(draft: ReportDraft) = launchAction { repository.submitReport(draft); "제보를 접수했습니다. 검수 뒤 처리 내역을 알려드릴게요." }
    fun moderateReport(id: String, status: String, note: String) = launchAction { repository.moderateReport(id, status, note); "제보 처리 상태를 변경했습니다. 공식 데이터는 자동 변경되지 않습니다." }
    fun moderateReview(id: String, hidden: Boolean) = launchAction { repository.moderateReview(id, hidden); "후기 공개 상태를 변경했습니다." }
    fun readNotification(id: String) = launchAction { repository.markNotificationRead(id); null }
    fun savePreferences(discharge: String, region: String, categories: Set<String>) = launchAction {
        repository.savePreferences(repository.user.value?.id ?: "device", discharge, region, categories); "설정을 저장했습니다."
    }
    fun importLegacyFavorites(ids: Set<String>) = launchAction { repository.importLegacyFavorites(ids); "선택한 기기 계정의 찜을 서버 계정으로 가져왔습니다." }
    fun saveManaged(row: ManagedBusiness, creating: Boolean) = launchAction { repository.saveManaged(row, creating); "공유 혜택을 저장했습니다." }
    fun deleteManaged(id: String) = launchAction { repository.deleteManaged(id); "공유 혜택을 삭제했습니다. 기존 기기 찜은 보존합니다." }
    fun uploadBusinessPhoto(id: String, jpeg: ByteArray) = launchAction {
        repository.uploadBusinessPhoto(id, jpeg)
        photoRequests.remove("business:$id")
        photoCheckedAt.remove("business:$id")
        _state.update { it.copy(photoUrls = it.photoUrls - "business:$id") }
        requestBusinessPhoto(id)
        "업소 사진을 등록했습니다."
    }

    fun requestBusinessPhoto(id: String) {
        if (System.currentTimeMillis() - (photoCheckedAt["business:$id"] ?: 0L) < 8 * 60_000L) return
        if (!repository.configured || !photoRequests.add("business:$id")) return
        val owner = _state.value.user?.id
        viewModelScope.launch {
            try {
                val url = repository.businessPhoto(id)
                if (_state.value.user?.id == owner) {
                    photoCheckedAt["business:$id"] = System.currentTimeMillis()
                    if (url != null) _state.update { it.copy(photoUrls = it.photoUrls + ("business:$id" to url)) }
                }
            }
            catch (e: CancellationException) { throw e } catch (_: Exception) { photoRequests.remove("business:$id") }
            finally { photoRequests.remove("business:$id") }
        }
    }

    fun requestReviewPhoto(path: String) {
        if (System.currentTimeMillis() - (photoCheckedAt[path] ?: 0L) < 8 * 60_000L) return
        if (!repository.configured || !photoRequests.add(path)) return
        val owner = _state.value.user?.id
        viewModelScope.launch {
            try { val url = repository.reviewPhoto(path); if (_state.value.user?.id == owner) { photoCheckedAt[path] = System.currentTimeMillis(); _state.update { it.copy(photoUrls = it.photoUrls + (path to url)) } } }
            catch (e: CancellationException) { throw e } catch (_: Exception) { photoRequests.remove(path) }
            finally { photoRequests.remove(path) }
        }
    }

    class Factory(private val repository: SocialRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(SocialViewModel::class.java))
            return SocialViewModel(repository) as T
        }
    }
}
