package com.example.milipercent.ui.map

import com.example.milipercent.data.local.BenefitSourceType
import com.example.milipercent.model.Benefit
import com.example.milipercent.ui.BenefitListItem
import java.util.Locale

/** Display only a single explicit percentage; never infer a discount from a source/type. */
internal fun mapDiscountPercent(description: String): Int? {
    if (Regex("최대|최소|이상|이하|부터|[0-9]\\s*[~∼–-]\\s*[0-9]").containsMatchIn(description)) return null
    val values = Regex("(?<![0-9.])([0-9]{1,2}|100)\\s*%")
        .findAll(description).mapNotNull { it.groupValues[1].toIntOrNull() }.toList()
    return values.singleOrNull()?.takeIf { it in 1..100 }
}

internal fun markerBenefitLabel(description: String): String =
    mapDiscountPercent(description)?.let { "$it%" } ?: "혜택"

internal fun mapSourceLabel(benefit: Benefit): String = when (benefit.sourceType) {
    BenefitSourceType.MMA_API -> "나라사랑가게"
    BenefitSourceType.LOCAL_GOV -> "지자체 자료"
    BenefitSourceType.CLOUD_MANAGED -> "운영 등록"
    else -> benefit.sourceLabel.takeIf { it.isNotBlank() } ?: "수집 자료"
}

internal fun mapPresentationItems(
    items: List<BenefitListItem>,
    officialOnly: Boolean,
    discountFirst: Boolean,
): List<BenefitListItem> {
    val filtered = if (officialOnly) items.filter { it.benefit.sourceType == BenefitSourceType.MMA_API } else items
    return if (discountFirst) filtered.sortedWith(
        compareByDescending<BenefitListItem> { mapDiscountPercent(it.benefit.benefitDescription) ?: -1 }
            .thenBy { it.distanceKm ?: Double.MAX_VALUE }.thenBy { it.benefit.name },
    ) else filtered
}

internal fun mapDistanceLabel(distanceKm: Double?): String = when {
    distanceKm == null -> "거리 정보 없음"
    distanceKm < 1 -> "${(distanceKm * 1000).toInt()}m"
    else -> String.format(Locale.KOREA, "%.1fkm", distanceKm)
}

enum class MapViewportActionKind { ZOOM_IN, ZOOM_OUT, NORTH }
data class MapViewportAction(val id: Long, val kind: MapViewportActionKind)
