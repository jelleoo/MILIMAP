package com.example.milipercent.ui

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.milipercent.data.local.BenefitSourceType
import com.example.milipercent.model.Benefit
import com.example.milipercent.model.BenefitStatus
import com.example.milipercent.ui.social.FigmaBenefitCatalog
import com.example.milipercent.ui.social.SharedContentState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FigmaCatalogScreenTest {
    @get:Rule val compose = createComposeRule()
    private val query = mutableStateOf("")
    private var opened: String? = null
    private var favorite: String? = null
    private var searched = 0
    private var maps = 0
    private var cleared = 0
    private var category: String? = null
    private val gov = Benefit("gov", "검증 식당", "서울특별시 중구", 37.5665, 126.978, "음식", "할인", "현역 군인 10% 할인", null, "현역 군인", "평일", "휴가증", BenefitSourceType.LOCAL_GOV, "지자체 자료", null, null, BenefitStatus.ACTIVE, "중구")
    private val mma = gov.copy(id = "mma", name = "검증 카페", category = "카페", benefitDescription = "현역 군인 5% 할인", sourceType = BenefitSourceType.MMA_API, status = BenefitStatus.NEEDS_VERIFICATION)

    private fun show(empty: Boolean = false) {
        val rows = if (empty) emptyList() else listOf(gov, mma)
        compose.setContent { MilitaryBenefitTheme { FigmaBenefitCatalog(
            core = MiliSpotUiState(benefits = rows, visibleBenefits = rows.map { BenefitListItem(it, .12) }, searchText = query.value, isLoading = false),
            shared = SharedContentState(), onOpen = { opened = it }, onFavorite = { favorite = it },
            onSearchText = { query.value = it }, onSearch = { searched++ }, onClearSearch = { cleared++ },
            onCategory = { category = it }, onDistrict = {}, onPreset = {}, onCurrentLocation = {},
            onMap = { maps++ }, onNotifications = {}, onAccount = {}, onRequestPhoto = {},
        ) } }
    }

    @Test fun actualBenefitsKeepDetailsFavoritesAndHonestClaims() {
        show()
        compose.onNodeWithTag("catalog_card_gov").assertIsDisplayed()
        compose.onNodeWithText("현역 군인 10% 할인").assertIsDisplayed()
        compose.onNodeWithText("4.9 (128)").assertDoesNotExist()
        compose.onNodeWithTag("catalog_favorite_gov").performClick()
        compose.runOnIdle { assertEquals("gov", favorite) }
        compose.onNodeWithTag("catalog_card_gov").performClick()
        compose.runOnIdle { assertEquals("gov", opened) }
    }

    @Test fun sourceAndStatusFiltersCanBeResetWithoutDroppingOtherSourcesByDefault() {
        show()
        compose.onNodeWithTag("catalog_official").performClick()
        compose.onNodeWithTag("catalog_card_gov").assertDoesNotExist()
        compose.onNodeWithTag("catalog_card_mma").assertIsDisplayed()
        compose.onNodeWithTag("catalog_active").performClick()
        compose.onNodeWithTag("catalog_card_mma").assertDoesNotExist()
        compose.onNodeWithTag("catalog_reset").performClick()
        compose.onNodeWithTag("catalog_card_gov").assertIsDisplayed()
        compose.runOnIdle { assertEquals(1, cleared) }
    }

    @Test fun searchCategoryAndGuidanceRemainAvailable() {
        show()
        compose.onNodeWithTag("catalog_search").performTextReplacement("성수")
        compose.onNodeWithTag("catalog_submit").performClick()
        compose.onNodeWithTag("catalog_category_카페").performClick()
        compose.runOnIdle { assertEquals(1, searched); assertEquals("카페", category) }
        compose.onNodeWithTag("catalog_guidance").performClick()
        compose.onNodeWithText("혜택 이용 안내").assertIsDisplayed()
        compose.onNodeWithText("확인").performClick()
    }

    @Test fun sortingAndEmptyRecoveryDoNotFabricateARadius() {
        show(empty = true)
        compose.onNodeWithTag("catalog_sort").performClick()
        compose.onNodeWithTag("catalog_sort_NAME").performClick()
        compose.onNodeWithText("이름순").assertIsDisplayed()
        compose.onNodeWithTag("benefit_catalog").performScrollToNode(hasTestTag("catalog_map"))
        compose.onNodeWithTag("catalog_map").performClick()
        compose.runOnIdle { assertEquals(1, maps) }
        compose.onNodeWithText("내 탐색 반경 3km로 넓히기").assertDoesNotExist()
    }
}
