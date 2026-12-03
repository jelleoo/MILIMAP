package com.example.milipercent.ui

import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.lifecycle.ViewModelProvider
import com.example.milipercent.MainActivity
import com.example.milipercent.ui.social.SocialViewModel
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExpandedFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun mapFirstAndOriginalHomeRemainSeparateTabs() {
        compose.onNodeWithTag("tab_map").assertIsSelected()
        capture("map")
        compose.onNodeWithTag("tab_home").performClick().assertIsSelected()
        compose.onNodeWithTag("expanded_home").assertExists()
        capture("home")
        compose.onNodeWithTag("tab_benefits").performClick().assertIsSelected()
        compose.onNodeWithTag("benefit_catalog").assertExists()
        capture("benefits")
        compose.onNodeWithTag("tab_saved").performClick().assertIsSelected()
        capture("saved")
        compose.onNodeWithTag("tab_account").performClick().assertIsSelected()
        compose.onNodeWithTag("expanded_account").assertExists()
        capture("account")
        val social = ViewModelProvider(compose.activity)[SocialViewModel::class.java]
        compose.waitUntil(45_000) { !social.state.value.busy }
        compose.onNodeWithText("처음이라면 회원가입").performScrollTo().assertIsEnabled().performClick()
        compose.onNodeWithText("간편 회원가입").assertExists()
        capture("signup")
    }

    private fun capture(name: String) {
        compose.waitForIdle()
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val bitmap = instrumentation.uiAutomation.takeScreenshot()
            ?: compose.onRoot().captureToImage().asAndroidBitmap()
        File(instrumentation.targetContext.filesDir, "preview-$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}
