package com.example.milipercent.ui

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.milipercent.data.local.BenefitSourceType
import com.example.milipercent.data.social.ReviewSummary
import com.example.milipercent.data.social.SharedReview
import com.example.milipercent.model.Benefit
import com.example.milipercent.model.BenefitStatus
import com.example.milipercent.ui.social.FigmaBenefitDetail
import com.example.milipercent.ui.social.SharedContentState
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** UI-only fixtures, no real accounts, photos, phone calls or external server writes. */
@RunWith(AndroidJUnit4::class)
class FigmaBenefitDetailTest {
    @get:Rule val compose = createComposeRule()
    private val row = Benefit("fixture", "검증용 혜택 식당", "서울특별시 중구 검증 주소", 37.5665, 126.978, "음식", "할인", "현역 장병 식사 10% 할인", "02-1234-5678", "현역 장병 본인", "평일 점심 · 중복 할인 불가", "휴가증 확인", BenefitSourceType.LOCAL_GOV, "지자체 공식 자료", null, "2026-12-01", BenefitStatus.ACTIVE, "중구")
    private val benefit = mutableStateOf(row)
    private val state = mutableStateOf(SharedContentState())
    private val favorite = mutableStateOf(false)
    private val actions = mutableMapOf<String, Int>()
    private fun record(key: String) { actions[key] = (actions[key] ?: 0) + 1 }
    private fun scroll(tag: String) { compose.onNodeWithTag("detail_content").performScrollToNode(hasTestTag(tag)) }
    private fun show(b: Benefit = row, shared: SharedContentState = SharedContentState(), distance: Double? = .15) {
        benefit.value = b; state.value = shared
        compose.setContent { MilitaryBenefitTheme { FigmaBenefitDetail(benefit.value, state.value, favorite.value, distance,
            onBack = { record("back") }, onFavorite = { record("favorite"); favorite.value = !favorite.value }, onCall = { record("call") },
            onMap = { record("map") }, onShare = { record("share") }, onReviews = { record("reviews") }, onReport = { record("report") },
            onRequestPhoto = { record("photo") }, onRequestReviewPhoto = { record("reviewPhoto") },
            mapPreview = { modifier -> Box(modifier.testTag("detail_preview_fixture")) }) } }
    }

