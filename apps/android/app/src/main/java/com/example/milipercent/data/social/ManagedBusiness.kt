package com.example.milipercent.data.social

import com.example.milipercent.data.local.BenefitEntity
import com.example.milipercent.data.local.BenefitSourceType
import java.net.URI
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ManagedBusiness(
    val id: String,
    val name: String,
    val address: String = "",
    val category: String = "기타",
    val description: String = "",
    @SerialName("source_label") val sourceLabel: String = "운영팀 직접 등록",
    @SerialName("source_url") val sourceUrl: String? = null,
    @SerialName("verified_at") val verifiedAt: String? = null,
    val status: String = "NEEDS_VERIFICATION",
    val managed: Boolean = true,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val phone: String? = null,
    @SerialName("eligible_target") val eligibleTarget: String? = null,
    @SerialName("usage_condition") val usageCondition: String? = null,
    @SerialName("verification_method") val verificationMethod: String? = null,
    val district: String? = null,
) {
    fun validate() {
        require(managed && Regex("cloud_[0-9a-f-]{36}").matches(id))
        require(name.trim().length in 1..200 && address.length <= 500 && description.trim().length in 1..3000) { "업소명·주소·혜택 내용을 확인해 주세요." }
        require(category in listOf("음식", "카페", "미용·뷰티", "병원", "문화·여가", "숙박", "기타"))
        require(status in listOf("ACTIVE", "NEEDS_VERIFICATION", "ENDED"))
        require(sourceLabel == "운영팀 직접 등록")
        require((latitude == null && longitude == null) || (latitude != null && longitude != null && latitude.isFinite() && longitude.isFinite() && latitude in -90.0..90.0 && longitude in -180.0..180.0)) { "좌표는 확인된 위도와 경도를 함께 입력해 주세요." }
        if (!sourceUrl.isNullOrBlank()) { val uri = URI(sourceUrl); require(uri.scheme == "https" && !uri.host.isNullOrBlank() && uri.rawUserInfo == null) { "출처는 올바른 https 링크여야 합니다." } }
        require(verifiedAt.isNullOrBlank() || SocialValidation.parseDay(verifiedAt) != null) { "확인일 형식을 확인해 주세요." }
        require(status != "ACTIVE" || (!sourceUrl.isNullOrBlank() && !verifiedAt.isNullOrBlank() && verifiedAt <= SocialValidation.today())) { "이용 가능으로 바꾸려면 출처와 실제 확인일이 필요합니다." }
    }

    fun toEntity(now: Long) = BenefitEntity(id, BenefitSourceType.CLOUD_MANAGED.name, null, name, address, latitude, longitude, category,
        "할인·우대", description, phone, eligibleTarget, usageCondition, verificationMethod, sourceLabel, sourceUrl, verifiedAt, status,
        district ?: com.example.milipercent.analysis.BenefitAnalyzer.extractCapitalAreaDistrict(address), now)
}
