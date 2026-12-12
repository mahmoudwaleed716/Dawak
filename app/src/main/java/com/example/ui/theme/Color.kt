package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Royal Medical Blue Core Palette & Semantic Tokens
val DawakWhite = Color(0xFFFFFFFF)           // Pure White
val DawakSkyBlue = Color(0xFFDCEEFF)         // Very Light Sky Blue
val DawakBrightBlue = Color(0xFF258BE8)      // Bright Royal Blue (Active / Glow / Highlight)
val DawakPrimaryBlue = Color(0xFF1264A3)     // Medium Royal Blue (Primary)
val DawakDarkNavy = Color(0xFF082B50)        // Deep Navy (Dark Mode Top / Light Mode Heading)
val DawakDeepestNavy = Color(0xFF041A33)     // Deepest Navy (Dark Mode Bottom)

// Category & Semantic Accent Colors (balanced medical tones harmonized with Royal Blue)
val AccentCyan = Color(0xFF38BDF8)           // Cyan highlight (Prices & Medicines)
val AccentTurquoise = Color(0xFF2DD4BF)      // Medical Turquoise (Prices & Services)
val AccentEmerald = Color(0xFF10B981)        // Medical Green (Services & Care Offers)
val AccentTealDeep = Color(0xFF0D9488)       // Deep Teal (Services bottom gradient)
val AccentPurpleTop = Color(0xFFA78BFA)      // Soft Violet (Medical Supplies top)
val AccentPurpleBottom = Color(0xFF6D28D9)   // Rich Purple (Medical Supplies bottom)
val AccentOrangeTop = Color(0xFFFB923C)      // Warm Coral-Orange (Cosmetics & Discounts top)
val AccentOrangeBottom = Color(0xFFEA580C)   // Deep Warm Orange (Cosmetics & Discounts bottom)
val AccentSkyLightTop = Color(0xFF60A5FA)    // Light Sky Blue (Orders & Delivery top)
val AccentSkyLightBottom = Color(0xFF2563EB) // Crisp Blue (Orders & Delivery bottom)
val AccentRoseTop = Color(0xFFFB7185)        // Calm Rose-Coral (Favorites / Heart top)
val AccentRoseBottom = Color(0xFFE11D48)     // Calm Medical Rose-Red (Favorites / Heart bottom)
val AccentGold = Color(0xFFFBBF24)           // Warm Gold Accent (Account & Settings rim/detail)
val AccentGoldDeep = Color(0xFFD97706)       // Deeper Gold gradient stop

// Central Design System Tokens
object DawakTokens {
    val RadiusSmall = 14.dp
    val RadiusCard = 22.dp
    val HomeCardRadius = 24.dp
    val RadiusSheet = 26.dp
    val RadiusDialog = 28.dp
    val RadiusPill = 999.dp

    val SpaceXs = 6.dp
    val SpaceSm = 10.dp
    val SpaceMd = 16.dp
    val HomeSectionGap = 16.dp
    val SpaceLg = 22.dp
    val SpaceXl = 28.dp

    // Dark Mode Tokens (Deep Royal Blue Background & High-Contrast Readable Text)
    val DarkBgTop = DawakDarkNavy                        // #082B50
    val DarkBgBottom = DawakDeepestNavy                  // #041A33
    val DarkGlassTop = Color(0x521264A3)                 // Rich translucent royal blue top
    val DarkGlassBottom = Color(0x94072445)              // Deep translucent navy bottom
    val DarkGlassElevated = Color(0xC7082B50)            // Elevated royal navy glass for bars/sheets
    val DarkDrawerSurface = Color(0xF506213F)            // Semi-solid deep navy for drawer
    val DarkGlassBorder = Color(0x36DCEEFF)              // Crisp subtle rim
    val DarkInnerHighlight = Color(0x47FFFFFF)           // Subtle 1px top inner light
    val DarkActiveGlow = Color(0x73258BE8)               // Active ambient glow
    val DarkHeadingText = DawakWhite                     // Pure White #FFFFFF
    val DarkSubheadingText = Color(0xFF93C5FD)           // Light Sky Blue
    val DarkPrimaryText = Color(0xFFE2E8F0)              // Comfortable Light Gray body text
    val DarkSecondaryText = Color(0xFFA6C0DC)            // Clear Bluish-Gray secondary text
    val DarkPriceText = Color(0xFF38BDF8)                // Vivid legible Cyan for prices
    val DarkDividerColor = Color(0x2B93C5FD)             // Crisp thin divider on dark cards

