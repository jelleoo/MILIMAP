package com.example.milipercent.ui.social

import com.example.milipercent.data.local.BenefitSourceType
import com.example.milipercent.model.Benefit
import com.example.milipercent.model.BenefitStatus
import com.example.milipercent.model.GeoPoint
import com.example.milipercent.ui.BenefitListItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SavedPresentationTest {
    private val origin = GeoPoint(37.5665, 126.978)
    private val row = Benefit("saved", "가게", "서울특별시 중구", 37.5665, 126.978, "음식", "할인", "확인 필요", null, null, null, null, BenefitSourceType.LOCAL_GOV, "지자체", null, null, BenefitStatus.ACTIVE, "중구")

    @Test fun membershipIsAccountSpecificAndNeverUsesDiscoveryFilters() {
        val rows = listOf(row, row.copy(id = "other", category = "카페"), row.copy(id = "far", latitude = 38.0))
        assertEquals(listOf("saved", "far"), cloudSavedItems(rows, setOf("saved", "far"), origin).map { it.benefit.id })
    }

    @Test fun endedAndMissingCoordinatesAreNotSilentlyRemoved() {
        val ended = row.copy(status = BenefitStatus.ENDED, latitude = null, longitude = null)
        val projected = cloudSavedItems(listOf(ended), setOf("saved"), origin)
        assertEquals(ended, projected.single().benefit)
        assertNull(projected.single().distanceKm)
        assertEquals(projected, savedPresentationItems(projected, SavedSort.DISTANCE))
    }

    @Test fun sortingIsExplicitAndUnknownDistancesAreLast() {
        val rows = listOf(BenefitListItem(row, null), BenefitListItem(row.copy(id = "near", name = "하나"), .1))
        assertEquals(listOf("near", "saved"), savedPresentationItems(rows, SavedSort.DISTANCE).map { it.benefit.id })
        assertEquals(listOf("saved", "near"), savedPresentationItems(rows, SavedSort.NAME).map { it.benefit.id })
    }

    @Test fun missingBusinessRecordNeverDeletesAFavoriteOrCreatesAPseudoBusiness() {
        val favorites = setOf("saved", "not-cached")
        assertEquals(1, cloudSavedItems(listOf(row), favorites, origin).size)
        assertEquals(setOf("saved", "not-cached"), favorites)
        assertEquals(emptyList<BenefitListItem>(), cloudSavedItems(listOf(row), emptySet(), origin))
    }
}
