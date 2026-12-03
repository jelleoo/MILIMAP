package com.example.milipercent.ui.social

import com.example.milipercent.data.local.BenefitSourceType
import com.example.milipercent.model.Benefit
import com.example.milipercent.model.BenefitStatus
import com.example.milipercent.ui.BenefitListItem
import org.junit.Assert.assertEquals
import org.junit.Test

class CatalogPresentationTest {
    @Test fun sourceAndStatusAreIndependentAndEndedIsNeverOffered() {
        val rows = listOf(row("mma", source = BenefitSourceType.MMA_API), row("gov"), row("review", source = BenefitSourceType.MMA_API, status = BenefitStatus.NEEDS_VERIFICATION), row("ended", status = BenefitStatus.ENDED))
        assertEquals(listOf("mma", "review"), catalogItems(rows, true, false).map { it.benefit.id })
        assertEquals(listOf("mma"), catalogItems(rows, true, true).map { it.benefit.id })
        assertEquals(listOf("gov", "mma"), catalogItems(rows, false, true).map { it.benefit.id })
    }

    @Test fun ratesDoNotInferMaximumsOrFreeOffers() {
        val rows = listOf(row("unknown", "최대 80%"), row("low", "5% 할인"), row("high", "20% 할인"))
        assertEquals(listOf("high", "low", "unknown"), catalogItems(rows, false, false, CatalogSort.DISCOUNT).map { it.benefit.id })
    }

    @Test fun unknownDistanceIsLastAndNameSortingIsExplicit() {
        val rows = listOf(row("a").copy(distanceKm = null), row("b").copy(distanceKm = .2), row("c").copy(distanceKm = .1))
        assertEquals(listOf("c", "b", "a"), catalogItems(rows, false, false).map { it.benefit.id })
        assertEquals(listOf("a", "b", "c"), catalogItems(rows, false, false, CatalogSort.NAME).map { it.benefit.id })
    }

    @Test fun categoryCountsIncludeInactiveCategoriesWithinProvidedScope() {
        val rows = listOf(row("food"), row("cafe").let { it.copy(benefit = it.benefit.copy(category = "카페")) })
        assertEquals(mapOf("전체" to 2, "음식" to 1, "카페" to 1), catalogCategoryCounts(rows))
    }

    @Test fun requirementDoesNotInventAnAuthenticationMethod() {
        val row = row("blank")
        assertEquals("방문 전 적용 대상과 이용 조건을 확인해 주세요.", catalogRequirement(row))
        assertEquals("휴가증 · 평일", catalogRequirement(row.copy(benefit = row.benefit.copy(verificationMethod = "휴가증", usageCondition = "평일"))))
    }

    private fun row(id: String, description: String = "혜택 문의", source: BenefitSourceType = BenefitSourceType.LOCAL_GOV, status: BenefitStatus = BenefitStatus.ACTIVE) = BenefitListItem(
        Benefit(id, id, "서울특별시 중구", 37.5665, 126.978, "음식", "할인", description, null, null, null, null, source, "지자체 자료", null, null, status, "중구"), .12)
}
