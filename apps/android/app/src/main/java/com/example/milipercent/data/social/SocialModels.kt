package com.example.milipercent.data.social

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

@Serializable
data class SharedUser(val id: String, val email: String, val displayName: String, val isAdmin: Boolean = false)

@Serializable
data class CloudSession(val accessToken: String, val refreshToken: String, val expiresAt: Long, val user: SharedUser)

@Serializable
data class ReviewPhoto(val id: String, val path: String)

@Serializable
data class SharedReview(
    val id: String,
    @SerialName("business_id") val businessId: String,
    @SerialName("user_id") val userId: String,
    val rating: Int,
    val content: String,
    @SerialName("visited_on") val visitedOn: String,
    @SerialName("used_benefit") val usedBenefit: String = "",
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("display_name") val displayName: String = "전우",
    val photos: List<ReviewPhoto> = emptyList(),
    val status: String = "PUBLISHED",
)

@Serializable
data class ReviewSummary(
    @SerialName("business_id") val businessId: String,
    @SerialName("review_count") val count: Int,
    @SerialName("average_rating") val average: Double,
)

@Serializable
data class SharedFavorite(@SerialName("business_id") val businessId: String)

@Serializable
data class BenefitReport(
    val id: String,
    @SerialName("business_name") val businessName: String,
    val description: String,
    val kind: String,
    val status: String,
    @SerialName("moderator_note") val moderatorNote: String = "",
    @SerialName("created_at") val createdAt: String = "",
)

@Serializable
data class AppNotification(
    val id: String, val title: String, val body: String,
    @SerialName("read_at") val readAt: String? = null,
    @SerialName("created_at") val createdAt: String = "",
)

data class ReviewDraft(val businessId: String, val rating: Int, val content: String, val visitedOn: String, val usedBenefit: String)
data class ReportDraft(val kind: String, val businessName: String, val address: String, val description: String, val sourceUrl: String)

object SocialValidation {
    fun review(draft: ReviewDraft) {
        require(draft.businessId.isNotBlank()) { "업소를 먼저 선택해 주세요." }
        require(draft.rating in 1..5) { "별점을 선택해 주세요." }
        require(draft.content.trim().length in 10..2000) { "후기는 10~2,000자로 입력해 주세요." }
        require(draft.usedBenefit.length <= 200) { "이용한 혜택은 200자 이내로 입력해 주세요." }
        val date = parseDay(draft.visitedOn)
        require(date != null && draft.visitedOn <= today()) { "방문일을 YYYY-MM-DD 형식의 오늘 이전 날짜로 입력해 주세요." }
    }

    fun report(draft: ReportDraft) {
        require(draft.kind in setOf("NEW", "ERROR", "ENDED")) { "제보 유형을 선택해 주세요." }
        require(draft.businessName.trim().length in 1..200) { "업소명을 입력해 주세요." }
        require(draft.address.length <= 500) { "주소는 500자 이내로 입력해 주세요." }
        require(draft.description.trim().length in 5..3000) { "확인한 내용은 5~3,000자로 입력해 주세요." }
        require(draft.sourceUrl.isBlank() || (draft.sourceUrl.startsWith("https://") && draft.sourceUrl.length <= 2000)) { "출처는 https 링크로 입력해 주세요." }
    }

    fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { timeZone = TimeZone.getTimeZone("Asia/Seoul") }.format(java.util.Date())
    fun parseDay(value: String): java.util.Date? = runCatching {
        require(Regex("\\d{4}-\\d{2}-\\d{2}").matches(value))
        SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { isLenient = false; timeZone = TimeZone.getTimeZone("Asia/Seoul") }.parse(value)
    }.getOrNull()
    fun daysUntil(value: String): Long? = parseDay(value)?.let { target ->
        val start = parseDay(today()) ?: return null
        (target.time - start.time) / 86_400_000L
    }
}
