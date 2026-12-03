package com.example.milipercent.ui.social

import com.example.milipercent.data.local.BenefitSourceType
import com.example.milipercent.model.Benefit
import com.example.milipercent.model.BenefitStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class HomeCategoryCountsTest {
    @Test fun canonicalLabelsAndCallbackKeysMatchWithoutPrototypeOnlyGroups() {
        assertEquals(listOf("음식", "카페", "병원", "미용·뷰티", "문화·여가", "숙박", "기타", "전체"), homeCategories.map { it.category })
        assertEquals(homeCategories.map { it.category }, homeCategories.map { it.label })
        assertFalse(homeCategories.any { it.category == "놀이공원" || it.category == "교통·복지" })
    }

    @Test fun allTileIsAggregateNotAnInventedDatabaseCategory() {
        val counts = mapOf("음식" to 2, "기타" to 3)
        assertEquals(5, homeCategoryTileCount(counts, "전체"))
        assertEquals(3, homeCategoryTileCount(counts, "기타"))
        assertEquals(0, homeCategoryTileCount(counts, "병원"))
    }

    @Test fun aRealAdditionalDatabaseKeyIsRetainedExactly() {
        val row = Benefit("extra", "시설", "서울", null, null, "체육시설", "할인", "확인 필요", null, null, null, null, BenefitSourceType.LOCAL_GOV, "지자체", null, null, BenefitStatus.ACTIVE, null)
        assertEquals("체육시설", homeCategoriesFor(listOf(row)).first { it.category == "체육시설" }.label)
        assertFalse(homeCategoriesFor(listOf(row.copy(status = BenefitStatus.ENDED))).any { it.category == "체육시설" })
    }

    @Test fun countsReflectRegisteredDataWithoutGuessingDiscountsOrCountingEndedRows() {
        val base = Benefit("a", "식당", "서울", null, null, "음식", "할인", "방문 전 문의", null, null, null, null, BenefitSourceType.LOCAL_GOV, "지자체", null, null, BenefitStatus.NEEDS_VERIFICATION, null)
        val rows = listOf(base, base.copy(id = "b", category = "카페"), base.copy(id = "c", status = BenefitStatus.ENDED))
        assertEquals(mapOf("음식" to 1, "카페" to 1), homeCategoryCounts(rows))
        assertEquals(emptyMap<String, Int>(), homeCategoryCounts(emptyList()))
    }
}
