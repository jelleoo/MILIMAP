package com.example.milipercent.ui

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.milipercent.data.local.BenefitSourceType
import com.example.milipercent.model.Benefit
import com.example.milipercent.model.BenefitStatus
import com.example.milipercent.ui.social.FigmaHomeScreen
import com.example.milipercent.ui.social.SharedContentState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FigmaHomeScreenTest {
    @get:Rule val compose = createComposeRule()
    private var searched = 0
    private var settings = 0
    private var saved = 0
    private var maps = 0
    private var category: String? = null
    private var opened: String? = null
    private val query = mutableStateOf("")
    private val benefit = Benefit("home-test", "화면 검증 식당", "서울특별시 중구", 37.5665, 126.978, "음식", "할인", "군인 30% 할인", null, "현역 군인", null, null, BenefitSourceType.LOCAL_GOV, "지자체 자료", null, null, BenefitStatus.ACTIVE, "중구")

    private fun show(loading: Boolean = false) {
        compose.setContent { MilitaryBenefitTheme { FigmaHomeScreen(
            core = MiliSpotUiState(benefits = if (loading) emptyList() else listOf(benefit), visibleBenefits = if (loading) emptyList() else listOf(BenefitListItem(benefit, .12)), searchText = query.value, isLoading = loading),
            shared = SharedContentState(), favorites = emptySet(), onOpen = { opened = it }, onFavorite = {}, onSearch = { searched++ }, onSearchText = { query.value = it },
            onCategory = { category = it }, onMap = { maps++ }, onSettings = { settings++ }, onSaved = { saved++ }, onCatalog = {}, onNotifications = {}, onAccount = {}, onPreset = {}, onRequestPhoto = {},
        ) } }
    }

    @Test fun originalHeroPassAndSearchUseActualState() {
        show()
        compose.onNodeWithText("휴가 나왔을 땐").assertIsDisplayed()
        compose.onNodeWithText("전우님, 반가워요!").assertIsDisplayed()
        compose.onNodeWithText("날짜 설정").assertIsDisplayed()
        compose.onNodeWithText("D-142").assertDoesNotExist()
        compose.onNodeWithText("육군 5사단").assertDoesNotExist()
        compose.onNodeWithTag("home_search").performTextReplacement("성수")
        compose.onNodeWithText("검색").performClick()
        compose.runOnIdle { assertEquals("성수", query.value); assertEquals(1, searched) }
    }

    @Test fun authIsAnHonestNoticeAndExistingSavedAndSettingsRemainReachable() {
        show()
        compose.onNodeWithTag("home_auth_info").performClick()
        compose.onNodeWithText("군인 인증 연동 준비 중").assertIsDisplayed()
        compose.onNodeWithText("확인").performClick()
        compose.onNodeWithTag("home_dday").performClick()
        compose.onNodeWithTag("home_saved").performClick()
        compose.onNodeWithTag("home_map_shortcut").assertDoesNotExist()
        compose.onNodeWithTag("expanded_home").performScrollToIndex(4)
        compose.onNodeWithTag("home_map_shortcut").performClick()
        compose.runOnIdle { assertEquals(1, settings); assertEquals(1, saved); assertEquals(1, maps) }
    }

    @Test fun loadingIsNotPresentedAsZeroRegisteredStores() {
        show(loading = true)
        compose.onNodeWithText("혜택 범위를 확인하고 있어요").assertIsDisplayed()
        compose.onNodeWithText("등록 0곳").assertDoesNotExist()
    }

    @Test fun categoriesAndStoreCardsNavigateWithoutInventingPhotoDiscountOrReview() {
        show()
        compose.onNodeWithTag("expanded_home").performScrollToNode(hasTestTag("home_category_음식"))
        compose.onNodeWithTag("home_category_음식").performClick()
        compose.runOnIdle { assertEquals("음식", category) }
        compose.onNodeWithTag("expanded_home").performScrollToNode(hasTestTag("home_store_home-test"))
        compose.onNodeWithText("군인 30% 할인").assertIsDisplayed()
        compose.onNodeWithText("30% 혜택").assertDoesNotExist()
        compose.onNodeWithText("4.9 (128)").assertDoesNotExist()
        compose.onNodeWithTag("home_store_home-test").performClick()
        compose.runOnIdle { assertEquals("home-test", opened) }
    }

    @Test fun homeUsesDatabaseCategoryNamesAndKeepsOtherAndAllReachable() {
        show()
        compose.onNodeWithTag("expanded_home").performScrollToNode(hasTestTag("home_category_기타"))
        compose.onNodeWithText("식음료").assertDoesNotExist()
        compose.onNodeWithText("놀이공원").assertDoesNotExist()
        compose.onNodeWithText("교통·복지").assertDoesNotExist()
        compose.onNodeWithTag("home_category_기타").performClick()
        compose.runOnIdle { assertEquals("기타", category) }
        compose.onNodeWithTag("home_category_전체").performClick()
        compose.runOnIdle { assertEquals("전체", category) }
    }
}