    // Light Mode Tokens (Blue-Tinted Gradient #F4F9FF -> #E3EFFF, Glass #F8FBFF, #C7E0FF Border)
    val LightBgTop = Color(0xFFF4F9FF)                       // #F4F9FF
    val LightBgBottom = Color(0xFFE3EFFF)                    // #E3EFFF
    val LightGlassTop = Color(0xEEF8FBFF)                    // Translucent blue-white top (~93%)
    val LightGlassBottom = Color(0xEEF0F6FF)                 // Translucent blue-white bottom
    val LightGlassElevated = Color(0xF5F8FBFF)               // Elevated bar surface
    val LightDrawerSurface = Color(0xF7F8FBFF)               // Crisp blue-white drawer surface
    val LightGlassBorder = Color(0xFFC7E0FF)                 // Soft blue border #C7E0FF
    val LightInnerHighlight = Color(0xFFFFFFFF)              // Inner glint
    val LightActiveGlow = Color(0x381E6FD9)                  // Soft blue ambient glow
    val LightHeadingText = Color(0xFF0F2540)                 // Deep Navy-Blue #0F2540
    val LightSubheadingText = Color(0xFF1E6FD9)              // Royal Blue #1E6FD9
    val LightPrimaryText = Color(0xFF0F2540)                 // Deep Navy #0F2540 body text
    val LightSecondaryText = Color(0xFF4A6076)               // Slate Blue #4A6076 secondary text
    val LightPriceText = Color(0xFF1E6FD9)                   // Royal Blue #1E6FD9 for prices
    val LightDividerColor = Color(0x52C7E0FF)                // Soft #C7E0FF thin divider

    // Shared Product Card Tokens (Floating Price Royal Blue Glass design in Dark & Light modes)
    val DarkProductCardTop = Color(0xFF13346E)
    val DarkProductCardMid = Color(0xFF0F2A5C)
    val DarkProductCardBottom = Color(0xFF0C2350)
    val DarkProductCardGlowMid = Color(0xFF2EAAEB)
    val DarkProductCardGlowBottom = Color(0xFF8FDCFF)
    val DarkProductCardBorderTop = Color(0xFF5D8BE0)
    val DarkProductCardBorderMid = Color(0xFF5D8BE0)
    val DarkProductCardBorderBottom = Color(0xFF5D8BE0)
    val DarkProductPriceBarFill = Color(0xFF2F6BFF)
    val DarkProductPriceBarBorder = Color(0xFF0F2A5C)
    val DarkProductNameText = Color(0xFFF2F6FF)
    val DarkProductSizeText = Color(0xFFB8CBF0)
    val DarkProductCurrencyText = Color(0xFFD5E2FF)
    val DarkProductBadgeAvailBg = Color(0xFF0F5A45)
    val DarkProductBadgeAvailText = Color(0xFFBFF0D8)
    val DarkProductBadgeUnavailBg = Color(0xFF7A1F2B)
    val DarkProductBadgeUnavailText = Color(0xFFFFD3D3)
    val DarkProductHeartBg = Color(0xFF1B3F86)

    val LightProductCardTop = Color(0xFFEEF4FE)
    val LightProductCardMid = Color(0xFFE8F0FE)
    val LightProductCardBottom = Color(0xFFDFEAFC)
    val LightProductCardGlowMid = Color(0xFF96C7F8)
    val LightProductCardGlowBottom = Color(0xFFC7E2FE)
    val LightProductCardBorderTop = Color(0xFFC9D8F5)
    val LightProductCardBorderMid = Color(0xFFC9D8F5)
    val LightProductCardBorderBottom = Color(0xFFC9D8F5)
    val LightProductPriceBarFill = Color(0xFF2F6BFF)
    val LightProductPriceBarBorder = Color(0xFFE8F0FE)
    val LightProductNameText = Color(0xFF0F2A5C)
    val LightProductSizeText = Color(0xFF3F5F9E)
    val LightProductCurrencyText = Color(0xFFD5E2FF)
    val LightProductBadgeAvailBg = Color(0xFFBFF0D8)
    val LightProductBadgeAvailText = Color(0xFF0B5A3E)
    val LightProductBadgeUnavailBg = Color(0xFFFFD3D3)
    val LightProductBadgeUnavailText = Color(0xFF7A1F2B)
    val LightProductHeartBg = Color(0xFFDCE7FF)

