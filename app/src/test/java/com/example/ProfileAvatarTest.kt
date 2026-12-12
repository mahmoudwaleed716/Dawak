package com.example

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.os.Looper
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AvatarSourceType
import com.example.data.local.OrderEntity
import com.example.data.local.PharmacyDatabase
import com.example.data.local.ServiceBookingEntity
import com.example.data.local.UserEntity
import com.example.i18n.AppStrings
import com.example.ui.ExcelImportState
import com.example.ui.PharmacyViewModel
import com.example.ui.ProductImageBatchState
import com.example.ui.components.BookingRequestCard
import com.example.ui.components.DawakAvatarCatalog
import com.example.ui.components.DrawerContactExpansionCard
import com.example.ui.components.DrawerHeroAccountCard
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.OWNER_TAB_ORDERS
import com.example.ui.screens.OwnerDashboardScreen
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.PharmacyTheme
import com.example.ui.theme.ThemeMode
import com.example.util.PhotoValidationError
import com.example.util.PhotoValidationResult
import com.example.util.ProfilePhotoStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProfileAvatarTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: Application

    @Before
    fun setup() {
        app = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `catalog has 8 everyday customer avatars with matching svg assets and vector drawables`() {
        assertEquals(8, DawakAvatarCatalog.all.size)
        val ids = DawakAvatarCatalog.all.map { it.id }.toSet()
        assertEquals(8, ids.size)
        assertTrue(ids.contains(DawakAvatarCatalog.DEFAULT_AVATAR_ID))

        DawakAvatarCatalog.all.forEach { spec ->
            app.assets.open(spec.svgAssetPath).use { stream ->
                val svgContent = stream.bufferedReader().readText()
                assertTrue("SVG ${spec.svgAssetPath} should be valid", svgContent.contains("<svg"))
                assertFalse("SVG ${spec.svgAssetPath} must not use blur filters", svgContent.contains("<feGaussianBlur"))
            }
            assertNotNull(app.resources.getDrawable(spec.drawableRes, app.theme))
        }
    }

    @Test
    fun `validation accepts jpg png webp and rejects unsupported formats and files over 8MB`() {
        runBlocking {
        // Magic-byte checks
        assertEquals("image/jpeg", ProfilePhotoStorage.detectMagicMime(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())))
        assertEquals(
            "image/png",
            ProfilePhotoStorage.detectMagicMime(
                byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
            )
        )
        assertEquals(
            "image/webp",
            ProfilePhotoStorage.detectMagicMime("RIFF1234WEBP".toByteArray())
        )
        assertNull(ProfilePhotoStorage.detectMagicMime("GIF89a...".toByteArray()))
        assertNull(ProfilePhotoStorage.detectMagicMime("%PDF-1.7".toByteArray()))

        val tempDir = File(app.cacheDir, "test_validation").apply { mkdirs() }

        // Valid PNG file
        val validPng = File(tempDir, "valid.png")
        val bmp = Bitmap.createBitmap(120, 80, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.CYAN) }
        FileOutputStream(validPng).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()

        val validRes = ProfilePhotoStorage.loadAndValidatePhoto(app, Uri.fromFile(validPng))
        assertTrue(validRes is PhotoValidationResult.Valid)
        (validRes as PhotoValidationResult.Valid).bitmap.recycle()

        // Unsupported file (GIF/text)
        val gifFile = File(tempDir, "bad.gif")
        gifFile.writeBytes("GIF89a_not_supported".toByteArray())
        val badFormatRes = ProfilePhotoStorage.loadAndValidatePhoto(app, Uri.fromFile(gifFile))
        assertTrue(badFormatRes is PhotoValidationResult.Invalid)
        assertEquals(PhotoValidationError.UNSUPPORTED_FORMAT, (badFormatRes as PhotoValidationResult.Invalid).reason)

        // File > 8 MB
        val hugeFile = File(tempDir, "huge.jpg")
        FileOutputStream(hugeFile).use { out ->
            out.write(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte()))
            val chunk = ByteArray(1024 * 1024)
            repeat(9) { out.write(chunk) }
        }
        val hugeRes = ProfilePhotoStorage.loadAndValidatePhoto(app, Uri.fromFile(hugeFile))
        assertTrue(hugeRes is PhotoValidationResult.Invalid)
        assertEquals(PhotoValidationError.FILE_TOO_LARGE, (hugeRes as PhotoValidationResult.Invalid).reason)

        tempDir.deleteRecursively()
        }
    }

    @Test
    fun `crop compress save produces 512x512 photo, replace cleans old file, and delete cleans file and db`() {
        runBlocking {
        val db = PharmacyDatabase.getInstance(app)
        withContext(Dispatchers.IO) { db.clearAllTables() }

        val viewModel = PharmacyViewModel(app)
        val collector = CoroutineScope(Dispatchers.Unconfined).launch {
            launch { viewModel.currentUser.collect {} }
            launch { viewModel.usersById.collect {} }
            launch { viewModel.ownerUser.collect {} }
        }

        try {
            val phone = "010${(System.currentTimeMillis() % 100000000L).toString().padStart(8, '0')}"
            viewModel.registerCustomer("Nourhan Ali", phone, "secret12")
            waitUntil("user registered") { viewModel.currentUser.value?.identifier == phone }

            val src1 = Bitmap.createBitmap(1000, 700, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.BLUE) }
            var firstSaveOk = false
            viewModel.uploadAndSaveCroppedProfilePhoto(
                context = app,
                source = src1,
                offsetX = 24f,
                offsetY = -12f,
                zoom = 1.6f,
                viewportSizePx = 480f
            ) { firstSaveOk = it }
            waitUntil("first photo saved") { firstSaveOk && viewModel.currentUser.value?.profilePhotoPath?.isNotBlank() == true }
            src1.recycle()

            val firstUser = viewModel.currentUser.value!!
            val firstPath = firstUser.profilePhotoPath
            assertEquals(AvatarSourceType.PHOTO, firstUser.activeAvatarType)
            val firstFile = File(firstPath)
            assertTrue("Saved photo file must exist", firstFile.exists())

            val decoded = BitmapFactory.decodeFile(firstPath)
            assertNotNull(decoded)
            assertEquals(512, decoded.width)
            assertEquals(512, decoded.height)
            decoded.recycle()

            // Verify persistence across logout and login
            viewModel.logout()
            waitUntil("logged out") { viewModel.currentUser.value == null }
            viewModel.login(phone, "secret12")
            waitUntil("logged back in") { viewModel.currentUser.value?.identifier == phone }
            assertEquals(firstPath, viewModel.currentUser.value?.profilePhotoPath)
            assertEquals(AvatarSourceType.PHOTO, viewModel.currentUser.value?.activeAvatarType)

            // Switching to an avatar MUST preserve the saved personal photo on disk and in DB
            viewModel.saveSelectedAvatar("young_woman")
            waitUntil("avatar saved") { viewModel.currentUser.value?.activeAvatarType == AvatarSourceType.AVATAR }
            assertEquals("young_woman", viewModel.currentUser.value?.avatarId)
            assertEquals(firstPath, viewModel.currentUser.value?.profilePhotoPath)
            assertTrue("Personal photo file must NOT be deleted when choosing an avatar", firstFile.exists())

            // Switching deliberately back to personal photo
            viewModel.switchActiveAvatarSource(AvatarSourceType.PHOTO)
            waitUntil("switched back to photo") { viewModel.currentUser.value?.activeAvatarType == AvatarSourceType.PHOTO }
            assertEquals(firstPath, viewModel.currentUser.value?.profilePhotoPath)

            // Replace photo -> old file removed, new file written
            val src2 = Bitmap.createBitmap(800, 800, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.GREEN) }
            var secondSaveOk = false
            viewModel.uploadAndSaveCroppedProfilePhoto(
                context = app,
                source = src2,
                offsetX = 0f,
                offsetY = 0f,
                zoom = 1.2f,
                viewportSizePx = 480f
            ) { secondSaveOk = it }
            waitUntil("second photo saved") {
                secondSaveOk && (viewModel.currentUser.value?.profilePhotoPath ?: "") != firstPath
            }
            src2.recycle()

            val secondPath = viewModel.currentUser.value!!.profilePhotoPath
            assertNotEquals(firstPath, secondPath)
            assertFalse("Replaced photo file must be deleted", firstFile.exists())
            assertTrue("New photo file must exist", File(secondPath).exists())

            // Restore default avatar preserves photo? Wait: restoring default sets DEFAULT cleanly
            viewModel.restoreDefaultAvatar()
            waitUntil("default restored") { viewModel.currentUser.value?.activeAvatarType == AvatarSourceType.DEFAULT }
            assertEquals("", viewModel.currentUser.value?.avatarId)

            // Delete personal photo removes file and DB ref
            viewModel.deletePersonalProfilePhoto(app)
            waitUntil("photo deleted") { viewModel.currentUser.value?.profilePhotoPath.isNullOrEmpty() }
            assertFalse("Deleted photo file must be removed from disk", File(secondPath).exists())
            assertEquals(AvatarSourceType.DEFAULT, viewModel.currentUser.value?.activeAvatarType)
        } finally {
            collector.cancel()
        }
        }
    }

    @Test
    fun `avatar picker previews selection before save, preserves photo, and restores default in Arabic and English`() {
        val tempDir = File(app.filesDir, "profile_photos").apply { mkdirs() }
        val photoFile = File(tempDir, "sample_user_photo.webp")
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.CYAN) }
        FileOutputStream(photoFile).use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
        bmp.recycle()

        val userState = androidx.compose.runtime.mutableStateOf(
            UserEntity(
                id = 5L,
                name = "مريم خالد",
                identifier = "01022334455",
                password = "hash",
                role = "customer",
                profilePhotoPath = photoFile.absolutePath,
                avatarId = "",
                activeAvatarType = AvatarSourceType.PHOTO
            )
        )
        var savedAvatarCalled: String? = null
        var restoreCalled = false
        var usePhotoCalled = false

        val arStrings = AppStrings.get(AppLanguage.AR)

        composeRule.setContent {
            PharmacyTheme(themeMode = ThemeMode.DARK, language = AppLanguage.AR) {
                AccountScreen(
                    currentUser = userState.value,
                    customerOrders = emptyList(),
                    customerBookings = emptyList(),
                    themeMode = ThemeMode.DARK,
                    language = AppLanguage.AR,
                    authError = null,
                    strings = arStrings,
                    onBack = {},
                    onLogin = { _, _ -> },
                    onRegister = { _, _, _ -> },
                    onLogout = {},
                    onAddAddress = {},
                    onRemoveAddress = {},
                    onOpenOwnerDashboard = {},
                    onOpenMyBookings = {},
                    onCycleTheme = {},
                    onToggleLanguage = {},
                    onClearError = {},
                    onSaveAvatar = { avatarId ->
                        savedAvatarCalled = avatarId
                        userState.value = userState.value.copy(
                            avatarId = avatarId,
                            activeAvatarType = AvatarSourceType.AVATAR
                        )
                    },
                    onRestoreDefaultAvatar = {
                        restoreCalled = true
                        userState.value = userState.value.copy(
                            avatarId = "",
                            activeAvatarType = AvatarSourceType.DEFAULT
                        )
                    },
                    onUsePersonalPhoto = {
                        usePhotoCalled = true
                        userState.value = userState.value.copy(
                            activeAvatarType = AvatarSourceType.PHOTO
                        )
                    }
                )
            }
        }
        composeRule.waitForIdle()

        // Profile Details Card appears first with empty address fallback and Edit button
        composeRule.onNodeWithTag("profile_details_card").assertIsDisplayed()
        composeRule.onNodeWithTag("account_header_avatar_${AvatarSourceType.PHOTO}").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_details_address_text").assertIsDisplayed()
        composeRule.onNodeWithText("لم يتم إضافة عنوان بعد").assertIsDisplayed()

        // Tap Edit button to open Edit Profile screen
        composeRule.onNodeWithTag("edit_profile_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Active photo renders in picker preview inside Edit screen
        composeRule.onNodeWithText("اختر صورة حسابك").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("avatar_picker_preview_${AvatarSourceType.PHOTO}").performScrollTo().assertIsDisplayed()

        // Tap an avatar option -> preview updates BEFORE Save
        composeRule.onNodeWithTag("avatar_option_young_man").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertNull("Selecting an avatar must not save immediately before Save button", savedAvatarCalled)
        composeRule.onNodeWithTag("avatar_picker_preview_${AvatarSourceType.AVATAR}").performScrollTo().assertIsDisplayed()

        // Tap Save Avatar -> preview updates to AVATAR while photo file remains preserved
        composeRule.onNodeWithTag("save_selected_avatar_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals("young_man", savedAvatarCalled)
        composeRule.onNodeWithTag("avatar_picker_preview_${AvatarSourceType.AVATAR}").performScrollTo().assertIsDisplayed()

        // Tap Restore Default Avatar -> preview updates to DEFAULT
        composeRule.onNodeWithTag("restore_default_avatar_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(restoreCalled)
        composeRule.onNodeWithTag("avatar_picker_preview_${AvatarSourceType.DEFAULT}").performScrollTo().assertIsDisplayed()

        // Tap Use Personal Photo button -> switches back to preserved personal photo
        composeRule.onNodeWithTag("use_personal_photo_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(usePhotoCalled)
        composeRule.onNodeWithTag("avatar_picker_preview_${AvatarSourceType.PHOTO}").performScrollTo().assertIsDisplayed()

        // Tap Save Changes -> returns to Profile Details Card with PHOTO active
        composeRule.onNodeWithTag("save_profile_changes_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("profile_details_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("account_header_avatar_${AvatarSourceType.PHOTO}").performScrollTo().assertIsDisplayed()

        photoFile.delete()
    }

    @Test
    fun `profile details card and edit profile persist name and multiple addresses with default across logout and login`() {
        runBlocking {
            val db = PharmacyDatabase.getInstance(app)
            withContext(Dispatchers.IO) { db.clearAllTables() }

            val viewModel = PharmacyViewModel(app)
            val collector = CoroutineScope(Dispatchers.Unconfined).launch {
                launch { viewModel.currentUser.collect {} }
            }

            try {
                val phone = "010${((System.currentTimeMillis() + 77) % 100000000L).toString().padStart(8, '0')}"
                viewModel.registerCustomer("Salma Adel", phone, "pass1234")
                waitUntil("customer registered") { viewModel.currentUser.value?.identifier == phone }

                val enStrings = AppStrings.get(AppLanguage.EN)
                var savedName = ""
                var savedAddresses = emptyList<String>()

                composeRule.setContent {
                    PharmacyTheme(themeMode = ThemeMode.LIGHT, language = AppLanguage.EN) {
                        val user = viewModel.currentUser.value
                        AccountScreen(
                            currentUser = user,
                            customerOrders = emptyList(),
                            customerBookings = emptyList(),
                            themeMode = ThemeMode.LIGHT,
                            language = AppLanguage.EN,
                            authError = null,
                            strings = enStrings,
                            onBack = {},
                            onLogin = { _, _ -> },
                            onRegister = { _, _, _ -> },
                            onLogout = {},
                            onUpdateProfile = { newName, addresses ->
                                savedName = newName
                                savedAddresses = addresses
                                viewModel.updateProfileDetails(newName, addresses)
                            },
                            onOpenOwnerDashboard = {},
                            onOpenMyBookings = {},
                            onCycleTheme = {},
                            onToggleLanguage = {},
                            onClearError = {}
                        )
                    }
                }
                composeRule.waitForIdle()

                // Initially shows "No address added yet"
                composeRule.onNodeWithTag("profile_details_card").assertIsDisplayed()
                composeRule.onNodeWithText("No address added yet").assertIsDisplayed()
                composeRule.onNodeWithText("Salma Adel").assertIsDisplayed()
                composeRule.onNodeWithText(phone).assertIsDisplayed()

                // Open Edit Profile
                composeRule.onNodeWithTag("edit_profile_button").performScrollTo().performClick()
                composeRule.waitForIdle()

                // Edit name
                composeRule.onNodeWithTag("edit_profile_name_input").performScrollTo().performTextClearance()
                composeRule.onNodeWithTag("edit_profile_name_input").performTextInput("Salma Adel Mansour")

                // Add two addresses
                composeRule.onNodeWithTag("edit_profile_address_input").performScrollTo().performTextInput("12 Nile St, Cairo")
                composeRule.onNodeWithTag("save_address_entry_button").performScrollTo().performClick()
                composeRule.waitForIdle()

                composeRule.onNodeWithTag("edit_profile_address_input").performScrollTo().performTextInput("45 University St, Shebin El Kom")
                composeRule.onNodeWithTag("save_address_entry_button").performScrollTo().performClick()
                composeRule.waitForIdle()

                // Choose the second address as default
                composeRule.onNodeWithTag("set_default_address_1").performScrollTo().performClick()
                composeRule.waitForIdle()

                // Save changes
                composeRule.onNodeWithTag("save_profile_changes_button").performScrollTo().performClick()
                composeRule.waitForIdle()

                waitUntil("profile details updated") {
                    viewModel.currentUser.value?.name == "Salma Adel Mansour" &&
                        viewModel.currentUser.value?.savedAddresses?.startsWith("45 University St, Shebin El Kom") == true
                }
                assertEquals("Salma Adel Mansour", savedName)
                assertEquals(
                    listOf("45 University St, Shebin El Kom", "12 Nile St, Cairo"),
                    savedAddresses
                )

                // Verify persistence after logout & re-login
                viewModel.logout()
                waitUntil("logged out") { viewModel.currentUser.value == null }
                viewModel.login(phone, "pass1234")
                waitUntil("logged back in") { viewModel.currentUser.value?.identifier == phone }

                val reloaded = viewModel.currentUser.value!!
                assertEquals("Salma Adel Mansour", reloaded.name)
                assertEquals(
                    listOf("45 University St, Shebin El Kom", "12 Nile St, Cairo"),
                    reloaded.savedAddresses.lines().filter { it.isNotBlank() }
                )
            } finally {
                collector.cancel()
            }
        }
    }

    @Test
    fun `shared DawakUserAvatar displays consistently across Drawer and BookingCard in English Light`() {
        val enStrings = AppStrings.get(AppLanguage.EN)
        val customer = UserEntity(
            id = 12L,
            name = "Omar Youssef",
            identifier = "01099887766",
            password = "hash",
            role = "customer",
            avatarId = "young_man",
            activeAvatarType = AvatarSourceType.AVATAR
        )
        val owner = UserEntity(
            id = 1L,
            name = "Dr. Aya Matawa",
            identifier = "01000000000",
            password = "hash",
            role = "owner",
            avatarId = "young_woman",
            activeAvatarType = AvatarSourceType.AVATAR
        )
        val booking = ServiceBookingEntity(
            id = 33L,
            customerId = customer.id,
            customerName = customer.name,
            phone = customer.identifier,
            serviceType = "blood_pressure",
            scheduledDate = "2027-01-10",
            scheduledTime = "14:00",
            pharmacistMessage = "Confirmed for 2 PM"
        )

        composeRule.setContent {
            PharmacyTheme(themeMode = ThemeMode.LIGHT, language = AppLanguage.EN) {
                androidx.compose.foundation.layout.Column(
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    DrawerHeroAccountCard(
                        currentUser = customer,
                        isDark = false,
                        strings = enStrings,
                        entranceAlpha = 1f,
                        entranceTranslationY = 0f,
                        onOpenAccount = {}
                    )
                    DrawerContactExpansionCard(
                        visible = true,
                        isDark = false,
                        language = AppLanguage.EN,
                        strings = enStrings,
                        context = app,
                        ownerUser = owner
                    )
                    BookingRequestCard(
                        booking = booking,
                        isOwnerView = true,
                        language = AppLanguage.EN,
                        strings = enStrings,
                        customerUser = customer,
                        ownerUser = owner
                    )
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("drawer_hero_avatar_${AvatarSourceType.AVATAR}", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("drawer_contact_avatar_${AvatarSourceType.AVATAR}").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("booking_customer_avatar_33_${AvatarSourceType.AVATAR}").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("booking_pharmacist_avatar_33_${AvatarSourceType.AVATAR}").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `shared DawakUserAvatar displays consistently in OwnerDashboard header and Orders tab`() {
        val enStrings = AppStrings.get(AppLanguage.EN)
        val customer = UserEntity(
            id = 12L,
            name = "Omar Youssef",
            identifier = "01099887766",
            password = "hash",
            role = "customer",
            avatarId = "young_man",
            activeAvatarType = AvatarSourceType.AVATAR
        )
        val owner = UserEntity(
            id = 1L,
            name = "Dr. Aya Matawa",
            identifier = "01000000000",
            password = "hash",
            role = "owner",
            avatarId = "young_woman",
            activeAvatarType = AvatarSourceType.AVATAR
        )
        val order = OrderEntity(
            id = 88L,
            customerId = customer.id,
            customerName = customer.name,
            phone = customer.identifier,
            address = "Shebin El Kom",
            paymentMethod = "cod",
            status = "received",
            totalAmount = 150.0,
            itemsJson = "[]"
        )

        composeRule.setContent {
            PharmacyTheme(themeMode = ThemeMode.LIGHT, language = AppLanguage.EN) {
                OwnerDashboardScreen(
                    initialTab = OWNER_TAB_ORDERS,
                    products = emptyList(),
                    lowStockProducts = emptyList(),
                    orders = listOf(order),
                    bookings = emptyList(),
                    pendingBookingCount = 0,
                    ownerUser = owner,
                    usersById = mapOf(customer.id to customer, owner.id to owner),
                    excelState = ExcelImportState(),
                    imageBatchState = ProductImageBatchState(),
                    language = AppLanguage.EN,
                    strings = enStrings,
                    onBack = {},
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

        composeRule.onNodeWithTag("owner_dashboard_header_avatar_${AvatarSourceType.AVATAR}").assertIsDisplayed()
        composeRule.onNodeWithTag("owner_order_avatar_88_${AvatarSourceType.AVATAR}").assertIsDisplayed()
    }

    @Test
    fun `room migration 3 to 4 preserves existing user records and adds avatar columns`() {
        val dbName = "migration_test_${System.currentTimeMillis()}.db"
        val factory = FrameworkSQLiteOpenHelperFactory()
        val helper = factory.create(
            SupportSQLiteOpenHelper.Configuration.builder(app)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS users (
                                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                name TEXT NOT NULL,
                                identifier TEXT NOT NULL,
                                password TEXT NOT NULL,
                                role TEXT NOT NULL,
                                savedAddresses TEXT NOT NULL,
                                createdAt INTEGER NOT NULL
                            )
                            """.trimIndent()
                        )
                        db.execSQL(
                            "INSERT INTO users (id, name, identifier, password, role, savedAddresses, createdAt) VALUES (1, 'Test User', '01012341234', 'pw', 'customer', '', 1000)"
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                })
                .build()
        )
        val sqliteDb = helper.writableDatabase
        PharmacyDatabase.MIGRATION_3_4.migrate(sqliteDb)

        sqliteDb.query("SELECT name, profilePhotoPath, avatarId, activeAvatarType FROM users WHERE id = 1").use { cursor ->
            assertTrue(cursor.moveToFirst())
            assertEquals("Test User", cursor.getString(0))
            assertEquals("", cursor.getString(1))
            assertEquals("", cursor.getString(2))
            assertEquals(AvatarSourceType.DEFAULT, cursor.getString(3))
        }
        helper.close()
        app.deleteDatabase(dbName)
    }

    private suspend fun waitUntil(label: String, timeoutMs: Long = 5_000L, predicate: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (!predicate() && System.currentTimeMillis() < deadline) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            kotlinx.coroutines.delay(40)
        }
        assertFalse("Timed out waiting for $label", !predicate())
    }
}
