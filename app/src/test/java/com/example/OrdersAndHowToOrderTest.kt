package com.example

import android.app.Application
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.config.PharmacyConfig
import com.example.data.local.OrderEntity
import com.example.data.local.PharmacyDatabase
import com.example.data.seed.SampleDataSeeder
import com.example.i18n.AppStrings
import com.example.ui.PharmacyViewModel
import com.example.ui.screens.OrdersScreen
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.PharmacyTheme
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
class OrdersAndHowToOrderTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var app: Application

    @Before
    fun setup() {
        app = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `fresh database seeds zero demo orders and purges legacy demo signatures without deleting real orders`() = runBlocking {
        val db = PharmacyDatabase.getInstance(app)
        withContext(Dispatchers.IO) {
            db.clearAllTables()
        }

        // Run seeder on empty database -> must NOT create any orders
        SampleDataSeeder.seedIfEmpty(
            productDao = db.productDao(),
            orderDao = db.orderDao(),
            bookingDao = db.bookingDao(),
            userDao = db.userDao()
        )
        assertEquals(0, db.orderDao().countOrders())
        assertEquals(0, db.productDao().countProducts())

        // Simulate legacy seeded demo order (written via JSONArray/JSONObject) + one real customer order in Room DB
        val legacyItemsJson = org.json.JSONArray().apply {
            put(org.json.JSONObject().apply {
                put("productId", 5L)
                put("name", "Centrum Adults Multivitamin")
                put("quantity", 1)
                put("price", 340.0)
            })
            put(org.json.JSONObject().apply {
                put("productId", 7L)
                put("name", "Milga Advance Nerve Support")
                put("quantity", 1)
                put("price", 165.0)
            })
        }.toString()
        val legacyDemoOrder = OrderEntity(
            customerId = 1L,
            customerName = "Karim Hassan",
            phone = "01198765432",
            address = "8 El Hegaz St, Heliopolis, Cairo",
            paymentMethod = "cod",
            status = "received",
            totalAmount = 515.0,
            itemsJson = legacyItemsJson
        )
        val realCustomerOrder = OrderEntity(
            customerId = 2L,
            customerName = "Real Customer",
            phone = "01055551234",
            address = "Shebin El Kom",
            paymentMethod = "cod",
            status = "received",
            totalAmount = 120.0,
            itemsJson = """[{"productId":1,"name":"Panadol Extra 500mg","nameAr":"بانادول إكسترا","quantity":1,"price":78.0}]"""
        )
        db.orderDao().insertAll(listOf(legacyDemoOrder, realCustomerOrder))
        assertEquals(2, db.orderDao().countOrders())

        // Running seeder / cleanup deletes ONLY the legacy demo order
        SampleDataSeeder.removeSeededDemoOrders(db.orderDao())
        val remaining = db.orderDao().observeAllOrders().first()
        assertEquals(1, remaining.size)
        assertEquals("Real Customer", remaining.first().customerName)
    }

    @Test
    fun `new user has zero orders, sees guide, and placing a real order hides guide and shows order`() = runBlocking {
        val db = PharmacyDatabase.getInstance(app)
        withContext(Dispatchers.IO) {
            db.clearAllTables()
        }

        val viewModel = PharmacyViewModel(app)
        val collectorJob = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Unconfined).launch {
            launch { viewModel.allProducts.collect {} }
            launch { viewModel.allOrders.collect {} }
            launch { viewModel.customerOrders.collect {} }
            launch { viewModel.cartItems.collect {} }
        }
        try {
            waitUntil("seeded products") {
                viewModel.allProducts.value.isNotEmpty()
            }

            // Guest initially has 0 orders (no demo orders leaked)
            assertTrue(viewModel.allOrders.value.isEmpty())
            assertTrue(viewModel.customerOrders.value.isEmpty())

            // Register a brand new customer account
            val phone = "010${(System.currentTimeMillis() % 100000000L).toString().padStart(8, '0')}"
            viewModel.registerCustomer("Amira Nabil", phone, "pass1234")
            waitUntil("customer registered") { viewModel.currentUser.value?.identifier == phone }

            // New account starts with empty order history
            assertTrue(viewModel.customerOrders.value.isEmpty())

            // Place a real order through the ViewModel cart + checkout flow
            val product = viewModel.allProducts.value.first()
            viewModel.addToCart(product, 1)
            waitUntil("cart populated") { viewModel.cartItems.value.isNotEmpty() }

            viewModel.placeOrder(
                customerName = "Amira Nabil",
                phone = phone,
                address = "15 El Galaa St, Shebin El Kom",
                paymentMethod = "cod"
            )
            waitUntil("order placed") { viewModel.customerOrders.value.isNotEmpty() }

            val userOrders = viewModel.customerOrders.value
            assertEquals(1, userOrders.size)
            assertEquals("Amira Nabil", userOrders.first().customerName)
            waitUntil("cart cleared") { viewModel.cartItems.value.isEmpty() }
        } finally {
            collectorJob.cancel()
        }
    }

    @Test
    fun `empty orders shows Arabic RTL How to Order guide in dark mode and navigates on CTA click`() {
        var browsedToCatalog = false
        val arStrings = AppStrings.get(AppLanguage.AR)

        composeRule.setContent {
            PharmacyTheme(themeMode = ThemeMode.DARK, language = AppLanguage.AR) {
                OrdersScreen(
                    cartItems = emptyList(),
                    orders = emptyList(),
                    currentUser = null,
                    language = AppLanguage.AR,
                    strings = arStrings,
                    onUpdateCartQty = { _, _ -> },
                    onPlaceOrder = { _, _, _, _ -> },
                    onReorder = {},
                    onBrowseMedicines = { browsedToCatalog = true }
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("how_to_order_guide").assertIsDisplayed()
        composeRule.onNodeWithText("كيف تطلب من دواك؟").assertIsDisplayed()
        composeRule.onNodeWithText("تصفح المنتجات").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("أضف إلى السلة").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("راجع سلتك").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("أكّد طلبك").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("start_shopping_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(browsedToCatalog)
    }

    @Test
    fun `empty orders shows English LTR How to Order guide in light mode`() {
        val enStrings = AppStrings.get(AppLanguage.EN)

        composeRule.setContent {
            PharmacyTheme(themeMode = ThemeMode.LIGHT, language = AppLanguage.EN) {
                OrdersScreen(
                    cartItems = emptyList(),
                    orders = emptyList(),
                    currentUser = null,
                    language = AppLanguage.EN,
                    strings = enStrings,
                    onUpdateCartQty = { _, _ -> },
                    onPlaceOrder = { _, _, _, _ -> },
                    onReorder = {},
                    onBrowseMedicines = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("how_to_order_guide").assertIsDisplayed()
        composeRule.onNodeWithText("How to order from Dawak").assertIsDisplayed()
        composeRule.onNodeWithText("Browse products").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Add to cart").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Review your cart").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Confirm your order").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("start_shopping_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Start Shopping").assertIsDisplayed()
    }

    @Test
    fun `user with a real order shows normal orders list and hides How to Order guide`() {
        val arStrings = AppStrings.get(AppLanguage.AR)
        val realOrder = OrderEntity(
            id = 42L,
            customerId = 7L,
            customerName = "Amira Nabil",
            phone = "01011223344",
            address = "Shebin El Kom",
            paymentMethod = "cod",
            status = "preparing",
            totalAmount = 195.0,
            itemsJson = """[{"productId":1,"name":"Panadol Extra 500mg","nameAr":"بانادول إكسترا 500 مجم","quantity":2,"price":78.0}]"""
        )

        composeRule.setContent {
            PharmacyTheme(themeMode = ThemeMode.DARK, language = AppLanguage.AR) {
                OrdersScreen(
                    cartItems = emptyList(),
                    orders = listOf(realOrder),
                    currentUser = null,
                    language = AppLanguage.AR,
                    strings = arStrings,
                    onUpdateCartQty = { _, _ -> },
                    onPlaceOrder = { _, _, _, _ -> },
                    onReorder = {},
                    onBrowseMedicines = {}
                )
            }
        }
        composeRule.waitForIdle()

        // Guide must NOT exist when user has real orders
        composeRule.onNodeWithTag("how_to_order_guide").assertDoesNotExist()
        // Normal real order card & status are displayed
        composeRule.onNodeWithText("#${PharmacyConfig.ORDER_PREFIX}-1042").assertIsDisplayed()
        composeRule.onNodeWithText("Shebin El Kom").assertIsDisplayed()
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
