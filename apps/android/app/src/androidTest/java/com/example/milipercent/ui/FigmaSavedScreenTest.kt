package com.example.milipercent.ui

import android.graphics.Bitmap
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.milipercent.data.local.BenefitSourceType
import com.example.milipercent.model.Benefit
import com.example.milipercent.model.BenefitStatus
import com.example.milipercent.ui.social.FigmaSavedScreen
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** In-memory UI fixtures only. No account creation or production favorite writes. */
@RunWith(AndroidJUnit4::class)
class FigmaSavedScreenTest {
    @get:Rule val compose = createComposeRule()
    private val unknown = Benefit("unknown", "가나다 검증 업소", "서울특별시 중구", null, null, "병원", "우대", "업소별 적용 내용은 방문 전 확인", null, "현역 군인", null, null, BenefitSourceType.MMA_API, "나라사랑가게", null, null, BenefitStatus.NEEDS_VERIFICATION, "중구")
    private val known = unknown.copy(id = "known", name = "하나 검증 식당", latitude = 37.5665, longitude = 126.978, category = "음식", benefitDescription = "현역 군인 10% 할인", usageCondition = "평일", verificationMethod = "휴가증", sourceType = BenefitSourceType.LOCAL_GOV, sourceLabel = "지자체 자료", status = BenefitStatus.ACTIVE)
    private val rows = mutableStateOf(listOf(BenefitListItem(unknown, null), BenefitListItem(known, .12)))
    private var opened: String? = null
    private var removed: String? = null
    private var logins = 0
    private var maps = 0
    private var reports = 0
    private var admins = 0

    private fun show(guest: Boolean = false, empty: Boolean = false, loading: Boolean = false, unavailable: Int = 0, admin: Boolean = false) {
        if (guest || empty || loading) rows.value = emptyList()
        compose.setContent { MilitaryBenefitTheme { FigmaSavedScreen(
            core = MiliSpotUiState(isLoading = loading), items = rows.value, isSignedIn = !guest, isLegacy = false, isAdmin = admin,
            isLoading = loading, unavailableCount = unavailable, unread = false, onOpen = { opened = it },
            onRemove = { id -> removed = id; rows.value = rows.value.filterNot { it.benefit.id == id } },
            onLogin = { logins++ }, onMap = { maps++ }, onReport = { reports++ }, onAdmin = { admins++ }, onNotifications = {}, onPreset = {}, onCurrentLocation = {},
        ) } }
    }

    @Test fun guestHasAnHonestLoginRouteAndNoSampleSavedStores() {
        show(guest = true)
        compose.onNodeWithText("로그인하고 혜택을 모아 보세요").assertIsDisplayed()
        compose.onNodeWithText("총 0개의 저장된 혜택").assertIsDisplayed()
        compose.onNodeWithText("카우디치과의원").assertDoesNotExist()
        compose.onNodeWithTag("saved_login").performClick()
        compose.runOnIdle { assertEquals(1, logins) }
    }

    @Test fun existingRowsKeepDetailsAndImmediateUnfavorite() {
        show()
        compose.onNodeWithTag("saved_card_known").performClick()
        compose.runOnIdle { assertEquals("known", opened) }
        compose.onNodeWithTag("saved_remove_known").performClick()
        compose.onNodeWithTag("saved_card_known").assertDoesNotExist()
        compose.onNodeWithTag("saved_card_unknown").assertIsDisplayed()
        compose.runOnIdle { assertEquals("known", removed) }
    }

    @Test fun missingCoordinatesKeepTheRecordAndReportsDoNotGrantAdminAccess() {
        show()
        compose.onNodeWithTag("saved_report_unknown").performClick()
        compose.runOnIdle { assertEquals(1, reports) }
        compose.onNodeWithTag("saved_admin").performClick()
        compose.onNodeWithText("운영팀 등록은 관리자 전용이에요. 일반 사용자는 혜택 제보로 새 혜택이나 정보 오류를 알려 주세요.").assertIsDisplayed()
        compose.runOnIdle { assertEquals(0, admins) }
        compose.onNodeWithText("확인").performClick()
        compose.onNodeWithTag("saved_report").performClick()
        compose.runOnIdle { assertEquals(2, reports) }
    }

    @Test fun sortingMatchesActualFieldsAndOriginalCardDesign() {
        show()
        assertTrue(compose.onNodeWithTag("saved_card_known").fetchSemanticsNode().boundsInRoot.top < compose.onNodeWithTag("saved_card_unknown").fetchSemanticsNode().boundsInRoot.top)
        compose.onNodeWithTag("saved_sort").performClick()
        compose.onNodeWithTag("saved_sort_NAME").performClick()
        assertTrue(compose.onNodeWithTag("saved_card_unknown").fetchSemanticsNode().boundsInRoot.top < compose.onNodeWithTag("saved_card_known").fetchSemanticsNode().boundsInRoot.top)
        compose.onNodeWithText("최근 찜한 순").assertDoesNotExist()
        compose.onNodeWithText("강남역 11번 출구 120m").assertDoesNotExist()
        val image = compose.onRoot().captureToImage().asAndroidBitmap()
        File(InstrumentationRegistry.getInstrumentation().targetContext.filesDir, "saved-fixture.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun signedInEmptyStateKeepsDiscoveryAndAuthorizedAdminRoute() {
        show(empty = true, admin = true)
        compose.onNodeWithText("아직 찜한 혜택이 없어요").assertIsDisplayed()
        compose.onNodeWithTag("saved_find").performClick()
        compose.onNodeWithTag("saved_admin").performClick()
        compose.runOnIdle { assertEquals(1, maps); assertEquals(1, admins) }
    }

    @Test fun missingCachedInformationDoesNotPretendThereAreNoFavorites() {
        show(empty = true, unavailable = 1)
        compose.onNodeWithText("저장한 혜택 1곳의 상세정보가 아직 이 기기에 없어요. 찜은 삭제되지 않았습니다.").assertIsDisplayed()
        compose.onNodeWithText("아직 찜한 혜택이 없어요").assertDoesNotExist()
        compose.onNodeWithText("총 1개의 저장된 혜택").assertIsDisplayed()
    }

    @Test fun loadingDoesNotFlashAZeroOrGuestLoginState() {
        show(guest = true, loading = true)
        compose.onNodeWithTag("saved_login").assertDoesNotExist()
        compose.onNodeWithText("총 0개의 저장된 혜택").assertDoesNotExist()
    }
}
