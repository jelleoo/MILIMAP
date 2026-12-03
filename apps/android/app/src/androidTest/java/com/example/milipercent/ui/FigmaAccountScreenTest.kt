package com.example.milipercent.ui

import android.graphics.Bitmap
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.milipercent.data.social.BenefitReport
import com.example.milipercent.data.social.SharedReview
import com.example.milipercent.data.social.SharedUser
import com.example.milipercent.data.social.SocialValidation
import com.example.milipercent.model.LocalUser
import com.example.milipercent.ui.social.FigmaAccountScreen
import com.example.milipercent.ui.social.SharedContentState
import java.io.File
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** In-memory view state and callback probes only; no real accounts or server mutations. */
@RunWith(AndroidJUnit4::class)
class FigmaAccountScreenTest {
    @get:Rule val compose = createComposeRule()
    private val user = SharedUser("fixture", "fixture@example.invalid", "검증용 전우")
    private val signed = SharedContentState(user = user, configured = true, favorites = setOf("one", "not-cached"),
        myReviews = listOf(SharedReview("review", "one", "fixture", 4, "검증 전용 후기입니다.", "2026-01-01")),
        reports = listOf(BenefitReport("report", "검증 전용 업소", "검증 전용", "ERROR", "IN_REVIEW")))
    private val state = mutableStateOf(signed)
    private val actions = mutableMapOf<String, Int>()
    private var login: Pair<String, String>? = null
    private var registration: List<String>? = null
    private fun record(action: String) { actions[action] = (actions[action] ?: 0) + 1 }

    private fun show(value: SharedContentState = signed, localAdmin: Boolean = false) {
        state.value = value
        compose.setContent { MilitaryBenefitTheme { FigmaAccountScreen(
            MiliSpotUiState(user = if (localAdmin) LocalUser(1, "local@example.invalid", "기기 관리자", true) else null), state.value,
            onLogin = { email, password -> login = email to password }, onRegister = { email, name, password, type -> registration = listOf(email, name, password, type) },
            onLogout = { record("logout") }, onRefresh = { record("refresh") }, onLegacy = { record("legacy") }, onSaved = { record("saved") },
            onMyReviews = { record("reviews") }, onReports = { record("reports") }, onSettings = { record("settings") }, onAdmin = { record("admin") }, onNotifications = { record("notifications") },
        ) } }
    }

    private fun click(tag: String) { compose.onNodeWithTag(tag).performScrollTo().performClick() }