    val ProductPhotoPlateBg = Color(0xFFF7F9FC)
    val ProductPhotoPlateLightBorder = Color(0xFFC9D8F5)

    // Shared Pattern Background Tokens (Dark preserved 100%; Light uses pale sky-blue/white gradient)
    val DarkPatternBgTop = Color(0xFF0D4A86)
    val DarkPatternBgMid = Color(0xFF08305D)
    val DarkPatternBgBottom = Color(0xFF03183C)
    val LightPatternBgTop = Color(0xFFF4F9FF)
    val LightPatternBgMid = Color(0xFFEAF3FF)
    val LightPatternBgBottom = Color(0xFFDCEBFF)

    // Home Prescription Circle ("صوّر الروشتة") & Orbit Tokens (Dark 100% unchanged; Light glossy sky-blue glass)
    val DarkRxSphereTop = Color(0xFF3A7BEA)
    val DarkRxSphereMid = Color(0xFF0B3AA8)
    val DarkRxSphereBottom = Color(0xFF041A5C)
    val DarkRxRimStart = Color(0xFF19F0D0)
    val DarkRxRimMid = Color(0xFF7CC4FF)
    val DarkRxRimEnd = Color(0xFFFFC83D)
    val DarkRxInnerShine = Color(0x2EFFFFFF)
    val DarkRxPressRipple = Color(0xFF19F0D0)
    val DarkRxSubtitleText = Color(0xFFC5D6F5)
    val DarkRxBaseEllipse = Color(0xFF19F0D0)
    val DarkRxBaseGlow = Color(0xFF19F0D0)
    val DarkRxBeam = Color(0xFF3A7BEA)
    val DarkRxScanLine = Color(0xFF7CC4FF)
    val DarkOrbitSparkle1 = Color(0xFF19F0D0)
    val DarkOrbitSparkle2 = Color(0xFF7CC4FF)
    val DarkOrbitSparkle3 = Color(0xFFFFC83D)
    val DarkOrbitSparkle4 = Color(0xFFFFFFFF)

    val LightRxSphereTop = Color(0xFF5DB2FF)
    val LightRxSphereMid = Color(0xFF2F86F0)
    val LightRxSphereBottom = Color(0xFF1D63CF)
    val LightRxRimStart = Color(0xFFFFFFFF)
    val LightRxRimMid = Color(0xFFD8EEFF)
    val LightRxRimEnd = Color(0xFF8CC8FF)
    val LightRxInnerShine = Color(0x52FFFFFF)
    val LightRxOuterGlow = Color(0xFF4AA3F0)
    val LightRxPressRipple = Color(0xFFFFFFFF)
    val LightRxSubtitleText = Color(0xFFEAF4FF)
    val LightRxBaseEllipse = Color(0xFF4AA3F0)
    val LightRxBaseGlow = Color(0xFF5DB2FF)
    val LightRxBeam = Color(0xFF7EC0FA)
    val LightRxScanLine = Color(0xFF4AA3F0)
    val LightOrbitPastelBlue = Color(0xFF4AA3F0)
    val LightOrbitPastelCyan = Color(0xFF38BDF8)
    val LightOrbitPastelSky = Color(0xFF60B5FF)
    val LightOrbitPastelAqua = Color(0xFF22D3EE)

    // Home Featured Offers Card ("عروض مميزة") Tokens (Dark 100% unchanged; Light white -> #E8F3FF, #7FB8F5 border)
    val DarkOfferCardStart = Color(0xFF0A4A7A)
    val DarkOfferCardEnd = Color(0xFF06284A)
    val DarkOfferInnerPanelStart = Color(0xFF05406A)
    val DarkOfferInnerPanelEnd = Color(0xFF02111F)
    val DarkOfferProductTileStart = Color(0xFF0B3D6B)
    val DarkOfferProductTileEnd = Color(0xFF05203F)
    val DarkOfferProductTileBorder = Color(0xFF1D89BF)
    val DarkOfferBorder = Color(0xFF1CA0E8)
    val DarkOfferLip = Color(0xFF05213D)
    val DarkOfferLipBorder = Color(0xFF167FC2)
    val DarkOfferGlow = Color(0xFF0ABDFF)
    val DarkOfferTitleText = Color(0xFFFFFFFF)
    val DarkOfferNewPriceText = Color(0xFF16A8F2)
    val DarkOfferOldPriceText = Color(0xFF7D97B0)
    val DarkOfferDetailsText = Color(0xFFE3EEF8)
    val DarkOfferBadgeBg = Color(0xFF0ABDFF)
    val DarkOfferBadgeText = Color(0xFFFFFFFF)
    val DarkOfferDotActive1 = Color(0xFF00D4FF)
    val DarkOfferDotActive2 = Color(0xFF00B0FF)
    val DarkOfferDotActive3 = Color(0xFF008EE6)
    val DarkOfferDotInactive = Color(0xFF5A7A95)
    val DarkTipsDotInactive = Color(0xFF5D84C8)

