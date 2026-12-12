package com.example

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.example.i18n.AppStrings
import com.example.ui.screens.HomeDesignTokens
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.rememberHomeDesignTokens
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.PharmacyTheme
import com.example.ui.theme.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HomeLightDarkThemeSwitchTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `Home page switches between light and dark mode 10 times with exact dark preservation and light variants`() {
        var currentThemeMode by mutableStateOf(ThemeMode.DARK)
        var capturedTokens: HomeDesignTokens? = null
        val arStrings = AppStrings.get(AppLanguage.AR)

        composeRule.setContent {
            PharmacyTheme(themeMode = currentThemeMode, language = AppLanguage.AR) {
                val isDark = LocalIsDarkTheme.current
                capturedTokens = rememberHomeDesignTokens(isDark = isDark)
                HomeScreen(
                    products = emptyList(),
                    currentUser = null,
                    language = AppLanguage.AR,
                    strings = arStrings,
                    onOpenProduct = {},
                    onAddToCart = {},
                    onNavigateCatalog = { _, _ -> },
                    onNavigateServices = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Switch 10 times between LIGHT and DARK and verify tokens & rendered components on every switch
        for (switchIdx in 1..10) {
            val targetMode = if (switchIdx % 2 == 1) ThemeMode.LIGHT else ThemeMode.DARK
            currentThemeMode = targetMode
            composeRule.waitForIdle()

            val tokens = capturedTokens
            assertNotNull("Tokens must not be null on switch #$switchIdx", tokens)
            requireNotNull(tokens)

            if (targetMode == ThemeMode.LIGHT) {
                assertFalse("Expected isDark == false on switch #$switchIdx", tokens.isDark)

                // 1) Prescription circle light variant tokens
                assertEquals(
                    listOf(Color(0xFF5DB2FF), Color(0xFF2F86F0), Color(0xFF1D63CF)),
                    tokens.rxSphereGradientColors
                )
                assertEquals(
                    listOf(Color(0xFFFFFFFF), Color(0xFFD8EEFF), Color(0xFF8CC8FF)),
                    tokens.rxRimGradientColors
                )
                assertEquals(Color(0xFF4AA3F0), tokens.rxBaseEllipseColor)
                assertTrue(
                    "Projection ellipse opacities must be within 35%-60% alpha in light mode",
                    tokens.rxEllipseOpacities.all { it in 0.35f..0.60f }
                )

                // 2) Offers card light variant tokens
                assertEquals(
                    listOf(Color(0xFFFFFFFF), Color(0xFFE8F3FF)),
                    tokens.offerCardFillColors
                )
                assertEquals(Color(0xFF7FB8F5), tokens.offerCardBorderColor)
                assertEquals(1.5.dp, tokens.offerCardBorderWidth)
                assertEquals(Color(0xFF0B2A5B), tokens.offerTitleTextColor)
                assertEquals(Color(0xFF6B7F99), tokens.offerOldPriceTextColor)
                assertEquals(Color(0xFF1D6FE0), tokens.offerNewPriceTextColor)
                assertEquals(
                    listOf(Color(0xFFFFFFFF), Color(0xFFF2F8FF)),
                    tokens.offerProductTileFillColors
                )

                // 3) Daily pharmacy tips light variant tokens
                assertEquals(
                    listOf(Color(0xFFFFFFFF), Color(0xFFFFFFFF)),
                    tokens.tipCardFillColors
                )
                assertEquals(Color(0xFF1D6FE0), tokens.tipTitleColor)
                assertEquals(Color(0xFF3A4E66), tokens.tipBodyTextColor)
                assertEquals(
                    listOf(Color(0xFFDFF0FF), Color(0xFFF4F9FF)),
                    tokens.tipImageContainerFillColors
                )
            } else {
                assertTrue("Expected isDark == true on switch #$switchIdx", tokens.isDark)

                // Dark mode tokens must remain 100% unchanged
                assertEquals(
                    listOf(Color(0xFF3A7BEA), Color(0xFF0B3AA8), Color(0xFF041A5C)),
                    tokens.rxSphereGradientColors
                )
                assertEquals(
                    listOf(Color(0xFF19F0D0), Color(0xFF7CC4FF), Color(0xFFFFC83D)),
                    tokens.rxRimGradientColors
                )
                assertEquals(Color(0xFF19F0D0), tokens.rxBaseEllipseColor)
                assertEquals(
                    listOf(Color(0xFF0A4A7A), Color(0xFF06284A)),
                    tokens.offerCardFillColors
                )
                assertEquals(Color(0xFF1CA0E8), tokens.offerCardBorderColor)
                assertEquals(2.dp, tokens.offerCardBorderWidth)
                assertEquals(Color(0xFFFFFFFF), tokens.offerTitleTextColor)
                assertEquals(Color(0xFF19F0D0), tokens.tipTitleColor)
            }

            // Ensure core Home components remain mounted and interactive across all 10 switches
            composeRule.onNodeWithTag("upload_prescription_card").assertIsDisplayed()
            composeRule.onNodeWithTag("home_promotions_section").assertExists()
        }
    }
}
