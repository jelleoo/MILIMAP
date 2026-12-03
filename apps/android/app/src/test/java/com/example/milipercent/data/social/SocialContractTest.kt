package com.example.milipercent.data.social

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class SocialContractTest {
    private val config = SupabaseConfig("https://test-project.supabase.co", "sb_publishable_" + "x".repeat(40))
    private class Transport(var response: (String, String, String?) -> CloudResponse) : CloudTransport {
        var body: String? = null
        override fun send(method: String, path: String, token: String?, payload: ByteArray?, mime: String): CloudResponse {
            body = payload?.toString(Charsets.UTF_8)
            return response(method, path, token)
        }
    }
    private class Cache : SocialCacheStore {
        val rows = MutableStateFlow<List<SocialCacheEntity>>(emptyList())
        var managed = emptyList<ManagedBusiness>()
        override fun observe(scope: String) = rows.map { list -> list.filter { it.scope == scope } }
        override suspend fun read(scope: String, name: String) = rows.value.firstOrNull { it.scope == scope && it.name == name }?.payload
        override suspend fun write(scope: String, name: String, payload: String) { rows.value = rows.value.filterNot { it.scope == scope && it.name == name } + SocialCacheEntity(scope, name, payload, 0) }
        override suspend fun syncManaged(rows: List<ManagedBusiness>) { managed = rows }
    }
    private class Store : CloudSessionStorage {
        var value: CloudSession? = null
        override fun read() = value
        override fun save(session: CloudSession) { value = session }
        override fun clear() { value = null }
    }

    @Test fun onlyPublishableKeyAndHttpsProjectAreAccepted() {
        assertTrue(config.configured)
        assertFalse(SupabaseConfig("http://test-project.supabase.co", config.publishableKey).configured)
        assertFalse(SupabaseConfig("https://test-project.supabase.co.evil.test", config.publishableKey).configured)
        assertFalse(SupabaseConfig(config.url, "sb_secret_" + "x".repeat(40)).configured)
        assertFalse(SupabaseConfig("https://user@test-project.supabase.co", config.publishableKey).configured)
    }

    @Test fun signupIsNotLoginBeforeEmailConfirmation() = runBlocking {
        val transport = Transport { _, _, _ -> CloudResponse(200, "{\"id\":\"pending\",\"identities\":[]}") }
        val client = SupabaseClient(config, transport)
        assertNull(client.signUp("member@example.invalid", "전우", "long-password", "COMPANION"))
        assertTrue(transport.body!!.contains("COMPANION"))
        assertFalse(transport.body!!.contains("is_admin"))
    }

    @Test fun authResponseDoesNotGrantAdminFromUserMetadata() = runBlocking {
        val transport = Transport { _, _, _ -> CloudResponse(200, """{"access_token":"access","refresh_token":"refresh","expires_in":3600,"user":{"id":"11111111-1111-4111-8111-111111111111","email":"member@example.invalid","user_metadata":{"display_name":"전우","is_admin":true}}}""") }
        val session = SupabaseClient(config, transport).signIn("member@example.invalid", "password")
        assertEquals("전우", session.user.displayName)
        assertFalse(session.user.isAdmin)
        assertTrue(session.expiresAt > System.currentTimeMillis() / 1000)
    }

    @Test fun httpFailuresNeverExposeRawBackendResponse() = runBlocking {
        val client = SupabaseClient(config, Transport { _, _, _ -> CloudResponse(403, "{\"private\":\"internal database detail\"}") })
        try { client.call("GET", "/rest/v1/favorites"); fail("Must fail") }
        catch (e: CloudFailure) { assertFalse(e.message.orEmpty().contains("internal")); assertTrue(e.message.orEmpty().contains("권한")) }
    }

    @Test fun unsafeBusinessFiltersAreRejected() {
        listOf("x&user_id=eq.other", "../x", "name space", "", "x".repeat(161)).forEach { id -> assertThrows(IllegalArgumentException::class.java) { SupabaseClient.safeBusinessId(id) } }
        assertEquals("mma_a-b_123", SupabaseClient.safeBusinessId("mma_a-b_123"))
    }

    @Test fun reviewRequiresActualRatingContentAndNonFutureDate() {
        val valid = ReviewDraft("merchant", 5, "실제 이용 경험을 담은 후기입니다.", SocialValidation.today(), "본인 혜택")
        SocialValidation.review(valid)
        listOf(valid.copy(rating = 0), valid.copy(rating = 6), valid.copy(content = "짧음"), valid.copy(visitedOn = "2099-01-01"), valid.copy(visitedOn = "2026-02-30")).forEach { draft -> assertThrows(IllegalArgumentException::class.java) { SocialValidation.review(draft) } }
    }

    @Test fun reportsRequireEvidenceUrlAndMinimumContent() {
        val valid = ReportDraft("NEW", "실제 업소", "서울특별시", "업소에 확인한 혜택입니다.", "https://example.com/source")
        SocialValidation.report(valid)
        assertThrows(IllegalArgumentException::class.java) { SocialValidation.report(valid.copy(sourceUrl = "javascript:alert(1)")) }
        assertThrows(IllegalArgumentException::class.java) { SocialValidation.report(valid.copy(description = "")) }
    }

    @Test fun managedRowsNeverGuessCoordinatesOrActiveEvidence() {
        val valid = ManagedBusiness("cloud_11111111-1111-4111-8111-111111111111", "검수 업소", description = "직접 확인한 혜택")
        valid.validate()
        assertNull(valid.toEntity(0).latitude)
        assertEquals("CLOUD_MANAGED", valid.toEntity(0).sourceType)
        listOf(valid.copy(latitude = 37.5), valid.copy(latitude = Double.NaN, longitude = 127.0), valid.copy(status = "ACTIVE"), valid.copy(sourceLabel = "병무청 공식"), valid.copy(id = "mma_original")).forEach { row -> assertThrows(IllegalArgumentException::class.java) { row.validate() } }
        valid.copy(status = "ACTIVE", sourceUrl = "https://example.com/source", verifiedAt = SocialValidation.today()).validate()
    }

    @Test fun preferencesAreOwnerScopedAndDateValidated() = runBlocking {
        val cache = Cache()
        val repository = SocialRepository(SupabaseClient(config, Transport { _, _, _ -> CloudResponse(200, "[]") }), cache, Store())
        repository.savePreferences("owner-a", "2026-12-31", "성수", setOf("카페"))
        assertNotNull(cache.read("preferences:owner-a", "preferences"))
        assertNull(cache.read("preferences:owner-b", "preferences"))
        try { repository.savePreferences("owner-a", "2026-02-30", "", emptySet()); fail() } catch (_: IllegalArgumentException) { }
    }

    @Test fun logoutClearsCredentialsEvenWhenServerIsUnavailable() = runBlocking {
        val store = Store().apply { value = CloudSession("access", "refresh", System.currentTimeMillis()/1000+3600, SharedUser("11111111-1111-4111-8111-111111111111", "member@example.invalid", "전우", true)) }
        val transport = Transport { _, path, _ -> when {
            path == "/auth/v1/user" -> CloudResponse(200, "{}")
            path.startsWith("/rest/v1/profiles") -> CloudResponse(200, "[{\"display_name\":\"전우\"}]")
            path.contains("is_app_admin") -> CloudResponse(200, "false")
            else -> CloudResponse(503, "unavailable")
        } }
        val repository = SocialRepository(SupabaseClient(config, transport), Cache(), store)
        repository.restore()
        assertFalse(repository.user.value!!.isAdmin)
        repository.logout()
        assertNull(repository.user.value)
        assertNull(store.value)
    }
}
