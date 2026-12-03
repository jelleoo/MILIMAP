package com.example.milipercent.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.milipercent.data.local.BenefitSourceType
import com.example.milipercent.model.Benefit
import com.example.milipercent.model.BenefitStatus
import com.example.milipercent.ui.map.FigmaMapScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FigmaMapScreenTest {
    @get:Rule val compose = createComposeRule()
    private var locations = 0
    private var opened: String? = null
    private var sourceRefreshes = 0
    private val benefit = Benefit("map-test", "화면 검증 업소", "서울특별시 중구 세종대로", 37.5665, 126.978, "음식", "할인", "현역 군인 10% 할인", null, "현역 군인", null, null, BenefitSourceType.LOCAL_GOV, "지자체", null, null, BenefitStatus.ACTIVE, "중구")

    private fun show(empty: Boolean = false, selected: Boolean = false) {
        val rows = if (empty) emptyList() else listOf(benefit)
        compose.setContent { MilitaryBenefitTheme { FigmaMapScreen(
            MiliSpotUiState(benefits = rows, visibleBenefits = rows.map { BenefitListItem(it, .12) }, isLoading = false, selectedMapBenefitId = if (selected) benefit.id else null),
            onSearchTextChanged = {}, onSearch = {}, onClearSearch = {}, onPresetSelected = {}, onCategorySelected = {}, onDistrictSelected = {},
            onBenefitSelected = { opened = it }, onMapBenefitSelected = {}, onMapCameraIdle = { _, _, _, _ -> }, onCameraRequestApplied = {},
            onSearchInMapBounds = {}, onFavorite = {}, onRefresh = { sourceRefreshes++ }, onCurrentLocation = { locations++ }, onNotifications = {}, onAccount = {},
        ) } }
    }

    @Test fun mapControlsAndRealBenefitDetailsRemainAvailable() {
        show(selected = true)
        compose.onNodeWithTag("benefit_search").assertIsDisplayed()
        compose.onNodeWithTag("map_zoom_in").assertDoesNotExist()
        compose.onNodeWithTag("map_zoom_out").assertDoesNotExist()
        compose.onNodeWithTag("map_north").assertDoesNotExist()
        compose.onNodeWithTag("current_location").performClick()
        compose.runOnIdle { assertEquals(1, locations) }
        compose.onNodeWithTag("benefit_card_map-test").performClick()
        compose.runOnIdle { assertEquals("map-test", opened) }
        compose.onNodeWithText("나라사랑가게 API 동기화 완료").assertDoesNotExist()
    }

    @Test fun regionSheetKeepsDistrictAndDataRefreshAccess() {
        show()
        compose.onNodeWithTag("toggle_filters").performClick()
        compose.onNodeWithTag("district_filter").assertIsDisplayed()
        compose.onNodeWithText("현재 위치에서 찾기").performClick()
        compose.runOnIdle { assertEquals(1, locations) }
    }

    @Test fun emptyAreaIsHonestAndOffersRecovery() {
        show(empty = true)
        compose.onNodeWithText("이 조건의 등록 혜택이 없어요").assertDoesNotExist()
        compose.onNodeWithTag("toggle_sheet").performClick()
        compose.onNodeWithText("이 조건의 등록 혜택이 없어요").assertIsDisplayed()
        compose.onNodeWithText("필터 초기화").assertIsDisplayed()
        compose.onNodeWithText("지역 선택").assertIsDisplayed()
        compose.onNodeWithText("CGV 강남점").assertDoesNotExist()
    }

    @Test fun unselectedMapDoesNotAutomaticallyShowFirstBusiness() {
        show()
        compose.onNodeWithTag("benefit_card_map-test").assertDoesNotExist()
        compose.onNodeWithText("화면 검증 업소").assertDoesNotExist()
        compose.onNodeWithText("검색 1곳 · 전체 등록 1곳").assertDoesNotExist()
        compose.onNodeWithText("지도 범위").assertDoesNotExist()
        compose.onNodeWithText("지역이나 가게 검색").assertIsDisplayed()
        compose.onNodeWithText("목록").assertIsDisplayed()
        compose.onNodeWithText("목록 보기").assertDoesNotExist()
        compose.onNodeWithTag("toggle_sheet").assertIsDisplayed()
        val map = compose.onNodeWithTag("map_slot").fetchSemanticsNode().boundsInRoot
        val location = compose.onNodeWithTag("current_location").fetchSemanticsNode().boundsInRoot
        val list = compose.onNodeWithTag("toggle_sheet").fetchSemanticsNode().boundsInRoot
        assertTrue("Location must remain at the right edge when no card is selected", location.center.x > map.center.x + map.width / 4)
        assertTrue("List must remain at the right edge when no card is selected", list.center.x > map.center.x + map.width / 4)
        assertTrue("Location must be above the list button", location.bottom < list.top)
    }
}