    val LightOfferCardStart = Color(0xFFFFFFFF)
    val LightOfferCardEnd = Color(0xFFE8F3FF)
    val LightOfferInnerPanelStart = Color(0xFFFFFFFF)
    val LightOfferInnerPanelEnd = Color(0xFFEEF6FF)
    val LightOfferProductTileStart = Color(0xFFFFFFFF)
    val LightOfferProductTileEnd = Color(0xFFF2F8FF)
    val LightOfferProductTileBorder = Color(0xFF8DC0F6)
    val LightOfferBorder = Color(0xFF7FB8F5)
    val LightOfferLip = Color(0xFFD6E9FF)
    val LightOfferLipBorder = Color(0xFF9EC8F8)
    val LightOfferShadow = Color(0x2E4AA3F0)
    val LightOfferTitleText = Color(0xFF0B2A5B)
    val LightOfferNewPriceText = Color(0xFF1D6FE0)
    val LightOfferOldPriceText = Color(0xFF6B7F99)
    val LightOfferDetailsText = Color(0xFF1558B8)
    val LightOfferBadgeBg = Color(0xFF0ABDFF)
    val LightOfferBadgeText = Color(0xFFFFFFFF)
    val LightPagerDotActiveStart = Color(0xFF1D6FE0)
    val LightPagerDotActiveEnd = Color(0xFF2F86F0)
    val LightPagerDotInactive = Color(0xFF9BB2CC)

    // Home Daily Pharmacy Tips Card ("نصائح صيدلانية يومية") Tokens (Dark 100% unchanged; Light white card, blue title, grey body)
    val LightTipsCardTop = Color(0xFFFFFFFF)
    val LightTipsCardBottom = Color(0xFFFFFFFF)
    val LightTipsCardBorder = Color(0xFFC7E0FF)
    val LightTipsCardShadow = Color(0x243A82D6)
    val LightTipsTitleText = Color(0xFF1D6FE0)
    val LightTipsBodyText = Color(0xFF3A4E66)
    val LightTipsCounterText = Color(0xFF6B7F99)
    val LightTipsImageBgTop = Color(0xFFDFF0FF)
    val LightTipsImageBgBottom = Color(0xFFF4F9FF)
    val LightTipsImageBorder = Color(0xFFB8D9F8)

    // Senior Mode High-Contrast WCAG AAA Tokens (Zero low-opacity/muted gray text)
    val SeniorDarkSurface = Color(0xFF082B50)            // Solid deep royal navy
    val SeniorDarkSurfaceElevated = Color(0xFF06213F)    // Solid deepest navy bar/drawer
    val SeniorDarkBorder = DawakSkyBlue                  // Crisp #DCEEFF high-contrast border
    val SeniorDarkHeadingText = DawakWhite               // Pure White #FFFFFF (>14:1 on #082B50)
    val SeniorDarkSubheadingText = DawakSkyBlue          // High-contrast Sky Blue #DCEEFF (>12:1)
    val SeniorDarkPrimaryText = DawakWhite               // Pure White #FFFFFF
    val SeniorDarkSecondaryText = DawakSkyBlue           // Crisp Sky Blue #DCEEFF (no muted gray)
    val SeniorDarkPriceText = Color(0xFF7DD3FC)          // High-contrast bright sky cyan (>9.5:1)
    val SeniorDarkDividerColor = Color(0xB3DCEEFF)       // Strong visible divider

