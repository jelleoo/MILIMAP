package com.example.milipercent.ui.social

import com.example.milipercent.data.local.BenefitSourceType
import com.example.milipercent.model.Benefit
import com.example.milipercent.model.BenefitStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DetailPresentationTest {
    private val b = Benefit("id", "업소", "서울", 37.5, 127.0, "음식", "우대", "확인 필요", null, null, null, null, BenefitSourceType.MMA_API, "나라사랑가게", null, null, BenefitStatus.NEEDS_VERIFICATION, null)
    @Test fun validPairCanBeDisplayedWithoutClaimingPoiVerification() { assertTrue(detailHasCoordinates(b)) }
    @Test fun incompletePairIsNeverPlacedOnAMap() { assertFalse(detailHasCoordinates(b.copy(latitude = null))); assertFalse(detailHasCoordinates(b.copy(longitude = null))) }
    @Test fun invalidAndNonFiniteCoordinatesDoNotReachTheSdk() { for (bad in listOf(Double.NaN, Double.POSITIVE_INFINITY, 1000.0, -1000.0)) { assertFalse(detailHasCoordinates(b.copy(latitude = bad))); assertFalse(detailHasCoordinates(b.copy(longitude = bad))) } }
    @Test fun statusOnlyReflectsTheStoredStatus() { assertEquals("확인 필요", detailStatus(BenefitStatus.NEEDS_VERIFICATION)); assertEquals("종료", detailStatus(BenefitStatus.ENDED)); assertEquals("이용 가능", detailStatus(BenefitStatus.ACTIVE)) }
}
