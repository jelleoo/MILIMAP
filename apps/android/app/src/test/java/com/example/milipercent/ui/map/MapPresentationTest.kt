package com.example.milipercent.ui.map

import com.example.milipercent.data.local.BenefitSourceType
import com.example.milipercent.model.Benefit
import com.example.milipercent.model.BenefitStatus
import com.example.milipercent.ui.BenefitListItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MapPresentationTest {
    @Test fun onlyUnambiguousActualPercentageGetsNumericMarker() {
        assertEquals("10%", markerBenefitLabel("군인 10% 할인"))
        listOf("우대 혜택", "최대 20%", "10~20%", "5% 또는 10%", "0%", "150%", "7.5%", "20% 이상").forEach {
            assertNull(it, mapDiscountPercent(it))
            assertEquals("혜택", markerBenefitLabel(it))
        }
    }

    @Test fun sourceFilterNeverLabelsOtherOfficialSourcesAsMma() {
        val items = listOf(row("mma", "10%", BenefitSourceType.MMA_API), row("gov", "20%", BenefitSourceType.LOCAL_GOV))
        assertEquals(listOf("mma"), mapPresentationItems(items, true, false).map { it.benefit.id })
        assertEquals("지자체 자료", mapSourceLabel(items.last().benefit))
    }

    @Test fun discountSortKeepsUnknownsButDoesNotInventRates() {
        val rows = listOf(row("unknown", "업소 문의"), row("low", "5%"), row("range", "최대 50%"), row("high", "20%"))
        assertEquals(listOf("high", "low", "range", "unknown"), mapPresentationItems(rows, false, true).map { it.benefit.id })
        assertEquals(rows, mapPresentationItems(rows, false, false))
    }

    @Test fun distanceNeverFabricatesMissingCoordinates() {
        assertEquals("거리 정보 없음", mapDistanceLabel(null))
        assertEquals("120m", mapDistanceLabel(.12))
        assertEquals("1.2km", mapDistanceLabel(1.2))
        assertNull(row("none", "10%").benefit.copy(latitude = null).toMapItemOrNull())
    }

    @Test fun changedBenefitBadgeInvalidatesSignatureAndOnlyItsMarker() {
        val before = row("a", "5%").benefit.toMapItemOrNull()!!
        val after = before.copy(benefitLabel = "10%")
        assertNotEquals(markerSetSignature(listOf(before)), markerSetSignature(listOf(after)))
        assertEquals(listOf(after), computeMarkerDiff(mapOf(before.id to before), null, listOf(after), null).toUpdate)
    }

    private fun row(id: String, description: String, source: BenefitSourceType = BenefitSourceType.MANUAL_SEED) = BenefitListItem(
        Benefit(id, "테스트 $id", "서울특별시 중구", 37.5665, 126.978, "음식", "할인", description, null, null, null, null, source, "수집 자료", null, null, BenefitStatus.ACTIVE, "중구"), .12,
    )
}