    val SeniorLightSurface = Color(0xFFF4F9FF)           // Solid tinted blue-white
    val SeniorLightSurfaceElevated = Color(0xFFF4F9FF)   // Solid tinted blue-white bar/drawer
    val SeniorLightBorder = Color(0xFF1E6FD9)            // Crisp #1E6FD9 border
    val SeniorLightHeadingText = Color(0xFF0F2540)       // Deep Navy #0F2540
    val SeniorLightSubheadingText = Color(0xFF1E6FD9)    // Royal Blue
    val SeniorLightPrimaryText = Color(0xFF0F2540)       // Deep Navy
    val SeniorLightSecondaryText = Color(0xFF4A6076)     // Slate Blue
    val SeniorLightPriceText = Color(0xFF1E6FD9)         // Royal Blue
    val SeniorLightDividerColor = Color(0xCC1E6FD9)      // Strong visible blue divider
}

// Surface & Semantic Text Helpers
val DawakDarkLogoBg = DawakDarkNavy
val DawakLightLogoBg = Color(0xFFF4F9FF)
val DawakDarkSurface = DawakDarkNavy
val DawakLightBackground = Color(0xFFF4F9FF)

@Composable
fun dawakHeadingColor(isDark: Boolean): Color {
    val seniorMode = LocalSeniorMode.current
    return when {
        seniorMode && isDark -> DawakTokens.SeniorDarkHeadingText
        seniorMode -> DawakTokens.SeniorLightHeadingText
        isDark -> DawakTokens.DarkHeadingText
        else -> DawakTokens.LightHeadingText
    }
}

@Composable
fun dawakSubheadingColor(isDark: Boolean): Color {
    val seniorMode = LocalSeniorMode.current
    return when {
        seniorMode && isDark -> DawakTokens.SeniorDarkSubheadingText
        seniorMode -> DawakTokens.SeniorLightSubheadingText
        isDark -> DawakTokens.DarkSubheadingText
        else -> DawakTokens.LightSubheadingText
    }
}

@Composable
fun dawakBodyColor(isDark: Boolean): Color {
    val seniorMode = LocalSeniorMode.current
    return when {
        seniorMode && isDark -> DawakTokens.SeniorDarkPrimaryText
        seniorMode -> DawakTokens.SeniorLightPrimaryText
        isDark -> DawakTokens.DarkPrimaryText
        else -> DawakTokens.LightPrimaryText
    }
}

@Composable
fun dawakSecondaryTextColor(isDark: Boolean): Color {
    val seniorMode = LocalSeniorMode.current
    return when {
        seniorMode && isDark -> DawakTokens.SeniorDarkSecondaryText
        seniorMode -> DawakTokens.SeniorLightSecondaryText
        isDark -> DawakTokens.DarkSecondaryText
        else -> DawakTokens.LightSecondaryText
    }
}

@Composable
fun dawakPriceColor(isDark: Boolean): Color {
    val seniorMode = LocalSeniorMode.current
    return when {
        seniorMode && isDark -> DawakTokens.SeniorDarkPriceText
        seniorMode -> DawakTokens.SeniorLightPriceText
        isDark -> DawakTokens.DarkPriceText
        else -> DawakTokens.LightPriceText
    }
}

@Composable
fun dawakDividerColor(isDark: Boolean): Color {
    val seniorMode = LocalSeniorMode.current
    return when {
        seniorMode && isDark -> DawakTokens.SeniorDarkDividerColor
        seniorMode -> DawakTokens.SeniorLightDividerColor
        isDark -> DawakTokens.DarkDividerColor
        else -> DawakTokens.LightDividerColor
    }
}

fun dawakSectionAccentColor(section: String): Color = when (section.lowercase()) {
    "skincare" -> AccentOrangeTop
    "services" -> AccentEmerald
    "supplies" -> AccentPurpleTop
    "orders" -> AccentSkyLightTop
    else -> AccentCyan
}

// Light Mode Material 3 Mapping
val PrimaryLight = DawakBrightBlue                       // #258BE8
val OnPrimaryLight = DawakWhite
val PrimaryContainerLight = DawakSkyBlue                 // #DCEEFF
val OnPrimaryContainerLight = DawakDarkNavy              // #082B50

val SecondaryLight = DawakPrimaryBlue                    // #1264A3
val OnSecondaryLight = DawakWhite
val SecondaryContainerLight = Color(0xFFEBF5FF)
val OnSecondaryContainerLight = DawakDarkNavy

