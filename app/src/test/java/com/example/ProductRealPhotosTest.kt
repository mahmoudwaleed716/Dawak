package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ImageStatus
import com.example.data.local.ProductEntity
import com.example.data.supabase.CatalogOverrideRecord
import com.example.data.supabase.SupabaseCatalogRepository
import com.example.i18n.AppStrings
import com.example.ui.screens.MedicineCenterFocusCard
import com.example.ui.screens.MedicineCenterFocusRow
import com.example.ui.screens.ProductDetailCategoryTheme
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.buildMedicineCardUiModel
import com.example.ui.screens.nextPingPongStep
import com.example.ui.screens.productDetailPaletteFor
import com.example.ui.screens.resolveProductDetailTheme
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.PharmacyTheme
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProductRealPhotosTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun parseProductObject_preservesRealImageUrl_forHairProduct() {
        val rawUrl = "https://cdn.example.com/hair/keratin-shampoo-141.jpg"
        val json = JSONObject(
            """
            {
              "id": 24105,
              "code": "HR-24105",
              "name_ar": "شامبو كيراتين للشعر 250 مل",
              "name_en": "Keratin Hair Shampoo 250ml",
              "price": 185.0,
              "category": "cosmetic",
              "subcategory": "hair",
              "image_url": "  $rawUrl  ",
              "in_stock": true
            }
            """.trimIndent()
        )

        val entity = SupabaseCatalogRepository.parseProductObject(json)
        assertNotNull(entity)
        entity!!
        assertEquals(rawUrl, entity.imageUrl)
        assertEquals(ImageStatus.FOUND, entity.imageStatus)
        assertTrue(entity.imageApproved)
        assertEquals("hair", entity.subcategoryEn)

        val cardModel = buildMedicineCardUiModel(
            product = entity,
            language = AppLanguage.AR,
            strings = AppStrings.get(AppLanguage.AR)
        )
        assertEquals(rawUrl, cardModel.imageUrl)
    }

    @Test
    fun parseProductObject_blankNullOrSentinelImageUrl_returnsEmptyWithoutSynthesizingFromId() {
        val cases = listOf<Any?>(null, "", "   ", "null", "NULL", "none", "None", "undefined", "N/A")
        cases.forEachIndexed { index, rawVal ->
            val obj = JSONObject().apply {
                put("id", 9000L + index)
                put("code", "9000$index")
                put("name_ar", "بنادول إكسترا")
                put("name_en", "Panadol Extra")
                put("price", 45.0)
                put("category", "medicine")
                put("image_url", rawVal ?: JSONObject.NULL)
                put("in_stock", true)
            }
            val parsed = SupabaseCatalogRepository.parseProductObject(obj)
            assertNotNull(parsed)
            parsed!!
            assertEquals("", parsed.imageUrl)
            assertEquals(ImageStatus.MISSING, parsed.imageStatus)

            val cardModel = buildMedicineCardUiModel(
                product = parsed,
                language = AppLanguage.AR,
                strings = AppStrings.get(AppLanguage.AR)
            )
            assertEquals("", cardModel.imageUrl)
        }
    }

    @Test
    fun mergeMasterWithOverride_preservesMasterImageUrl_whenOverrideImageIsNull() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo = SupabaseCatalogRepository(context)
        val master = ProductEntity(
            id = 555L,
            nameEn = "Hair Repair Serum",
            nameAr = "سيروم إصلاح الشعر",
            section = "skincare",
            categoryEn = "Hair",
            categoryAr = "شعر",
            subcategoryEn = "hair",
            price = 210.0,
            stock = 12,
            imageUrl = "https://cdn.example.com/hair/serum.jpg",
            imageStatus = ImageStatus.FOUND,
            imageApproved = true
        )

        val priceOnlyOverride = CatalogOverrideRecord(
            productId = 555L,
            price = 195.0,
            oldPrice = 210.0,
            available = true,
            hidden = false,
            imageUrl = null
        )
        val mergedPriceOnly = repo.mergeMasterWithOverride(master, priceOnlyOverride, forCustomer = true)
        assertNotNull(mergedPriceOnly)
        assertEquals(195.0, mergedPriceOnly!!.price, 0.001)
        assertEquals("https://cdn.example.com/hair/serum.jpg", mergedPriceOnly.imageUrl)

        val newPhotoOverride = CatalogOverrideRecord(
            productId = 555L,
            imageUrl = "https://cdn.example.com/hair/serum-new.webp"
        )
        val mergedNewPhoto = repo.mergeMasterWithOverride(master, newPhotoOverride, forCustomer = true)
        assertNotNull(mergedNewPhoto)
        assertEquals("https://cdn.example.com/hair/serum-new.webp", mergedNewPhoto!!.imageUrl)
    }

    @Test
    fun dawakApplication_configuresCoilMemoryAndDiskCache() {
        val realApp = ApplicationProvider.getApplicationContext<android.app.Application>()
        assertTrue(realApp is DawakApplication)
        val loader = (realApp as DawakApplication).newImageLoader()
        assertNotNull(loader.memoryCache)
        assertNotNull(loader.diskCache)
    }

    @Test
    fun fetchProductByIdMerged_invalidId_returnsNullSafely() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val repo = SupabaseCatalogRepository(context)
        assertNull(repo.fetchProductByIdMerged(0L))
        assertNull(repo.fetchProductByIdMerged(-5L))
    }

    @Test
    fun sharedProductCard_rendersWithAndWithoutImageUrl_withoutCrash() {
        val strings = AppStrings.get(AppLanguage.AR)
        val hairProductWithPhoto = ProductEntity(
            id = 101L,
            nameEn = "GK Hair Moisturizing Shampoo",
            nameAr = "شامبو جي كيه المرطب للشعر",
            section = "skincare",
            categoryEn = "Hair",
            categoryAr = "شعر",
            subcategoryEn = "hair",
            price = 320.0,
            stock = 10,
            imageUrl = "https://cdn.example.com/hair/gk-shampoo.jpg",
            imageStatus = ImageStatus.FOUND,
            imageApproved = true
        )
        val productWithoutPhoto = ProductEntity(
            id = 102L,
            nameEn = "Amoxicillin 500mg",
            nameAr = "أموكسيسيلين 500 مجم",
            section = "medicine",
            categoryEn = "Medicines",
            categoryAr = "أدوية",
            dosageForm = "Capsules",
            strength = "500mg",
            price = 55.0,
            stock = 15,
            imageUrl = "",
            imageStatus = ImageStatus.MISSING
        )

        composeRule.setContent {
            PharmacyTheme(themeMode = ThemeMode.DARK, language = AppLanguage.AR) {
                androidx.compose.foundation.layout.Column {
                    MedicineCenterFocusCard(
                        model = buildMedicineCardUiModel(hairProductWithPhoto, AppLanguage.AR, strings),
                        isFavorite = false,
                        reducedMotion = true,
                        strings = strings,
                        onOpenDetails = {},
                        onAddToCart = {},
                        onToggleFavorite = {}
                    )
                    MedicineCenterFocusCard(
                        model = buildMedicineCardUiModel(productWithoutPhoto, AppLanguage.AR, strings),
                        isFavorite = false,
                        reducedMotion = true,
                        strings = strings,
                        onOpenDetails = {},
                        onAddToCart = {},
                        onToggleFavorite = {}
                    )
                }
            }
        }
        composeRule.onNodeWithTag("product_card_101").assertIsDisplayed()
        composeRule.onNodeWithTag("product_card_102").assertIsDisplayed()
    }

    @Test
    fun productDetails_rendersWithImageUrl_withoutCrash() {
        val strings = AppStrings.get(AppLanguage.AR)
        val hairProductWithPhoto = ProductEntity(
            id = 101L,
            nameEn = "GK Hair Moisturizing Shampoo",
            nameAr = "شامبو جي كيه المرطب للشعر",
            section = "skincare",
            categoryEn = "Hair",
            categoryAr = "شعر",
            subcategoryEn = "hair",
            price = 320.0,
            stock = 10,
            imageUrl = "https://cdn.example.com/hair/gk-shampoo.jpg",
            imageStatus = ImageStatus.FOUND,
            imageApproved = true
        )

        composeRule.setContent {
            PharmacyTheme(themeMode = ThemeMode.LIGHT, language = AppLanguage.AR) {
                ProductDetailScreen(
                    product = hairProductWithPhoto,
                    language = AppLanguage.AR,
                    strings = strings,
                    onBack = {},
                    onAddToCart = {}
                )
            }
        }
        composeRule.onNodeWithTag("detail_add_to_cart_button").assertIsDisplayed()
    }

    @Test
    fun nextPingPongStep_reversesAtEnds_neverWrapsToFirst() {
        val lastIndex = 4
        var index = 0
        var forward = true
        val visited = mutableListOf(index)

        repeat(10) {
            val step = nextPingPongStep(
                currentIndex = index,
                lastIndex = lastIndex,
                movingForward = forward
            )
            index = step.targetIndex
            forward = step.nextMovingForward
            visited.add(index)
        }

        // Moves 0 -> 1 -> 2 -> 3 -> 4, then reverses 3 -> 2 -> 1 -> 0, then 1 -> 2 (never jumps 4 -> 0)
        assertEquals(listOf(0, 1, 2, 3, 4, 3, 2, 1, 0, 1, 2), visited)

        val atLastBlockedForward = nextPingPongStep(
            currentIndex = 4,
            lastIndex = 4,
            movingForward = true,
            canScrollForward = false,
            canScrollBackward = true
        )
        assertEquals(3, atLastBlockedForward.targetIndex)
        assertEquals(false, atLastBlockedForward.nextMovingForward)

        val atStartBlockedBackward = nextPingPongStep(
            currentIndex = 0,
            lastIndex = 4,
            movingForward = false,
            canScrollForward = true,
            canScrollBackward = false
        )
        assertEquals(1, atStartBlockedBackward.targetIndex)
        assertEquals(true, atStartBlockedBackward.nextMovingForward)
    }

    @Test
    fun sharedProductCard_andCarouselRow_renderInLightMode_withoutCrash() {
        val strings = AppStrings.get(AppLanguage.AR)
        val products = listOf(
            ProductEntity(
                id = 201L,
                nameEn = "CeraVe Hydrating Cleanser",
                nameAr = "سيرافي غسول مرطب",
                section = "skincare",
                categoryEn = "Skin",
                categoryAr = "بشرة",
                subcategoryEn = "skin",
                price = 410.0,
                stock = 6,
                imageUrl = "https://cdn.example.com/skin/cerave.jpg",
                imageStatus = ImageStatus.FOUND,
                imageApproved = true
            ),
            ProductEntity(
                id = 202L,
                nameEn = "Augmentin 1g",
                nameAr = "أوجمنتين 1 جم",
                section = "medicine",
                categoryEn = "Medicines",
                categoryAr = "أدوية",
                dosageForm = "Tablets",
                strength = "1g",
                price = 95.0,
                stock = 12,
                imageUrl = "",
                imageStatus = ImageStatus.MISSING
            )
        )

        composeRule.setContent {
            PharmacyTheme(themeMode = ThemeMode.LIGHT, language = AppLanguage.AR) {
                MedicineCenterFocusRow(
                    rowIndex = 0,
                    rowKey = "test_row_0",
                    medicines = products,
                    isScreenVisible = true,
                    isSearchOrFilterActive = false,
                    reducedMotion = true,
                    language = AppLanguage.AR,
                    strings = strings,
                    favoriteProductIds = emptySet(),
                    onOpenProduct = {},
                    onAddToCart = {},
                    onToggleFavorite = {},
                    onHorizontalScrollStateChanged = {}
                )
            }
        }
        composeRule.onNodeWithTag("medicine_carousel_row_0").assertIsDisplayed()
        composeRule.onNodeWithTag("product_card_201").assertIsDisplayed()
        composeRule.onNodeWithTag("product_card_202").assertIsDisplayed()
    }

    @Test
    fun floatingPriceCard_uiModel_handlesDigitsZeroPriceAndRtlLtr() {
        val strings = AppStrings.get(AppLanguage.AR)

        val englishTwoLine = ProductEntity(
            id = 301L,
            nameEn = "Aloekita Shampoo Anti Dandruff",
            nameAr = "",
            section = "skincare",
            categoryEn = "Hair",
            categoryAr = "شعر",
            strength = "200 ml",
            price = 159.0,
            stock = 5,
            imageUrl = "https://cdn.example.com/hair/aloekita.jpg"
        )
        val englishModel = buildMedicineCardUiModel(englishTwoLine, AppLanguage.AR, strings)
        assertEquals("Aloekita Shampoo Anti Dandruff", englishModel.name)
        assertTrue(englishModel.isEnglishName)
        assertTrue(englishModel.hasPrice)
        assertFalse(englishModel.isFourOrMoreDigits)
        assertEquals("159", englishModel.priceNumberText)

        val arabicShort = ProductEntity(
            id = 302L,
            nameEn = "",
            nameAr = "لوشن الشعر ألوبانثين",
            section = "skincare",
            categoryEn = "Hair",
            categoryAr = "شعر",
            strength = "190 ml",
            price = 13.2,
            stock = 3,
            imageUrl = "https://cdn.example.com/hair/alopanthen.jpg"
        )
        val arabicModel = buildMedicineCardUiModel(arabicShort, AppLanguage.AR, strings)
        assertEquals("لوشن الشعر ألوبانثين", arabicModel.name)
        assertFalse(arabicModel.isEnglishName)
        assertTrue(arabicModel.hasPrice)
        assertFalse(arabicModel.isFourOrMoreDigits)
        assertEquals("13.2", arabicModel.priceNumberText)

        val fourDigitUnavailable = ProductEntity(
            id = 303L,
            nameEn = "",
            nameAr = "كريم مرطب للبشرة الجافة",
            section = "skincare",
            categoryEn = "Skin",
            categoryAr = "بشرة",
            strength = "50 gm",
            price = 1250.0,
            stock = 0,
            imageUrl = "https://cdn.example.com/skin/cream.jpg"
        )
        val fourDigitModel = buildMedicineCardUiModel(fourDigitUnavailable, AppLanguage.AR, strings)
        assertTrue(fourDigitModel.hasPrice)
        assertTrue(fourDigitModel.isFourOrMoreDigits)
        assertEquals("1250", fourDigitModel.priceNumberText)
        assertFalse(fourDigitModel.inStock)
        assertEquals("غير متوفر", fourDigitModel.stockText)

        val noPrice = ProductEntity(
            id = 304L,
            nameEn = "",
            nameAr = "منتج بدون سعر",
            section = "medicine",
            categoryEn = "Medicines",
            categoryAr = "أدوية",
            price = 0.0,
            stock = 2,
            imageUrl = ""
        )
        val noPriceModel = buildMedicineCardUiModel(noPrice, AppLanguage.AR, strings)
        assertFalse(noPriceModel.hasPrice)
        assertEquals("", noPriceModel.priceNumberText)
    }

    @Test
    fun floatingPriceCard_allRequiredStates_renderWithEqualHeightAndCartActions() {
        val strings = AppStrings.get(AppLanguage.AR)
        val englishTwoLine = buildMedicineCardUiModel(
            ProductEntity(
                id = 401L,
                nameEn = "Aloekita Shampoo Anti Dandruff",
                nameAr = "",
                section = "skincare",
                categoryEn = "Hair",
                categoryAr = "شعر",
                strength = "200 ml",
                price = 159.0,
                stock = 8,
                imageUrl = "https://cdn.example.com/hair/aloekita.jpg"
            ),
            AppLanguage.AR,
            strings
        )
        val arabicShort = buildMedicineCardUiModel(
            ProductEntity(
                id = 402L,
                nameEn = "",
                nameAr = "لوشن الشعر ألوبانثين",
                section = "skincare",
                categoryEn = "Hair",
                categoryAr = "شعر",
                strength = "190 ml",
                price = 13.2,
                stock = 4,
                imageUrl = "https://cdn.example.com/hair/alopanthen.jpg"
            ),
            AppLanguage.AR,
            strings
        )
        val noImage = buildMedicineCardUiModel(
            ProductEntity(
                id = 403L,
                nameEn = "",
                nameAr = "باراسيتامول أقراص",
                section = "medicine",
                categoryEn = "Medicines",
                categoryAr = "أدوية",
                strength = "20 قرص",
                price = 45.0,
                stock = 10,
                imageUrl = ""
            ),
            AppLanguage.AR,
            strings
        )
        val unavailableFourDigit = buildMedicineCardUiModel(
            ProductEntity(
                id = 404L,
                nameEn = "",
                nameAr = "كريم مرطب للبشرة الجافة",
                section = "skincare",
                categoryEn = "Skin",
                categoryAr = "بشرة",
                strength = "50 gm",
                price = 1250.0,
                stock = 0,
                imageUrl = "https://cdn.example.com/skin/cream.jpg"
            ),
            AppLanguage.AR,
            strings
        )
        val noPrice = buildMedicineCardUiModel(
            ProductEntity(
                id = 405L,
                nameEn = "",
                nameAr = "منتج استشاري",
                section = "medicine",
                categoryEn = "Medicines",
                categoryAr = "أدوية",
                price = 0.0,
                stock = 3,
                imageUrl = ""
            ),
            AppLanguage.AR,
            strings
        )

        var addedCount = 0
        val heights = mutableMapOf<Long, Int>()

        composeRule.setContent {
            PharmacyTheme(themeMode = ThemeMode.DARK, language = AppLanguage.AR) {
                Column {
                    listOf(englishTwoLine, arabicShort, noImage, unavailableFourDigit, noPrice).forEach { model ->
                        MedicineCenterFocusCard(
                            model = model,
                            isFavorite = false,
                            reducedMotion = true,
                            strings = strings,
                            onOpenDetails = {},
                            onAddToCart = { addedCount++ },
                            onToggleFavorite = {},
                            modifier = Modifier
                                .width(200.dp)
                                .onGloballyPositioned { coords ->
                                    heights[model.id] = coords.size.height
                                }
                        )
                    }
                }
            }
        }

        composeRule.onNodeWithTag("product_card_401").assertIsDisplayed()
        composeRule.onNodeWithTag("floating_price_pill_401").assertIsDisplayed()
        composeRule.onNodeWithText("Aloekita Shampoo Anti Dandruff").assertIsDisplayed()

        composeRule.onNodeWithTag("product_card_402").assertIsDisplayed()
        composeRule.onNodeWithTag("floating_price_pill_402").assertIsDisplayed()
        composeRule.onNodeWithText("لوشن الشعر ألوبانثين").assertIsDisplayed()

        composeRule.onNodeWithTag("product_card_403").assertIsDisplayed()
        composeRule.onNodeWithTag("floating_price_pill_403").assertIsDisplayed()

        composeRule.onNodeWithTag("product_card_404").assertIsDisplayed()
        composeRule.onNodeWithTag("floating_price_pill_404").assertIsDisplayed()
        composeRule.onNodeWithText("1250").assertIsDisplayed()
        composeRule.onNodeWithText("غير متوفر").assertIsDisplayed()
        composeRule.onNodeWithTag("carousel_add_to_cart_404").assertIsNotEnabled()

        composeRule.onNodeWithTag("product_card_405").assertIsDisplayed()
        composeRule.onNodeWithTag("floating_price_pill_405").assertDoesNotExist()

        composeRule.onNodeWithTag("carousel_add_to_cart_401").performClick()
        assertEquals(1, addedCount)

        // All 5 cards share uniform height despite 1-line vs 2-line name, missing size, missing photo, or hidden price
        val uniqueHeights = heights.values.distinct()
        assertEquals("All cards should match height: $heights", 1, uniqueHeights.size)
    }

    @Test
    fun resolveProductDetailTheme_mapsAllFourCategoriesAndPalettes() {
        val meds = ProductEntity(
            id = 40L,
            nameEn = "ACC LONG 600mg 5/EFF TAB",
            nameAr = "آية سي سي 600 مجم 5 أقراص فوار",
            section = "medicine",
            categoryEn = "Medicines",
            categoryAr = "الأدوية",
            price = 19.2,
            stock = 50
        )
        val hair = ProductEntity(
            id = 41L,
            nameEn = "Keratin Hair Shampoo",
            nameAr = "شامبو كيراتين للشعر",
            section = "skincare",
            categoryEn = "Cosmetic",
            categoryAr = "الشعر",
            subcategoryEn = "hair",
            price = 185.0,
            stock = 12
        )
        val skin = ProductEntity(
            id = 42L,
            nameEn = "Vitamin C Glow Serum",
            nameAr = "سيروم فيتامين سي للبشرة",
            section = "skincare",
            categoryEn = "Skin Care",
            categoryAr = "البشرة",
            subcategoryEn = "skin",
            price = 290.0,
            stock = 8
        )
        val body = ProductEntity(
            id = 43L,
            nameEn = "Aloe Hydrating Body Lotion",
            nameAr = "لوشن مرطب للجسم بالألوفيرا",
            section = "skincare",
            categoryEn = "Body Care",
            categoryAr = "الجسم",
            subcategoryEn = "body",
            price = 210.0,
            stock = 15
        )

        assertEquals(ProductDetailCategoryTheme.MEDS, resolveProductDetailTheme(meds))
        assertEquals(ProductDetailCategoryTheme.HAIR, resolveProductDetailTheme(hair))
        assertEquals(ProductDetailCategoryTheme.SKIN, resolveProductDetailTheme(skin))
        assertEquals(ProductDetailCategoryTheme.BODY, resolveProductDetailTheme(body))

        assertEquals("HOLO • SCAN", productDetailPaletteFor(ProductDetailCategoryTheme.MEDS).caption)
        assertEquals("HAIR • CARE", productDetailPaletteFor(ProductDetailCategoryTheme.HAIR).caption)
        assertEquals("SKIN • CARE", productDetailPaletteFor(ProductDetailCategoryTheme.SKIN).caption)
        assertEquals("BODY • CARE", productDetailPaletteFor(ProductDetailCategoryTheme.BODY).caption)

        assertEquals(androidx.compose.ui.graphics.Color.White, productDetailPaletteFor(ProductDetailCategoryTheme.MEDS).ctaTextColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF04101F), productDetailPaletteFor(ProductDetailCategoryTheme.HAIR).ctaTextColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF04101F), productDetailPaletteFor(ProductDetailCategoryTheme.SKIN).ctaTextColor)
        assertEquals(androidx.compose.ui.graphics.Color(0xFF04101F), productDetailPaletteFor(ProductDetailCategoryTheme.BODY).ctaTextColor)
    }

    @Test
    fun productDetailScreen_medsTheme_showsHeartCanvas_quantityStepper_andAddConfirmation() {
        val strings = AppStrings.get(AppLanguage.AR)
        val medsProduct = ProductEntity(
            id = 40L,
            nameEn = "ACC LONG 600mg 5/EFF TAB",
            nameAr = "آية سي سي 600 مجم 5 أقراص فوار",
            section = "medicine",
            categoryEn = "Medicines",
            categoryAr = "الأدوية",
            price = 19.20,
            stock = 3,
            imageUrl = ""
        )
        var addedQty = 0

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            PharmacyTheme(themeMode = ThemeMode.DARK, language = AppLanguage.AR) {
                ProductDetailScreen(
                    product = medsProduct,
                    language = AppLanguage.AR,
                    strings = strings,
                    onBack = {},
                    onAddToCart = { addedQty = it }
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(100L)

        composeRule.onNodeWithTag("product_detail_root_meds").assertIsDisplayed()
        composeRule.onNodeWithTag("detail_meds_heart_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("detail_holo_fallback_icon").assertIsDisplayed()
        composeRule.onNodeWithTag("detail_holo_caption").assertTextContains("HOLO • SCAN")
        composeRule.onNodeWithTag("detail_header_title").assertTextContains("ملف المنتج • 40")
        composeRule.onNodeWithTag("detail_medical_disclaimer").assertIsDisplayed()

        // Increase quantity from 1 -> 2 and add to cart
        composeRule.onNodeWithTag("detail_qty_plus_button").performClick()
        composeRule.mainClock.advanceTimeBy(350L)
        composeRule.onNodeWithTag("detail_add_to_cart_button").performClick()
        composeRule.mainClock.advanceTimeBy(100L)

        assertEquals(2, addedQty)
        composeRule.onNodeWithTag("detail_add_to_cart_button").assertTextContains("تمت الإضافة ✓ (2)")
    }

    @Test
    fun productDetailScreen_nonMedsTheme_hidesHeartCanvas_andShowsRealPhotoWhenPresent() {
        val strings = AppStrings.get(AppLanguage.AR)
        val bodyProduct = ProductEntity(
            id = 44L,
            nameEn = "Aloe Body Lotion",
            nameAr = "لوشن مرطب للجسم",
            section = "skincare",
            categoryEn = "Body Care",
            categoryAr = "الجسم",
            subcategoryEn = "body",
            price = 145.0,
            stock = 10,
            imageUrl = "https://cdn.example.com/body/aloe-lotion.jpg",
            imageStatus = ImageStatus.FOUND,
            imageApproved = true
        )

        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            PharmacyTheme(themeMode = ThemeMode.DARK, language = AppLanguage.AR) {
                ProductDetailScreen(
                    product = bodyProduct,
                    language = AppLanguage.AR,
                    strings = strings,
                    onBack = {},
                    onAddToCart = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeBy(100L)

        composeRule.onNodeWithTag("product_detail_root_body").assertIsDisplayed()
        composeRule.onNodeWithTag("detail_meds_heart_canvas").assertDoesNotExist()
        composeRule.onNodeWithTag("detail_holo_real_photo").assertIsDisplayed()
        composeRule.onNodeWithTag("detail_holo_caption").assertTextContains("BODY • CARE")
    }
}
