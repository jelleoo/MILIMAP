package com.example.milipercent.data.social

import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/** Shared data is read by the UI only after being persisted to an owner-scoped Room cache. */
class SocialRepository(
    val remote: SupabaseClient,
    private val local: SocialCacheStore,
    private val sessionStorage: CloudSessionStorage,
) {
    private val sessionMutex = Mutex()
    private var session: CloudSession? = null
    private var generation = 0L
    private val _user = MutableStateFlow<SharedUser?>(null)
    val user = _user.asStateFlow()
    val configured get() = remote.config.configured
    fun observePublic() = local.observe("public")
    fun observePrivate(id: String) = local.observe("user:$id")
    fun observePreferences(id: String) = local.observe("preferences:$id")

    suspend fun restore() {
        val saved = withContext(Dispatchers.IO) { sessionStorage.read() } ?: return
        session = saved.copy(user = saved.user.copy(isAdmin = false))
        _user.value = session?.user
        // Do not grant an offline session a cached administrator role.
        verifyCurrentUser()
    }

    suspend fun login(email: String, password: String) {
        val ticket = ++generation
        val result = remote.signIn(email, password)
        if (ticket != generation) throw CancellationException("Login superseded")
        accept(result)
        verifyCurrentUser()
    }

    suspend fun register(email: String, name: String, password: String, militaryType: String): Boolean {
        val ticket = ++generation
        val result = remote.signUp(email, name, password, militaryType) ?: return false
        if (ticket != generation) throw CancellationException("Registration superseded")
        accept(result)
        verifyCurrentUser()
        return true
    }

    suspend fun logout() {
        generation++
        val previous = session
        session = null
        _user.value = null
        withContext(Dispatchers.IO) { sessionStorage.clear() }
        if (previous != null) try {
            remote.call("POST", "/auth/v1/logout?scope=local", previous.accessToken)
        } catch (e: CancellationException) { throw e } catch (_: Exception) { /* Local credentials are already removed. */ }
    }

    private suspend fun accept(value: CloudSession) {
        withContext(Dispatchers.IO) { sessionStorage.save(value) }
        session = value
        _user.value = value.user
    }

    private suspend fun authenticated(): CloudSession = sessionMutex.withLock {
        val value = session ?: error("먼저 서버 계정으로 로그인해 주세요.")
        if (value.expiresAt > System.currentTimeMillis() / 1000 + 60) return@withLock value
        val ticket = generation
        val refreshed = remote.refresh(value.refreshToken)
        if (ticket != generation) throw CancellationException("Session changed")
        val next = refreshed.copy(user = value.user)
        accept(next)
        next
    }

    private suspend fun verifyCurrentUser() {
        val s = authenticated()
        remote.call("GET", "/auth/v1/user", s.accessToken)
        val profiles = remote.call("GET", "/rest/v1/profiles?id=eq.${s.user.id}&select=*", s.accessToken).jsonArray
        val admin = remote.call("POST", "/rest/v1/rpc/is_app_admin", s.accessToken, buildJsonObject {}).jsonPrimitive.booleanOrNull == true
        val profile = profiles.firstOrNull()?.jsonObject
        val next = s.copy(user = s.user.copy(displayName = profile?.get("display_name")?.jsonPrimitive?.content ?: s.user.displayName, isAdmin = admin))
        if (session?.user?.id != s.user.id) throw CancellationException("Session changed")
        accept(next)
        if (profile != null) local.write("user:${s.user.id}", "profile", profile.toString())
    }

    suspend fun refreshPublic() {
        local.write("public", "summaries", listAll("/rest/v1/review_summaries?select=*").toString())
        val managed = listAll("/rest/v1/businesses?managed=eq.true&select=*&order=id.asc")
        val rows = remote.json.decodeFromString<List<ManagedBusiness>>(managed.toString())
        local.syncManaged(rows)
        local.write("public", "managed", managed.toString())
    }

    suspend fun refreshPersonal() {
        val s = authenticated()
        val scope = "user:${s.user.id}"
        for ((key, path) in listOf(
            "favorites" to "/rest/v1/favorites?select=business_id&user_id=eq.${s.user.id}",
            "reports" to "/rest/v1/benefit_reports?select=*&user_id=eq.${s.user.id}&order=created_at.desc",
            "notifications" to "/rest/v1/notifications?select=*&user_id=eq.${s.user.id}&order=created_at.desc",
            "myReviews" to "/rest/v1/my_review_feed?select=*&order=created_at.desc",
        )) local.write(scope, key, listAll(path, s.accessToken).toString())
        if (s.user.isAdmin) {
            local.write(scope, "reportQueue", listAll("/rest/v1/benefit_reports?select=*&order=created_at.desc", s.accessToken).toString())
            local.write(scope, "flagQueue", listAll("/rest/v1/review_flags?select=*,review:reviews(id,business_id,content,rating,status)&order=created_at.desc", s.accessToken).toString())
        }
    }

    private suspend fun listAll(path: String, token: String? = null): JsonArray {
        val result = mutableListOf<JsonElement>()
        repeat(40) { page ->
            val batch = remote.call("GET", "$path&limit=500&offset=${page * 500}", token).jsonArray
            result.addAll(batch)
            if (batch.size < 500) return JsonArray(result)
        }
        error("조회 범위가 너무 큽니다. 기존 저장 정보를 유지합니다.")
    }

    suspend fun loadReviews(businessId: String) {
        val id = SupabaseClient.safeBusinessId(businessId)
        val value = remote.call("GET", "/rest/v1/review_feed?business_id=eq.$id&order=created_at.desc&limit=100")
        local.write("public", "reviews:$id", value.toString())
    }

    suspend fun toggleFavorite(businessId: String) {
        val s = authenticated()
        val id = SupabaseClient.safeBusinessId(businessId)
        requireRegistered(id)
        val saved = remote.call("GET", "/rest/v1/favorites?select=business_id&user_id=eq.${s.user.id}&business_id=eq.$id", s.accessToken).jsonArray.isNotEmpty()
        if (saved) remote.call("DELETE", "/rest/v1/favorites?user_id=eq.${s.user.id}&business_id=eq.$id", s.accessToken)
        else remote.call("POST", "/rest/v1/favorites", s.accessToken, buildJsonObject { put("business_id", id) })
        local.write("user:${s.user.id}", "favorites", listAll("/rest/v1/favorites?select=business_id&user_id=eq.${s.user.id}", s.accessToken).toString())
    }

    suspend fun submitReview(draft: ReviewDraft, photos: List<ByteArray>): String {
        SocialValidation.review(draft)
        require(photos.size <= 3) { "사진은 최대 3장까지 첨부할 수 있습니다." }
        val s = authenticated()
        val id = SupabaseClient.safeBusinessId(draft.businessId)
        requireRegistered(id)
        val existing = remote.call("GET", "/rest/v1/reviews?business_id=eq.$id&user_id=eq.${s.user.id}&select=id,status", s.accessToken).jsonArray.firstOrNull()?.jsonObject
        require(existing?.get("status")?.jsonPrimitive?.content != "HIDDEN") { "숨김 처리된 후기는 운영팀에 문의해 주세요." }
        val reviewId = existing?.get("id")?.jsonPrimitive?.content ?: UUID.randomUUID().toString()
        val body = buildJsonObject {
            if (existing == null) { put("id", reviewId); put("business_id", id) }
            put("rating", draft.rating); put("content", draft.content.trim()); put("visited_on", draft.visitedOn); put("used_benefit", draft.usedBenefit.trim())
        }
        remote.call(if (existing == null) "POST" else "PATCH", if (existing == null) "/rest/v1/reviews" else "/rest/v1/reviews?id=eq.$reviewId", s.accessToken, body)
        var partial = false
        try {
            val previous = remote.call("GET", "/rest/v1/review_photos?select=id&review_id=eq.$reviewId", s.accessToken).jsonArray.size
            require(previous + photos.size <= 3) { "기존 사진을 포함해 최대 3장까지 저장할 수 있습니다." }
            for (bytes in photos) {
                require(bytes.size <= 5 * 1024 * 1024) { "사진은 장당 5MB 이하여야 합니다." }
                val photoId = UUID.randomUUID().toString()
                val path = "${s.user.id}/$reviewId/$photoId.jpg"
                remote.callBytes("POST", "/storage/v1/object/review-media/$path", s.accessToken, bytes, "image/jpeg")
                try {
                    remote.call("POST", "/rest/v1/review_photos", s.accessToken, buildJsonObject { put("id", photoId); put("review_id", reviewId); put("path", path) })
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    runCatching { remote.call("DELETE", "/storage/v1/object/review-media/$path", s.accessToken) }
                    throw e
                }
            }
        } catch (e: CancellationException) { throw e } catch (_: Exception) { partial = true }
        loadReviews(id)
        refreshPublic()
        refreshPersonal()
        return if (partial) "후기는 저장됐지만 사진 일부를 저장하지 못했습니다. 내 후기에서 확인해 주세요." else "후기가 저장되었습니다."
    }

    suspend fun deleteReview(review: SharedReview) {
        val s = authenticated()
        require(s.user.id == review.userId) { "본인 후기만 삭제할 수 있습니다." }
        for (photo in review.photos) remote.call("DELETE", "/storage/v1/object/review-media/${photo.path}", s.accessToken)
        remote.call("DELETE", "/rest/v1/reviews?id=eq.${review.id}", s.accessToken)
        loadReviews(review.businessId); refreshPublic(); refreshPersonal()
    }

    suspend fun flagReview(id: String, reason: String) {
        val s = authenticated()
        require(reason.trim().length in 5..500) { "신고 사유는 5~500자로 입력해 주세요." }
        remote.call("POST", "/rest/v1/review_flags", s.accessToken, buildJsonObject { put("review_id", UUID.fromString(id).toString()); put("reason", reason.trim()) })
    }

    suspend fun submitReport(draft: ReportDraft) {
        SocialValidation.report(draft)
        val s = authenticated()
        remote.call("POST", "/rest/v1/benefit_reports", s.accessToken, buildJsonObject {
            put("business_name", draft.businessName.trim()); put("address", draft.address.trim()); put("description", draft.description.trim()); put("kind", draft.kind)
            if (draft.sourceUrl.isNotBlank()) put("source_url", draft.sourceUrl.trim())
        })
        refreshPersonal()
    }

    suspend fun moderateReport(id: String, status: String, note: String) {
        val s = authenticated()
        require(s.user.isAdmin) { "운영팀 권한이 필요합니다." }
        remote.call("POST", "/rest/v1/rpc/moderate_report", s.accessToken, buildJsonObject { put("p_id", UUID.fromString(id).toString()); put("p_status", status); put("p_note", note) })
        refreshPersonal()
    }

    suspend fun moderateReview(id: String, hidden: Boolean) {
        val s = authenticated()
        require(s.user.isAdmin) { "운영팀 권한이 필요합니다." }
        val row = remote.call("GET", "/rest/v1/reviews?id=eq.${UUID.fromString(id)}&select=business_id", s.accessToken).jsonArray.firstOrNull()?.jsonObject
        remote.call("POST", "/rest/v1/rpc/moderate_review", s.accessToken, buildJsonObject { put("p_id", UUID.fromString(id).toString()); put("p_hidden", hidden) })
        row?.get("business_id")?.jsonPrimitive?.content?.let { loadReviews(it) }
        refreshPublic(); refreshPersonal()
    }

    suspend fun markNotificationRead(id: String) {
        val s = authenticated()
        remote.call("PATCH", "/rest/v1/notifications?id=eq.${UUID.fromString(id)}", s.accessToken, buildJsonObject { put("read_at", java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.ROOT).apply { timeZone = java.util.TimeZone.getTimeZone("UTC") }.format(java.util.Date())) })
        refreshPersonal()
    }

    suspend fun savePreferences(scope: String, discharge: String, region: String, categories: Set<String>) {
        require(discharge.isBlank() || SocialValidation.parseDay(discharge) != null) { "전역일은 YYYY-MM-DD 형식으로 입력해 주세요." }
        local.write("preferences:$scope", "preferences", buildJsonObject { put("discharge", discharge); put("region", region); put("categories", JsonArray(categories.map(::JsonPrimitive))) }.toString())
    }

    suspend fun importLegacyFavorites(ids: Set<String>) {
        val s = authenticated()
        // Explicit UI action after the user has authenticated both accounts; never based on matching email.
        for (id in ids) {
            val safe = SupabaseClient.safeBusinessId(id)
            val existing = remote.call("GET", "/rest/v1/favorites?select=business_id&business_id=eq.$safe&user_id=eq.${s.user.id}", s.accessToken).jsonArray
            if (existing.isEmpty()) remote.call("POST", "/rest/v1/favorites", s.accessToken, buildJsonObject { put("business_id", safe) })
        }
        refreshPersonal()
    }

    suspend fun businessPhoto(id: String): String? {
        val safe = SupabaseClient.safeBusinessId(id)
        val files = remote.call("POST", "/storage/v1/object/list/business-media", payload = buildJsonObject { put("prefix", safe); put("limit", 1) }).jsonArray
        val name = files.firstOrNull()?.jsonObject?.get("name")?.jsonPrimitive?.content ?: return null
        return remote.signedPhoto("$safe/$name", "business-media")
    }

    suspend fun reviewPhoto(path: String): String = remote.signedPhoto(path, token = session?.accessToken)

    private suspend fun requireRegistered(id: String) {
        val found = remote.call("GET", "/rest/v1/businesses?id=eq.$id&select=id&limit=1").jsonArray.isNotEmpty()
        require(found) { "이 업소는 공유 서버 등록을 확인 중입니다. 지금은 지도·혜택을 조회하거나 기존 기기 계정으로 찜할 수 있어요." }
    }

    suspend fun saveManaged(row: ManagedBusiness, creating: Boolean) {
        row.validate()
        val s = authenticated()
        require(s.user.isAdmin) { "서버 운영팀 권한이 필요합니다." }
        require(!creating || row.status == "NEEDS_VERIFICATION") { "신규 혜택은 확인 필요 상태로 등록해 주세요." }
        val raw = kotlinx.serialization.json.Json { encodeDefaults = true }.encodeToJsonElement(ManagedBusiness.serializer(), row).jsonObject
        val body = if (creating) raw else JsonObject(raw.filterKeys { it !in setOf("id", "managed", "source_label") })
        remote.call(if (creating) "POST" else "PATCH", if (creating) "/rest/v1/businesses" else "/rest/v1/businesses?id=eq.${row.id}&managed=eq.true", s.accessToken, body)
        refreshPublic()
    }

    suspend fun deleteManaged(id: String) {
        val s = authenticated()
        require(s.user.isAdmin && id.startsWith("cloud_"))
        remote.call("DELETE", "/rest/v1/businesses?id=eq.${SupabaseClient.safeBusinessId(id)}&managed=eq.true", s.accessToken)
        refreshPublic()
    }

    suspend fun uploadBusinessPhoto(id: String, jpeg: ByteArray) {
        val s = authenticated()
        require(s.user.isAdmin && jpeg.size <= 5 * 1024 * 1024)
        val safe = SupabaseClient.safeBusinessId(id)
        remote.callBytes("POST", "/storage/v1/object/business-media/$safe/${UUID.randomUUID()}.jpg", s.accessToken, jpeg, "image/jpeg")
    }
}
