package com.example.milipercent.ui

import android.graphics.Bitmap
import android.os.Build
import android.view.accessibility.AccessibilityNodeInfo
import android.view.View
import android.view.ViewGroup
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.milipercent.MainActivity
import com.example.milipercent.ui.social.SocialViewModel
import com.naver.maps.map.CameraPosition
import com.naver.maps.map.CameraUpdate
import com.naver.maps.map.widget.CompassView
import java.io.File
import kotlin.math.abs
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Uses real bundled/API data. Does not sign in, register, post reviews, or mutate server data. */
@RunWith(AndroidJUnit4::class)
class RuntimeSmokeTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val report = JSONObject()

    @Test fun guestDiscoverySearchLocationAndDetails() {
        assumeTrue("Run only on a disposable emulator", Build.HARDWARE.contains("ranchu") || Build.FINGERPRINT.contains("generic"))
        dismissObservedSystemUiDialog()
        val vm = ViewModelProvider(compose.activity)[MiliSpotViewModel::class.java]
        val social = ViewModelProvider(compose.activity)[SocialViewModel::class.java]
        compose.waitUntil(30_000) { !social.state.value.busy }
        assumeTrue("Never run guest mutation checks in a signed-in session", social.state.value.user == null)
        try {
            // A fresh Room DB emits an empty list before the asynchronous bundled seed install.
            compose.waitUntil(60_000) { !vm.uiState.value.isLoading && vm.uiState.value.benefits.isNotEmpty() }
            val initial = vm.uiState.value
            report.put("benefits", initial.benefits.size)
            report.put("withCoordinates", initial.benefits.count { it.latitude != null && it.longitude != null })
            assertTrue("Real benefits must load", initial.benefits.isNotEmpty())
            compose.onNodeWithTag("tab_map").assertIsSelected()
            report.put("mapFirst", true)

            compose.onNodeWithTag("current_location").performClick()
            compose.waitUntil(30_000) {
                val state = vm.uiState.value
                state.currentLocation != null && !state.isLocationFocusPending && !state.isLocationSearchPending &&
                    state.visibleBenefits.isNotEmpty() && state.mapBenefits.isNotEmpty()
            }
            val located = vm.uiState.value
            val location = requireNotNull(located.currentLocation)
            report.put("nearbyBenefits", located.visibleBenefits.size).put("markers", located.mapBenefits.size)
            assertTrue("Device GPS must match the injected public test point", abs(location.latitude - 37.5665) < 0.01 && abs(location.longitude - 126.9780) < 0.01)
            report.put("mockLatitude", location.latitude).put("mockLongitude", location.longitude)
            assertTrue("Nearby markers must not be empty", located.mapBenefits.isNotEmpty())
            assertTrue("Nearby benefit list must not be empty", located.visibleBenefits.isNotEmpty())
            report.put("currentLocation", true)
            compose.waitUntil(10_000) { vm.uiState.value.lastCameraSnapshot != null }
            val zoomBefore = requireNotNull(vm.uiState.value.lastCameraSnapshot).zoom
            compose.onNodeWithTag("map_zoom_in").assertDoesNotExist()
            compose.onNodeWithTag("map_zoom_out").assertDoesNotExist()
            compose.onNodeWithTag("map_slot").performTouchInput {
                pinch(start0 = center + Offset(-40f, 0f), end0 = center + Offset(-115f, 0f),
                    start1 = center + Offset(40f, 0f), end1 = center + Offset(115f, 0f), durationMillis = 600)
            }
            compose.waitUntil(10_000) { (vm.uiState.value.lastCameraSnapshot?.zoom ?: 0.0) > zoomBefore + .5 }
            val zoomIn = requireNotNull(vm.uiState.value.lastCameraSnapshot).zoom
            compose.onNodeWithTag("map_slot").performTouchInput {
                pinch(start0 = center + Offset(-115f, 0f), end0 = center + Offset(-40f, 0f),
                    start1 = center + Offset(115f, 0f), end1 = center + Offset(40f, 0f), durationMillis = 600)
            }
            compose.waitUntil(10_000) { (vm.uiState.value.lastCameraSnapshot?.zoom ?: zoomIn) < zoomIn - .5 }
            report.put("nativePinchZoom", true)
            lateinit var compass: CompassView
            lateinit var compassButton: View
            compose.runOnUiThread {
                compass = requireNotNull(compose.activity.window.decorView.findViewWithTag("milispot_compass"))
                // The SDK wrapper stays visible; its actual clickable icon hides after north reset.
                compassButton = requireNotNull(clickableDescendant(compass))
                val map = requireNotNull(compass.map)
                val position = map.cameraPosition
                map.moveCamera(CameraUpdate.toCameraPosition(CameraPosition(position.target, position.zoom, 0.0, 40.0)))
            }
            compose.waitUntil(10_000) { var shown = false; compose.runOnUiThread { shown = compassButton.isShown && compassButton.isEnabled }; shown }
            compose.runOnUiThread { assertTrue("The actual compass icon must handle the click", compassButton.performClick()) }
            compose.waitUntil(10_000) { var reset = false; compose.runOnUiThread { reset = !compassButton.isShown && abs(requireNotNull(compass.map).cameraPosition.bearing) < .1 }; reset }
            report.put("nativeCompassAutoHides", true)
            capture("map")

            compose.onNodeWithTag("benefit_search").performTextReplacement("성수")
            compose.onNodeWithText("검색").performClick()
            compose.waitUntil(10_000) { vm.uiState.value.activeSearch == "성수" }
            report.put("search", true).put("searchResults", vm.uiState.value.visibleBenefits.size)
            capture("search")

            compose.onNodeWithTag("current_location").performClick()
            compose.waitUntil(15_000) { vm.uiState.value.activeSearch.isEmpty() && !vm.uiState.value.isLocationFocusPending }
            assertEquals("전체", vm.uiState.value.selectedCategory)
            report.put("returnClearsSearch", true)

            compose.onAllNodesWithText("카페", substring = true).onFirst().performClick()
            compose.waitUntil(10_000) { vm.uiState.value.selectedCategory == "카페" }
            assertTrue(vm.uiState.value.visibleBenefits.all { it.benefit.category == "카페" })
            report.put("category", true).put("cafeResults", vm.uiState.value.visibleBenefits.size)

            compose.onNodeWithTag("current_location").performClick()
            compose.waitUntil(15_000) { !vm.uiState.value.isLocationFocusPending }
            // Existing product contract intentionally preserves a chosen category.
            assertEquals("카페", vm.uiState.value.selectedCategory)
            report.put("returnPreservesCategory", true)
            compose.onNodeWithText("전체").performClick()
            compose.waitUntil(10_000) { vm.uiState.value.selectedCategory == "전체" && vm.uiState.value.visibleBenefits.isNotEmpty() }
            val item = vm.uiState.value.visibleBenefits.first()
            compose.onNodeWithTag("benefit_card_${item.benefit.id}").assertDoesNotExist()
            report.put("mapUnselectedHasNoCard", true)
            compose.runOnUiThread { vm.selectMapBenefit(item.benefit.id) }
            compose.onNodeWithTag("benefit_card_${item.benefit.id}").performClick()
            compose.onNodeWithTag("expanded_detail").assertExists()
            compose.onNodeWithText(item.benefit.name).assertExists()
            compose.onNodeWithTag("navigate_back").assertExists()
            compose.onNodeWithText("‹ 뒤로").assertDoesNotExist()
            report.put("detail", true).put("detailBusinessId", item.benefit.id)
            capture("detail")

            compose.onNodeWithTag("detail_favorite").performClick()
            compose.onNodeWithTag("expanded_account").assertExists()
            report.put("guestFavoriteRequiresLogin", true)
            capture("account")
            compose.waitUntil(45_000) { !social.state.value.busy }
            compose.onNodeWithText("처음이라면 회원가입").performClick()
            compose.onNodeWithText("간편 회원가입").assertExists()
            report.put("signupForm", true)
            capture("signup")

            compose.onNodeWithTag("tab_saved").performClick().assertIsSelected()
            compose.onNodeWithTag("benefit_catalog").assertExists()
            compose.onNodeWithTag("figma_saved").assertExists()
            compose.onNodeWithTag("saved_login").performClick()
            compose.onNodeWithTag("expanded_account").assertExists()
            compose.onNodeWithTag("tab_saved").performClick()
            compose.onNodeWithTag("saved_report").performClick()
            compose.onNodeWithTag("benefit_report").assertExists()
            compose.onNodeWithTag("navigate_back").performClick()
            compose.onNodeWithTag("figma_saved").assertExists()
            report.put("savedGuestLoginAndReport", true)
            capture("saved")
            report.put("savedTab", true)
            compose.onNodeWithTag("tab_home").performClick().assertIsSelected()
            compose.onNodeWithTag("expanded_home").assertExists()
            report.put("home", true)
            capture("home")
            // The expected guest-login Snackbar can temporarily cover the lower category row.
            compose.waitUntil(8_000) {
                compose.onAllNodesWithText("찜을 저장하려면 로그인해 주세요.").fetchSemanticsNodes().isEmpty()
            }
            compose.onNodeWithTag("expanded_home").performScrollToNode(hasTestTag("home_category_기타"))
            capture("home-categories")
            compose.onNodeWithTag("home_category_기타").performClick()
            compose.onNodeWithTag("tab_benefits").assertIsSelected()
            compose.waitUntil(10_000) { vm.uiState.value.selectedCategory == "기타" }
            compose.onNodeWithTag("tab_home").performClick()
            compose.onNodeWithTag("expanded_home").performScrollToNode(hasTestTag("home_category_전체"))
            compose.onNodeWithTag("home_category_전체").performClick()
            compose.waitUntil(10_000) { vm.uiState.value.selectedCategory == "전체" }
            report.put("homeDatabaseCategories", true)
            compose.onNodeWithTag("tab_benefits").performClick().assertIsSelected()
            compose.onNodeWithTag("benefit_catalog").assertExists()
            compose.onNodeWithTag("figma_catalog").assertExists()
            compose.onNodeWithTag("catalog_search").performTextReplacement("성수")
            compose.onNodeWithTag("catalog_submit").performClick()
            compose.waitUntil(10_000) { vm.uiState.value.activeSearch == "성수" && vm.uiState.value.visibleBenefits.isNotEmpty() }
            report.put("catalogSearch", true)
            report.put("benefitCatalog", true)
            capture("benefits")
            compose.onNodeWithTag("tab_map").performClick().assertIsSelected()
            report.put("result", "PASS")
        } catch (failure: Throwable) {
            report.put("result", "FAIL").put("error", failure.javaClass.simpleName)
            throw failure
        } finally {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            File(context.filesDir, "runtime-smoke.json").writeText(report.toString(2))
        }
    }

    private fun dismissObservedSystemUiDialog() {
        val root = InstrumentationRegistry.getInstrumentation().uiAutomation.rootInActiveWindow ?: return
        if (root.findAccessibilityNodeInfosByText("System UI isn't responding").isEmpty()) return
        val close = root.findAccessibilityNodeInfosByText("Close app").asSequence()
            .flatMap { generateSequence(it) { parent -> parent.parent }.take(3) }
            .firstOrNull { it.packageName?.toString() == "android" && it.isClickable && it.isVisibleToUser }
        if (close != null) report.put("systemUiDialogDismissed", close.performAction(AccessibilityNodeInfo.ACTION_CLICK))
    }

    private fun clickableDescendant(view: View): View? {
        if (view.isClickable) return view
        if (view is ViewGroup) for (index in 0 until view.childCount) {
            clickableDescendant(view.getChildAt(index))?.let { return it }
        }
        return null
    }

    private fun capture(name: String) {
        try {
            compose.waitForIdle()
            val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            File(context.filesDir, "runtime-$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            report.put("image_$name", "app-window-capture")
        } catch (failure: Exception) {
            // Screenshot support is not a navigation assertion; record it separately.
            report.put("image_$name", failure.javaClass.simpleName)
        }
    }
}
