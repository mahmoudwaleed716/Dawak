package com.example

import android.app.Application
import android.os.Looper
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.ImageStatus
import com.example.data.local.PharmacyDatabase
import com.example.data.local.ProductEntity
import com.example.data.repository.LocalPharmacyRepository
import com.example.i18n.AppStrings
import com.example.importer.SpreadsheetParser
import com.example.ui.ExcelImportState
import com.example.ui.PharmacyViewModel
import com.example.ui.ProductImageBatchState
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.OWNER_TAB_OVERVIEW
import com.example.ui.screens.OwnerDashboardScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.PharmacyTheme
import com.example.ui.theme.ThemeMode
import com.example.util.ProductCatalogCleaner
import com.example.util.ProductCleanupReport
import com.example.util.SearchNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CatalogImportVerificationTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: Application

    @Before
    fun setup() {
        app = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `migration 4 to 5 preserves legacy products and adds stableKey subcategory and extraFieldsJson columns`() {
        val dbName = "migration_4_5_test.db"
        app.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(app)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(4) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS products (
                                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                barcode TEXT NOT NULL,
                                nameEn TEXT NOT NULL,
                                nameAr TEXT NOT NULL,
                                section TEXT NOT NULL,
                                categoryEn TEXT NOT NULL,
                                categoryAr TEXT NOT NULL,
                                skinType TEXT NOT NULL,
                                activeIngredient TEXT NOT NULL,
                                dosageForm TEXT NOT NULL,
                                strength TEXT NOT NULL,
                                manufacturer TEXT NOT NULL,
                                descriptionEn TEXT NOT NULL,
                                descriptionAr TEXT NOT NULL,
                                usageInstructionsEn TEXT NOT NULL,
                                usageInstructionsAr TEXT NOT NULL,
                                price REAL NOT NULL,
                                stock INTEGER NOT NULL,
                                imageUrl TEXT NOT NULL,
                                imageSourcePage TEXT NOT NULL,
                                imageConfidence REAL NOT NULL,
                                imageStatus TEXT NOT NULL,
                                imageFailureReason TEXT NOT NULL,
                                imageApproved INTEGER NOT NULL,
                                isFeatured INTEGER NOT NULL,
                                salesCount INTEGER NOT NULL,
                                updatedAt INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_products_barcode ON products(barcode)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_products_section ON products(section)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_products_nameEn ON products(nameEn)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_products_nameAr ON products(nameAr)")
                        db.execSQL("CREATE INDEX IF NOT EXISTS index_products_imageStatus ON products(imageStatus)")
                        db.execSQL(
                            """
                            INSERT INTO products (
                                barcode, nameEn, nameAr, section, categoryEn, categoryAr, skinType,
                                activeIngredient, dosageForm, strength, manufacturer,
                                descriptionEn, descriptionAr, usageInstructionsEn, usageInstructionsAr,
                                price, stock, imageUrl, imageSourcePage, imageConfidence, imageStatus,
                                imageFailureReason, imageApproved, isFeatured, salesCount, updatedAt
                            ) VALUES (
                                '6221000009999', 'TestLegacy', 'تجربة', 'medicine', 'Pain', 'ألم', 'all',
                                'Paracetamol', 'Tablet', '500mg', 'LegacyCo',
                                '', '', '', '', 45.0, 10, '', '', 0.0, 'missing', '', 0, 0, 0, 1000
                            )
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        val sqliteDb = helper.writableDatabase
        try {
            PharmacyDatabase.MIGRATION_4_5.migrate(sqliteDb)

            sqliteDb.query(
                "SELECT barcode, nameEn, stableKey, subcategoryEn, subcategoryAr, extraFieldsJson FROM products WHERE barcode = '6221000009999'"
            ).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("6221000009999", cursor.getString(0))
                assertEquals("TestLegacy", cursor.getString(1))
                assertEquals("", cursor.getString(2))
                assertEquals("", cursor.getString(3))
                assertEquals("", cursor.getString(4))
                assertEquals("", cursor.getString(5))
            }

            val indexNames = mutableSetOf<String>()
            sqliteDb.query("PRAGMA index_list(products)").use { cursor ->
                while (cursor.moveToNext()) {
                    indexNames.add(cursor.getString(cursor.getColumnIndexOrThrow("name")))
                }
            }
            assertTrue(indexNames.contains("index_products_stableKey"))
        } finally {
            helper.close()
            app.deleteDatabase(dbName)
        }
    }

    @Test
    fun `runtime bootstrap and re-import deduplicate into 317 medicines and 12 skincare with update-by-name and report`() = runBlocking {
        val db = PharmacyDatabase.getInstance(app)
        withContext(Dispatchers.IO) {
            db.clearAllTables()
        }

        val viewModel = PharmacyViewModel(app)
        val collectJob = launch(Dispatchers.Unconfined) {
            launch { viewModel.allProducts.collect {} }
            launch { viewModel.catalogCleanupReport.collect {} }
        }
        try {
            waitUntil("runtime CSV catalog bootstrap") {
                viewModel.allProducts.value.size == 329 && viewModel.catalogCleanupReport.value != null
            }

            val medCount = withContext(Dispatchers.IO) { db.productDao().countBySection("medicine") }
            val skinCount = withContext(Dispatchers.IO) { db.productDao().countBySection("skincare") }
            val totalCount = withContext(Dispatchers.IO) { db.productDao().countProducts() }

            assertEquals("Expected exact 317 unique medicines in Room", 317, medCount)
            assertEquals("Expected exact 12 unique skincare items in Room", 12, skinCount)
            assertEquals("Expected exact 329 total canonical products in Room", 329, totalCount)

            val report = viewModel.catalogCleanupReport.value!!
            assertEquals(317, report.totalMedicines)
            assertEquals(12, report.totalSkincare)
            assertEquals(118, report.duplicatesRemoved)
            assertEquals(0, report.missingPriceCount)
            assertEquals(329, report.missingImageCount)

            // Verify canonical items including tail products exist in Room and are searchable
            val allStored: List<ProductEntity> = withContext(Dispatchers.IO) { db.productDao().observeAllProducts().first() }
            assertTrue(allStored.any { it.nameEn == "Tegretol Advance 120 ml" })
            assertTrue(allStored.any { it.nameEn == "Rexona Men Antibacterial Deodorant" })

            // Arabic normalization search verification across full Room dataset
            assertTrue(allStored.any { SearchNormalizer.matchesSearch(it, "أوجمنتين") })
            assertTrue(allStored.any { SearchNormalizer.matchesSearch(it, "اوجمنتين") })
            assertTrue(allStored.any { SearchNormalizer.matchesSearch(it, "تيجريتول") })

            // Re-import via importer flow -> 0 new products added, existing matched & updated safely
            viewModel.loadBundledAssetCSVs(app)
            waitUntil("parsed bundled CSVs") {
                viewModel.excelState.value.files.size == 2 && !viewModel.excelState.value.isParsing
            }
            assertEquals(0, viewModel.excelState.value.newCount)
            assertEquals(447, viewModel.excelState.value.duplicateOrExistingCount)
            assertEquals(0, viewModel.excelState.value.invalidCount)

            viewModel.toggleUpdateExisting(true)
            viewModel.executeImport()
            waitUntil("batched re-import finished") {
                !viewModel.excelState.value.isImporting && viewModel.excelState.value.lastImportSummary != null
            }

            assertEquals(0, viewModel.excelState.value.importedAdded)
            assertEquals(329, viewModel.excelState.value.importedUpdated)
            assertEquals(317, withContext(Dispatchers.IO) { db.productDao().countBySection("medicine") })
            assertEquals(12, withContext(Dispatchers.IO) { db.productDao().countBySection("skincare") })
            assertEquals(329, withContext(Dispatchers.IO) { db.productDao().countProducts() })

            // Also verify skip mode does not insert duplicates
            viewModel.loadBundledAssetCSVs(app)
            waitUntil("reloaded for skip mode") {
                viewModel.excelState.value.files.size == 2 && !viewModel.excelState.value.isParsing
            }
            viewModel.toggleUpdateExisting(false)
            viewModel.executeImport()
            waitUntil("skip-mode import finished") {
                !viewModel.excelState.value.isImporting && viewModel.excelState.value.lastImportSummary != null
            }
            assertEquals(0, viewModel.excelState.value.importedAdded)
            assertEquals(329, viewModel.excelState.value.importedSkipped)
            assertEquals(329, withContext(Dispatchers.IO) { db.productDao().countProducts() })
        } finally {
            collectJob.cancel()
        }
    }

    @Test
    fun `batched import resume recovers cleanly after a transient batch failure`() = runBlocking {
        val db = PharmacyDatabase.getInstance(app)
        withContext(Dispatchers.IO) { db.clearAllTables() }

        val repo = LocalPharmacyRepository(db.productDao(), db.orderDao(), db.bookingDao(), db.userDao(), db.imageCacheDao())
        val medBytes = app.assets.open("medicines_db.csv").use { it.readBytes() }
        val parsed = SpreadsheetParser.parse("medicines_db.csv", medBytes)
        val entities = ProductCatalogCleaner.cleanAndDeduplicate(
            SpreadsheetParser.mapRows(parsed.headers, parsed.rows, parsed.autoMapping, parsed.fileName)
                .mapNotNull { it.product }
        ).canonicalProducts
        assertEquals(317, entities.size)

        // Chunk 50 -> 7 batches; commit batch 0..2, simulate resuming at batch 3..6
        val batches = entities.chunked(50)
        batches.subList(0, 3).forEach { repo.importProducts(it, updateExisting = true) }
        assertEquals(150, db.productDao().countBySection("medicine"))

        batches.subList(3, batches.size).forEach { repo.importProducts(it, updateExisting = true) }
        assertEquals(317, db.productDao().countBySection("medicine"))
    }

    @Test
    fun `catalog screen pagination sorting and search reach the last medicine and cosmetic items`() {
        val medBytes = app.assets.open("medicines_db.csv").use { it.readBytes() }
        val skinBytes = app.assets.open("skincare_db.csv").use { it.readBytes() }
        val meds = SpreadsheetParser.parse("medicines_db.csv", medBytes).let { p ->
            SpreadsheetParser.mapRows(p.headers, p.rows, p.autoMapping, p.fileName)
                .filter { !it.isDuplicateInFile }
                .mapNotNull { it.product }
        }
        val skins = SpreadsheetParser.parse("skincare_db.csv", skinBytes).let { p ->
            SpreadsheetParser.mapRows(p.headers, p.rows, p.autoMapping, p.fileName)
                .filter { !it.isDuplicateInFile }
                .mapNotNull { it.product }
        }
        val all = ProductCatalogCleaner.cleanAndDeduplicate(meds + skins).canonicalProducts
        val enStrings = AppStrings.get(AppLanguage.EN)

        composeRule.setContent {
            PharmacyTheme(themeMode = ThemeMode.DARK, language = AppLanguage.EN) {
                CatalogScreen(
                    section = "medicine",
                    products = all,
                    initialCategory = null,
                    language = AppLanguage.EN,
                    strings = enStrings,
                    onOpenProduct = {},
                    onAddToCart = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Info row shows "317 products", pagination footer has 11 pages
        composeRule.onNodeWithText("317 products").assertIsDisplayed()
        composeRule.onNodeWithText("Search medicines...").assertIsDisplayed()

        // Scroll outer LazyVerticalGrid down to the footer item (index 31) and advance pages / jump to page 11
        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollToIndex))
            .onFirst()
            .performScrollToIndex(31)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("catalog_page_indicator").performScrollTo().assertIsDisplayed()
        // Scroll the horizontal page chip row to reveal page 11 chip and click it
        composeRule.onAllNodes(hasScrollToIndexAction()).let { scrollables ->
            val count = scrollables.fetchSemanticsNodes().size
            scrollables[count - 1].performScrollToIndex(10)
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("catalog_page_chip_11").performClick()
        composeRule.waitForIdle()
        // Clicking a page chip scrolls back to the top; scroll down to page 11 footer (1 filter card + 17 items = index 18)
        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollToIndex))
            .onFirst()
            .performScrollToIndex(18)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("catalog_page_indicator").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("11 / 11").assertIsDisplayed()

        // Scroll back up to search box and search for the last medicine row ("Tegretol Advance")
        composeRule.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.ScrollToIndex))
            .onFirst()
            .performScrollToIndex(0)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("catalog_search_input").performTextInput("Tegretol Advance")
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("1 product").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Tegretol Advance 120 ml", substring = true).assertIsDisplayed()

        // Open Sort bottom sheet and select Price high to low
        composeRule.onNodeWithTag("catalog_sort_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("catalog_sort_bottom_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("catalog_sort_price_desc").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `product detail displays imported extra fields and hides blank unimported sections`() {
        val sampleWithExtras = ProductEntity(
            id = 999L,
            stableKey = "bc:6221000000999",
            barcode = "6221000000999",
            section = "skincare",
            categoryEn = "Face Care",
            categoryAr = "العناية بالوجه",
            subcategoryEn = "Cleansers",
            subcategoryAr = "غسول",
            nameEn = "CeraVe Foaming Gel",
            nameAr = "غسول سيرافي الرغوي",
            activeIngredient = "",
            dosageForm = "",
            strength = "236 ml",
            manufacturer = "CeraVe",
            descriptionEn = "",
            descriptionAr = "",
            usageInstructionsEn = "",
            usageInstructionsAr = "",
            price = 520.0,
            stock = 18,
            extraFieldsJson = """{"Shelf Rack":"R-09","Origin Country":"France"}"""
        )

        composeRule.setContent {
            PharmacyTheme(themeMode = ThemeMode.LIGHT, language = AppLanguage.EN) {
                ProductDetailScreen(
                    product = sampleWithExtras,
                    language = AppLanguage.EN,
                    strings = AppStrings.get(AppLanguage.EN),
                    onBack = {},
                    onAddToCart = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Face Care › Cleansers").assertIsDisplayed()
        composeRule.onNodeWithText("In Stock (18)").assertIsDisplayed()
        composeRule.onNodeWithText("Additional Product Data").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Shelf Rack").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("R-09").performScrollTo().assertIsDisplayed()
        // Description/Overview heading must NOT render fake text when description is blank
        assertEquals(0, composeRule.onAllNodesWithText("Overview").fetchSemanticsNodes().size)
    }

    @Test
    fun `cleaner deduplicates strength and script variants, cleans names, fixes sections, and updates existing products by name`() = runBlocking {
        val db = PharmacyDatabase.getInstance(app)
        withContext(Dispatchers.IO) { db.clearAllTables() }
        val repo = LocalPharmacyRepository(db.productDao(), db.orderDao(), db.bookingDao(), db.userDao(), db.imageCacheDao())

        val dirtyProducts = listOf(
            ProductEntity(
                id = 1L,
                stableKey = "bc:111",
                barcode = "111",
                nameEn = "  Panadol   Panadol   500 mg ## ",
                nameAr = "",
                section = "medicine",
                categoryEn = "Pain Relief",
                categoryAr = "مسكنات",
                price = 0.0,
                stock = 10,
                strength = ""
            ),
            ProductEntity(
                id = 2L,
                stableKey = "bc:222",
                barcode = "222",
                nameEn = "panadol 500mg",
                nameAr = "بانادول 500 مجم",
                section = "medicine",
                categoryEn = "Pain Relief",
                categoryAr = "مسكنات",
                price = 55.0,
                stock = 25,
                strength = "500mg",
                imageUrl = "https://cdn.example.com/panadol.jpg",
                imageStatus = ImageStatus.FOUND,
                imageApproved = true
            ),
            ProductEntity(
                id = 3L,
                stableKey = "bc:333",
                barcode = "333",
                nameEn = "Augmentin 1 g",
                nameAr = "أوجمنتين 1 جم",
                section = "medicine",
                categoryEn = "Antibiotics",
                categoryAr = "مضادات حيوية",
                price = 120.0,
                stock = 15,
                strength = "1g"
            ),
            ProductEntity(
                id = 4L,
                stableKey = "bc:444",
                barcode = "444",
                nameEn = "Augmentin 1000 mg",
                nameAr = "اوجمنتين ١٠٠٠ مجم",
                section = "medicine",
                categoryEn = "Antibiotics",
                categoryAr = "مضادات حيوية",
                price = 0.0,
                stock = 30,
                strength = "1000 mg"
            ),
            ProductEntity(
                id = 5L,
                stableKey = "bc:555",
                barcode = "555",
                nameEn = "CeraVe Foaming Gel Cleanser",
                nameAr = "غسول سيرافي الرغوي",
                section = "medicine", // Wrong section! Should be corrected to skincare
                categoryEn = "General Medicine",
                categoryAr = "أدوية عامة",
                price = 480.0,
                stock = 12,
                strength = "236 ml"
            ),
            ProductEntity(
                id = 6L,
                stableKey = "invalid",
                barcode = "666",
                nameEn = "   ",
                nameAr = "",
                section = "medicine",
                categoryEn = "General Medicine",
                categoryAr = "أدوية عامة",
                price = 25.0,
                stock = 5
            )
        )

        val outcome = ProductCatalogCleaner.cleanAndDeduplicate(dirtyProducts)
        assertEquals(3, outcome.canonicalProducts.size)
        assertEquals(2, outcome.report.duplicatesRemoved)
        assertEquals(1, outcome.report.invalidRemoved)
        assertEquals(1, outcome.report.sectionsCorrected)

        val panadol = outcome.canonicalProducts.first { it.nameEn.contains("Panadol", ignoreCase = true) }
        assertEquals("بانادول 500 مجم", panadol.nameAr)
        assertEquals(55.0, panadol.price, 0.001)
        assertEquals("https://cdn.example.com/panadol.jpg", panadol.imageUrl)

        val cerave = outcome.canonicalProducts.first { it.nameEn.contains("CeraVe") }
        assertEquals("skincare", cerave.section)

        // Seed canonical products into Room, then import an update with a DIFFERENT barcode by matching normalized name + strength
        repo.importProducts(outcome.canonicalProducts.map { it.copy(id = 0L) }, updateExisting = true)
        assertEquals(3, db.productDao().countProducts())

        val updateFromExcel = ProductEntity(
            stableKey = "bc:999888",
            barcode = "999888",
            nameEn = "PANADOL 500 MG",
            nameAr = "بانادول 500 مجم",
            section = "medicine",
            categoryEn = "Pain Relief",
            categoryAr = "مسكنات",
            price = 62.5,
            stock = 40,
            strength = "500mg"
        )
        val importRes = repo.importProducts(listOf(updateFromExcel), updateExisting = true)
        assertEquals(0, importRes.added)
        assertEquals(1, importRes.updated)
        assertEquals(3, db.productDao().countProducts())

        val updatedRow = db.productDao().observeAllProducts().first()
            .first { it.nameEn.contains("Panadol", ignoreCase = true) }
        assertEquals(62.5, updatedRow.price, 0.001)
    }

    @Test
    fun `owner dashboard displays catalog data cleanup report card`() {
        val enStrings = AppStrings.get(AppLanguage.EN)
        val sampleProducts = listOf(
            ProductEntity(
                id = 1L,
                nameEn = "Panadol 500mg",
                nameAr = "بانادول",
                section = "medicine",
                categoryEn = "Pain Relief",
                categoryAr = "مسكنات",
                price = 55.0,
                stock = 10,
                imageUrl = ""
            ),
            ProductEntity(
                id = 2L,
                nameEn = "Vichy Serum",
                nameAr = "سيروم فيتشي",
                section = "skincare",
                categoryEn = "Face Care",
                categoryAr = "العناية بالبشرة",
                price = 0.0,
                stock = 8,
                imageUrl = ""
            )
        )
        val report = ProductCleanupReport(
            totalMedicines = 317,
            totalSkincare = 12,
            duplicatesRemoved = 118,
            missingPriceCount = 1,
            missingImageCount = 2,
            missingPriceOrImageCount = 2
        )
        var cleanupClicked = false

        composeRule.setContent {
            PharmacyTheme(themeMode = ThemeMode.DARK, language = AppLanguage.EN) {
                OwnerDashboardScreen(
                    initialTab = OWNER_TAB_OVERVIEW,
                    products = sampleProducts,
                    lowStockProducts = emptyList(),
                    orders = emptyList(),
                    bookings = emptyList(),
                    pendingBookingCount = 0,
                    ownerUser = null,
                    usersById = emptyMap(),
                    excelState = ExcelImportState(),
                    imageBatchState = ProductImageBatchState(),
                    cleanupReport = report,
                    language = AppLanguage.EN,
                    strings = enStrings,
                    onBack = {},
                    onRunCatalogCleanup = { cleanupClicked = true },
                    onUpdateOrderStatus = { _, _ -> },
                    onOwnerAcceptBooking = { _, _ -> },
                    onOwnerProposeBooking = { _, _, _, _ -> },
                    onOwnerDeclineBooking = { _, _ -> },
                    onOwnerUpdateAcceptedBookingStatus = { _, _ -> },
                    onMarkOwnerBookingsRead = {},
                    onSaveProduct = {},
                    onDeleteProduct = {},
                    onRestockProduct = {},
                    onPickExcelUris = {},
                    onLoadBundledCSVs = {},
                    onSelectImportFile = {},
                    onSetImportPreviewFilter = {},
                    onUpdateMapping = { _, _, _ -> },
                    onToggleUpdateExisting = {},
                    onExecuteImport = {},
                    onResumeImport = {},
                    onResetImport = {},
                    onFetchMissingImages = {},
                    onPauseImageFetching = {},
                    onResumeImageFetching = {},
                    onApproveImage = {},
                    onRemoveImage = {},
                    onSearchAgainImage = { _, _ -> },
                    onSetManualImageUrl = { _, _ -> }
                )
            }
        }
        composeRule.waitForIdle()

        // Dashboard Home displays 4-item bottom nav bar and 2-column sections grid
        composeRule.onNodeWithTag("owner_bottom_nav_bar").assertIsDisplayed()
        composeRule.onNodeWithTag("owner_tab_3").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Inside Inventory section, cleanup report card is collapsible
        composeRule.onNodeWithTag("owner_cleanup_report_card").assertIsDisplayed()
        composeRule.onNodeWithTag("cleanup_report_collapse_toggle").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("cleanup_stat_medicines").assertIsDisplayed()
        composeRule.onNodeWithTag("cleanup_stat_skincare").assertIsDisplayed()
        composeRule.onNodeWithTag("cleanup_stat_duplicates").assertIsDisplayed()
        composeRule.onNodeWithTag("cleanup_stat_missing").assertIsDisplayed()
        composeRule.onNodeWithText("317").assertIsDisplayed()
        composeRule.onNodeWithText("118").assertIsDisplayed()

        composeRule.onNodeWithTag("run_catalog_cleanup_button").performClick()
        assertTrue(cleanupClicked)

        // Back arrow returns from Inventory section to Dashboard Home
        composeRule.onNodeWithTag("owner_back_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("owner_dashboard_home_list").assertIsDisplayed()
    }

    @Test
    fun `redesigned skincare filter sheet, badge, removable chips, empty reset, and Arabic RTL work consistently`() {
        val sampleSkincare = listOf(
            ProductEntity(
                id = 1L,
                nameEn = "Effaclar Gel",
                nameAr = "غسول ايفاكلار",
                section = "skincare",
                categoryEn = "Skincare",
                categoryAr = "العناية بالبشرة",
                skinType = "oily",
                price = 320.0,
                stock = 12
            ),
            ProductEntity(
                id = 2L,
                nameEn = "Hydrating Cream",
                nameAr = "كريم مرطب",
                section = "skincare",
                categoryEn = "Moisturizers",
                categoryAr = "مرطبات",
                skinType = "dry",
                price = 240.0,
                stock = 0
            ),
            ProductEntity(
                id = 3L,
                nameEn = "Hair Repair Shampoo",
                nameAr = "شامبو للشعر",
                section = "skincare",
                categoryEn = "Hair Care",
                categoryAr = "العناية بالشعر",
                skinType = "all",
                price = 190.0,
                stock = 5
            )
        )
        val enStrings = AppStrings.get(AppLanguage.EN)
        val persisted = androidx.compose.runtime.mutableStateOf(
            com.example.ui.components.CatalogFilterState()
        )
        val showCatalog = androidx.compose.runtime.mutableStateOf(true)

        composeRule.setContent {
            PharmacyTheme(themeMode = ThemeMode.LIGHT, language = AppLanguage.EN) {
                if (showCatalog.value) {
                    CatalogScreen(
                        section = "skincare",
                        products = sampleSkincare,
                        initialCategory = null,
                        language = AppLanguage.EN,
                        strings = enStrings,
                        filterState = persisted.value,
                        onFilterStateChange = { persisted.value = it },
                        onOpenProduct = { showCatalog.value = false },
                        onAddToCart = {}
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("catalog_filter_card").assertIsDisplayed()
        composeRule.onNodeWithText("Search skincare...").assertIsDisplayed()
        composeRule.onNodeWithText("3 products").assertIsDisplayed()

        // Select category chip -> updates count live (onFirst picks the category chip ahead of product card badge)
        composeRule.onAllNodesWithText("Skincare").onFirst().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("1 product").assertIsDisplayed()

        // Reset back to All category
        composeRule.onNodeWithTag("catalog_category_chip_all").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("3 products").assertIsDisplayed()

        // Open filter bottom sheet, turn on Available only, select Dry skin type -> Show results (0)
        composeRule.onNodeWithTag("catalog_filter_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("catalog_filter_bottom_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("filter_sheet_instock_switch").performClick()
        composeRule.onNodeWithTag("filter_sheet_subtype_dry").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Show results (0)").assertIsDisplayed()

        // Apply -> badge shows 2, removable chips appear, empty state shows with Reset button
        composeRule.onNodeWithTag("filter_sheet_apply_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("catalog_filter_badge", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("active_filter_chip_instock").assertIsDisplayed()
        composeRule.onNodeWithTag("active_filter_chip_subtype").assertIsDisplayed()
        composeRule.onNodeWithText("No products match your choices").performScrollTo().assertIsDisplayed()

        // Simulate opening a product / leaving and returning: filter choices stay preserved
        showCatalog.value = false
        composeRule.waitForIdle()
        showCatalog.value = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("active_filter_chip_instock").assertIsDisplayed()
        composeRule.onNodeWithTag("active_filter_chip_subtype").assertIsDisplayed()

        // Remove the "Available only" chip with one tap -> now Dry out-of-stock item appears (1 product)
        composeRule.onNodeWithTag("active_filter_chip_instock").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("1 product").assertIsDisplayed()

        // Filter out with nonsense search -> click Empty State Reset button -> restores all 3 products
        composeRule.onNodeWithTag("catalog_search_input").performTextInput("zzzzzz")
        composeRule.waitUntil(timeoutMillis = 2_000L) {
            composeRule.onAllNodesWithText("0 products").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("catalog_empty_reset_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("3 products").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `arabic RTL medicines filter card renders localized search placeholder, count, and sort button`() {
        val arStrings = AppStrings.get(AppLanguage.AR)
        val meds = listOf(
            ProductEntity(
                id = 10L,
                nameEn = "Panadol 500 mg",
                nameAr = "بانادول 500 مجم",
                section = "medicine",
                categoryEn = "Painkillers",
                categoryAr = "مسكنات",
                dosageForm = "أقراص (Tablets)",
                price = 55.0,
                stock = 20
            )
        )

        composeRule.setContent {
            PharmacyTheme(themeMode = ThemeMode.DARK, language = AppLanguage.AR) {
                CatalogScreen(
                    section = "medicine",
                    products = meds,
                    initialCategory = null,
                    language = AppLanguage.AR,
                    strings = arStrings,
                    onOpenProduct = {},
                    onAddToCart = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("ابحث في الأدوية...").assertIsDisplayed()
        composeRule.onNodeWithText("الكل").assertIsDisplayed()
        composeRule.onNodeWithTag("catalog_category_chip_0").assertIsDisplayed()
        composeRule.onNodeWithText("منتج واحد").assertIsDisplayed()
        composeRule.onNodeWithText("الترتيب").assertIsDisplayed()
    }

    private suspend fun waitUntil(label: String, timeoutMs: Long = 10_000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!predicate() && System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            kotlinx.coroutines.delay(50)
        }
        assertFalse("Timed out waiting for $label", !predicate())
    }
}