    @Test fun originalHeroAndOfferUseRealFieldsAndWantedSans() {
        show()
        compose.onNodeWithTag("detail_hero").assertIsDisplayed()
        compose.onNodeWithTag("detail_content").performScrollToNode(hasTestTag("detail_offer"))
        compose.onNodeWithText(row.benefitDescription).assertIsDisplayed()
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        File(InstrumentationRegistry.getInstrumentation().targetContext.filesDir, "detail-fixture-offer.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        compose.runOnIdle { assertEquals(1, actions["photo"]) }
    }

    @Test fun stickyActionsRemainAvailableAfterScrollingAndFavoriteIsImmediate() {
        show()
        scroll("detail_reviews")
        compose.onNodeWithTag("detail_favorite").assertIsDisplayed().assertIsNotSelected().performClick()
        compose.onNodeWithTag("detail_favorite").assertIsSelected()
        compose.onNodeWithText("저장됨").assertIsDisplayed()
        compose.onNodeWithTag("detail_map").assertIsDisplayed().performClick()
        compose.onNodeWithTag("navigate_back").performClick()
        compose.runOnIdle { assertEquals(1, actions["favorite"]); assertEquals(1, actions["map"]); assertEquals(1, actions["back"]) }
    }

    @Test fun phoneIsDisabledWhenMissingAndExistingCallRouteStillWorks() {
        show(row.copy(phone = null))
        compose.onNodeWithTag("detail_call").assertIsNotEnabled()
        compose.runOnIdle { benefit.value = row }
        compose.onNodeWithTag("detail_call").performClick()
        compose.runOnIdle { assertEquals(1, actions["call"]) }
    }

    @Test fun sourceDoesNotBecomeCertificationHoursPartnershipOrPrototypePerks() {
        show()
        compose.onAllNodesWithText("지자체 공식 자료").onFirst().assertIsDisplayed()
        compose.onNodeWithText("병무청 나라사랑가게 공식인증").assertDoesNotExist()
        compose.onNodeWithText("제휴 3년차").assertDoesNotExist()
        compose.onNodeWithText("오늘 정상영업 · 21:30 라스트오더").assertDoesNotExist()
        compose.onNodeWithText("군 장병 전 메뉴 20% 즉시 할인").assertDoesNotExist()
        compose.onNodeWithText("1,248").assertDoesNotExist()
        compose.onNodeWithText("‹ 뒤로").assertDoesNotExist()
    }

    @Test fun missingInformationAndCoordinatesStayHonestWithoutBlockingMapSearch() {
        show(row.copy(address = "", latitude = null, longitude = null, eligibleTarget = null, verificationMethod = null, usageCondition = null, lastVerifiedAt = null), distance = null)
        scroll("detail_eligibility")
        compose.onNodeWithText("휴가증 확인").assertDoesNotExist()
        scroll("detail_location")
        compose.onNodeWithText("좌표가 아직 없어 지도 미리보기를 표시할 수 없어요").assertIsDisplayed()
        compose.onNodeWithTag("detail_preview_fixture").assertDoesNotExist()
        compose.onNodeWithTag("detail_map").performClick()
        compose.runOnIdle { assertEquals(1, actions["map"]) }
    }

    @Test fun realReviewSummaryAndExistingListAndWriteRoutesArePreserved() {
        val review = SharedReview("one", row.id, "fixture-user", 4, "실제 서버가 아닌 검증 전용 후기입니다.", "2026-12-01", "식사 할인", displayName = "검증용 전우")
        show(shared = SharedContentState(summaries = mapOf(row.id to ReviewSummary(row.id, 1, 4.0)), reviews = mapOf(row.id to listOf(review))))
        compose.onNodeWithText("후기 1개").assertIsDisplayed()
        scroll("detail_reviews")
        compose.onNodeWithText("검증용 전우").assertIsDisplayed()
        compose.onNodeWithTag("detail_write_review").performClick()
        compose.onNodeWithTag("detail_all_reviews").performClick()
        compose.runOnIdle { assertEquals(2, actions["reviews"]) }
    }

    @Test fun loadingEmptyReviewsAndEndedStatusDoNotInventPositiveClaims() {
        show(row.copy(status = BenefitStatus.ENDED, latitude = Double.NaN), SharedContentState(busy = true))
        compose.onNodeWithText("이용 가능").assertDoesNotExist()
        scroll("detail_reviews")
        compose.onNodeWithText("후기를 확인하고 있어요…").assertIsDisplayed()
        compose.runOnIdle { state.value = SharedContentState() }
        compose.onNodeWithText("저장된 후기가 없어요. 연결 상태를 확인하거나 첫 후기를 남겨주세요.").assertIsDisplayed()
    }

    @Test fun shareReportAndRealLocationRemainReachable() {
        show()
        compose.onNodeWithTag("detail_share").performClick()
        scroll("detail_location")
        compose.onNodeWithTag("detail_preview_fixture").assertExists()
        compose.onNodeWithTag("detail_location_open").performClick()
        scroll("detail_report")
        compose.onNodeWithTag("detail_report").performClick()
        compose.runOnIdle { assertEquals(1, actions["share"]); assertEquals(1, actions["map"]); assertEquals(1, actions["report"]) }
    }

    @Test fun chosenFontCoversAllMaterialTypographyRoles() {
        var checked = false
        compose.setContent { MilitaryBenefitTheme {
            val t = MaterialTheme.typography
            assertTrue(listOf(t.displayLarge, t.displayMedium, t.displaySmall, t.headlineLarge, t.headlineMedium, t.headlineSmall, t.titleLarge, t.titleMedium, t.titleSmall, t.bodyLarge, t.bodyMedium, t.bodySmall, t.labelLarge, t.labelMedium, t.labelSmall).all { it.fontFamily == WantedSans })
            checked = true
            Text("군 장병 혜택 · Wanted Sans")
        } }
        compose.runOnIdle { assertTrue(checked) }
    }
}
