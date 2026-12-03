package com.example.milipercent.ui.social

import com.example.milipercent.data.local.BenefitSourceType
import com.example.milipercent.model.BenefitStatus
import com.example.milipercent.ui.BenefitListItem
import com.example.milipercent.ui.map.mapDiscountPercent

internal enum class CatalogSort(val label: String) {
    DISTANCE("거리순"), NAME("이름순"), DISCOUNT("할인율순"),
}

/** Presentation-only filters. No inferred partnership, free offers, or recommendation scores. */
internal fun catalogItems(
    items: List<BenefitListItem>,
    officialOnly: Boolean,
    activeOnly: Boolean,
    sort: CatalogSort = CatalogSort.DISTANCE,
): List<BenefitListItem> {
    val filtered = items.filter {
        it.benefit.status != BenefitStatus.ENDED &&
            (!officialOnly || it.benefit.sourceType == BenefitSourceType.MMA_API) &&
            (!activeOnly || it.benefit.status == BenefitStatus.ACTIVE)
    }
    val byDistance = compareBy<BenefitListItem> { it.distanceKm ?: Double.POSITIVE_INFINITY }
        .thenBy { it.benefit.name }.thenBy { it.benefit.id }
    return filtered.sortedWith(when (sort) {
        CatalogSort.DISTANCE -> byDistance
        CatalogSort.NAME -> compareBy<BenefitListItem> { it.benefit.name }.thenBy { it.benefit.id }
        CatalogSort.DISCOUNT -> compareByDescending<BenefitListItem> {
            mapDiscountPercent(it.benefit.benefitDescription) ?: -1
        }.then(byDistance)
    })
}

internal fun catalogCategoryCounts(items: List<BenefitListItem>): Map<String, Int> =
    items.groupingBy { it.benefit.category }.eachCount() + ("전체" to items.size)

internal fun catalogRequirement(item: BenefitListItem): String =
    listOfNotNull(item.benefit.verificationMethod?.trim()?.takeIf(String::isNotEmpty),
        item.benefit.usageCondition?.trim()?.takeIf(String::isNotEmpty))
        .distinct().joinToString(" · ").ifBlank { "방문 전 적용 대상과 이용 조건을 확인해 주세요." }