    @Test fun profileAndSummaryUseActualStateAndKeepAllActivityRoutes() {
        show()
        compose.onNodeWithText("충성! 검증용 전우님").assertIsDisplayed()
        compose.onNodeWithText("fixture@example.invalid").assertIsDisplayed()
        assertTrue(compose.onNodeWithTag("account_summary_saved").fetchSemanticsNode().config[SemanticsProperties.Text].any { it.text == "2" })
        compose.onNodeWithText("충성! 이진호님").assertDoesNotExist()
        compose.onNodeWithText("D-142").assertDoesNotExist()
        val image = compose.onRoot().captureToImage().asAndroidBitmap()
        File(InstrumentationRegistry.getInstrumentation().targetContext.filesDir, "account-fixture.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        click("account_summary_saved"); click("account_summary_reviews"); click("account_summary_reports")
        click("account_saved"); click("account_reviews"); click("account_reports")
        compose.runOnIdle { assertEquals(2, actions["saved"]); assertEquals(2, actions["reviews"]); assertEquals(2, actions["reports"]) }
    }

    @Test fun localAdministratorDoesNotGainServerAdministration() {
        show(localAdmin = true)
        compose.onNodeWithTag("account_admin").assertDoesNotExist()
        click("account_legacy")
        compose.runOnIdle { assertEquals(1, actions["legacy"]); assertEquals(null, actions["admin"]) }
    }

    @Test fun serverAdministratorKeepsItsExistingManagementRoute() {
        show(signed.copy(user = user.copy(isAdmin = true)))
        click("account_admin")
        compose.runOnIdle { assertEquals(1, actions["admin"]) }
    }

    @Test fun identityAndCouponsExplainThatTheyAreNotIssued() {
        show()
        click("account_identity_info")
        compose.onNodeWithText("연동 준비 중").assertIsDisplayed()
        compose.onNodeWithText("군인 신원 인증·모바일 신분증·쿠폰은 아직 연동되지 않았습니다. 이 화면은 신분증이 아니며 쿠폰을 발급하지 않습니다.").assertIsDisplayed()
        compose.onNodeWithText("확인").performClick()
        click("account_coupon_info")
        compose.onNodeWithText("연동 준비 중").assertIsDisplayed()
    }

    @Test fun loginKeepsMaskedInputCallbackAndClearsTheSubmittedPassword() {
        show(SharedContentState(configured = true))
        compose.onNodeWithTag("account_email").performScrollTo().performTextReplacement("fixture@example.invalid")
        compose.onNodeWithTag("account_password").performScrollTo().performTextReplacement("testpass123")
        assertTrue(compose.onNodeWithTag("account_password").fetchSemanticsNode().config.contains(SemanticsProperties.Password))
        click("account_submit")
        compose.runOnIdle { assertEquals("fixture@example.invalid" to "testpass123", login) }
        assertEquals("", compose.onNodeWithTag("account_password").fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
    }

    @Test fun signupKeepsConsentMilitarySelectionAndExistingCallbackOrder() {
        show(SharedContentState(configured = true))
        click("account_toggle")
        compose.onNodeWithText("간편 회원가입").assertExists()
        compose.onNodeWithTag("account_email").performScrollTo().performTextReplacement("fixture@example.invalid")
        compose.onNodeWithTag("account_name").performScrollTo().performTextReplacement("검증 닉네임")
        compose.onNodeWithTag("account_password").performScrollTo().performTextReplacement("testpass123")
        compose.onNodeWithTag("account_submit").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("사회복무요원").performScrollTo().performClick()
        click("account_privacy")
        compose.onNodeWithText("가입 전 개인정보 안내").assertIsDisplayed()
        compose.onNodeWithText("확인").performClick()
        click("account_consent")
        click("account_submit")
        compose.runOnIdle { assertEquals(listOf("fixture@example.invalid", "검증 닉네임", "testpass123", "SOCIAL_SERVICE"), registration) }
    }

    @Test fun unconfiguredServerDoesNotPretendToSignInAndLegacyRemainsAvailable() {
        show(SharedContentState(configured = false))
        compose.onNodeWithTag("account_submit").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("공유 서버 연결 설정이 필요합니다. 지도 탐색과 기존 기기 계정은 계속 사용할 수 있어요.").assertExists()
        click("account_legacy")
        compose.runOnIdle { assertEquals(1, actions["legacy"]); assertEquals(null, login) }
    }

    @Test fun busyStatePreservesDuplicateActionGuards() {
        show(signed.copy(busy = true))
        compose.onNodeWithTag("account_refresh").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithTag("account_logout").performScrollTo().assertIsNotEnabled()
        compose.runOnIdle { state.value = SharedContentState(configured = true, busy = true) }
        compose.onNodeWithTag("account_submit").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithTag("account_toggle").assertIsNotEnabled()
    }

    @Test fun dateSettingsRefreshLogoutAndNotificationsAreStillReachable() {
        show(signed.copy(preferences = JsonObject(mapOf("discharge" to JsonPrimitive(SocialValidation.today())))))
        compose.onNodeWithText("D-DAY").assertIsDisplayed()
        click("account_dday"); click("account_settings"); click("account_refresh"); click("account_logout")
        compose.onNodeWithTag("map_notifications").performClick()
        compose.runOnIdle { assertEquals(2, actions["settings"]); assertEquals(1, actions["refresh"]); assertEquals(1, actions["logout"]); assertEquals(1, actions["notifications"]) }
    }
}