val TertiaryLight = AccentTealDeep
val OnTertiaryLight = DawakWhite
val TertiaryContainerLight = Color(0xFFCCFBF1)
val OnTertiaryContainerLight = DawakDarkNavy

val BackgroundLight = DawakLightBackground
val SurfaceLight = DawakTokens.LightGlassTop
val SurfaceVariantLight = Color(0xFFE8F2FC)
val OnSurfaceLight = DawakTokens.LightHeadingText
val OnSurfaceVariantLight = DawakTokens.LightSecondaryText
val OutlineLight = Color(0xFFBFD9F2)

// Dark Mode Material 3 Mapping
val PrimaryDark = DawakBrightBlue                        // #258BE8
val OnPrimaryDark = DawakWhite
val PrimaryContainerDark = DawakPrimaryBlue              // #1264A3
val OnPrimaryContainerDark = DawakSkyBlue                // #DCEEFF

val SecondaryDark = DawakTokens.DarkSubheadingText       // #93C5FD
val OnSecondaryDark = DawakDarkNavy
val SecondaryContainerDark = Color(0x991264A3)
val OnSecondaryContainerDark = DawakWhite

val TertiaryDark = AccentTurquoise
val OnTertiaryDark = DawakDeepestNavy
val TertiaryContainerDark = Color(0x4D0D9488)
val OnTertiaryContainerDark = Color(0xFFCCFBF1)

val BackgroundDark = DawakDarkNavy                       // #082B50
val SurfaceDark = Color(0x8C082B50)
val SurfaceVariantDark = Color(0x661264A3)
val OnSurfaceDark = DawakWhite                           // Crisp #FFFFFF headings/titles
val OnSurfaceVariantDark = DawakTokens.DarkSecondaryText // Clear Bluish-Gray #A6C0DC
val OutlineDark = Color(0x40DCEEFF)

// Semantic Status & Offer Tokens
val StatusSuccess = Color(0xFF10B981)      // Clear Medical Emerald Green
val StatusWarning = Color(0xFFF59E0B)      // Warm Amber
val StatusError = Color(0xFFE5546B)        // Muted Medical Red
val OfferGreen = Color(0xFF10B981)         // Green for medical/care offers
val OfferOrange = Color(0xFFF97316)        // Warm Orange for % discounts/promos

// Multi-Color Harmonized 3D/4D Icon Palette (Category-Distinct + Royal Blue Identity)
object Healthcare3DPalette {
    // Medicines: Blue & Cyan
    val MedicineTop = AccentCyan
    val MedicineBottom = DawakPrimaryBlue

    // Cosmetics & Skincare: Warm Orange
    val CosmeticsTop = AccentOrangeTop
    val CosmeticsBottom = AccentOrangeBottom

    // Vitamins & Wellness: Cyan & Amber-Teal
    val VitaminsTop = Color(0xFFF59E0B)
    val VitaminsBottom = Color(0xFFD97706)

    // Medical Supplies: Purple
    val SuppliesTop = AccentPurpleTop
    val SuppliesBottom = AccentPurpleBottom

    // Medical Services: Green & Turquoise
    val NursingTop = AccentTurquoise
    val NursingBottom = AccentTealDeep

    // Lab / Antibiotics / Medical Care: Green & Emerald
    val LabTop = Color(0xFF34D399)
    val LabBottom = Color(0xFF059669)

    // Orders & Delivery: Light Sky Blue
    val OrdersTop = AccentSkyLightTop
    val OrdersBottom = AccentSkyLightBottom

    // Home: Royal Medical Blue
    val HomeTop = DawakBrightBlue
    val HomeBottom = DawakPrimaryBlue

    // Favorites / Heart / Chronic: Calm Rose / Coral Red
    val FavoritesTop = AccentRoseTop
    val FavoritesBottom = AccentRoseBottom

    // Notifications: Sky Cyan & Blue
    val NotificationsTop = Color(0xFF38BDF8)
    val NotificationsBottom = Color(0xFF0369A1)

    // Account & Settings: Royal Blue with Gold Accents
    val AccountTop = DawakBrightBlue
    val AccountBottom = DawakDarkNavy
    val AccountGold = AccentGold

    // Delivery Express: Light Sky Blue
    val DeliveryTop = AccentSkyLightTop
    val DeliveryBottom = DawakPrimaryBlue
}
