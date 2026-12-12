package com.example

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.config.PharmacyConfig
import com.example.data.local.BookingStatus
import com.example.data.local.PharmacyDatabase
import com.example.data.local.ServiceBookingEntity
import com.example.ui.PharmacyViewModel
import com.example.util.BookingDateTimeUtils
import com.example.util.BookingValidationError
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ServiceBookingFlowTest {

    private lateinit var app: Application

    @Before
    fun setup() {
        app = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun `date and time validation blocks past dates and times while allowing any future slot`() {
        val nowCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.NOVEMBER)
            set(Calendar.DAY_OF_MONTH, 19)
            set(Calendar.HOUR_OF_DAY, 14)
            set(Calendar.MINUTE, 30)
            set(Calendar.SECOND, 0)
        }
        val nowMillis = nowCal.timeInMillis

        // Past date rejected
        val pastDateRes = BookingDateTimeUtils.validateBookingInputs(
            name = "Sara Ahmed",
            phone = "01099887766",
            dateStr = "2026-11-18",
            timeStr = "10:00",
            nowMillis = nowMillis
        )
        assertFalse(pastDateRes.isValid)
        assertEquals(BookingValidationError.PAST_DATE_TIME, pastDateRes.errorKey)

        // Today with past time rejected (13:45 < 14:30)
        val pastTimeTodayRes = BookingDateTimeUtils.validateBookingInputs(
            name = "Sara Ahmed",
            phone = "01099887766",
            dateStr = "2026-11-19",
            timeStr = "13:45",
            nowMillis = nowMillis
        )
        assertFalse(pastTimeTodayRes.isValid)
        assertEquals(BookingValidationError.PAST_DATE_TIME, pastTimeTodayRes.errorKey)

        // Today with future time allowed (14:35 >= 14:30)
        val futureTimeTodayRes = BookingDateTimeUtils.validateBookingInputs(
            name = "Sara Ahmed",
            phone = "01099887766",
            dateStr = "2026-11-19",
            timeStr = "14:35",
            nowMillis = nowMillis
        )
        assertTrue(futureTimeTodayRes.isValid)

        // Arbitrary future date + arbitrary minute (e.g., 2027-02-14 03:27) allowed
        val customFutureRes = BookingDateTimeUtils.validateBookingInputs(
            name = "Sara Ahmed",
            phone = "01099887766",
            dateStr = "2027-02-14",
            timeStr = "03:27",
            alternativeDate = "2027-02-15",
            alternativeTime = "17:15",
            nowMillis = nowMillis
        )
        assertTrue(customFutureRes.isValid)

        // Past alternative time rejected
        val pastAltRes = BookingDateTimeUtils.validateBookingInputs(
            name = "Sara Ahmed",
            phone = "01099887766",
            dateStr = "2026-11-25",
            timeStr = "10:00",
            alternativeDate = "2026-11-18",
            alternativeTime = "12:00",
            nowMillis = nowMillis
        )
        assertFalse(pastAltRes.isValid)
        assertEquals(BookingValidationError.PAST_ALTERNATIVE_TIME, pastAltRes.errorKey)
    }

    @Test
    fun `utc date picker conversion preserves exact calendar day`() {
        val sample = "2026-12-25"
        val utcMillis = BookingDateTimeUtils.dateStringToUtcPickerMillis(sample)
        assertNotNull(utcMillis)
        assertEquals(sample, BookingDateTimeUtils.utcPickerMillisToDateString(utcMillis!!))
    }

    @Test
    fun `end to end customer request owner counter proposal and customer acceptance with RBAC`() = runBlocking {
        val viewModel = PharmacyViewModel(app)
        val db = PharmacyDatabase.getInstance(app)

        // Wait briefly for initial SampleDataSeeder
        val deadline = System.currentTimeMillis() + 5_000L
        while (db.userDao().findByIdentifier(PharmacyConfig.OWNER_PHONE) == null && System.currentTimeMillis() < deadline) {
            Thread.sleep(50)
        }
        assertNotNull(db.userDao().findByIdentifier(PharmacyConfig.OWNER_PHONE))

        // 1. Register a fresh customer so customer isolation is crystal clear
        val uniquePhone = "011${(System.currentTimeMillis() % 100000000L).toString().padStart(8, '0')}"
        viewModel.registerCustomer("Nadia Hassan", uniquePhone, "pass1234")
        waitUntil("registerCustomer") { viewModel.currentUser.value?.identifier == uniquePhone }

        // Ensure unrelated seeded bookings are NOT leaked to Nadia
        val initialCustomerBookings = viewModel.customerBookings.first { true }
        assertTrue(initialCustomerBookings.none { it.phone != uniquePhone })

        // 2. Customer submits a booking with arbitrary future date/time + alternative time
        val customDate = BookingDateTimeUtils.addDaysDateString(4)
        val customTime = "15:23"
        val altDate = BookingDateTimeUtils.addDaysDateString(5)
        val altTime = "18:45"

        viewModel.bookMedicalService(
            serviceType = "injections",
            customerName = "Nadia Hassan",
            phone = uniquePhone,
            date = customDate,
            time = customTime,
            notes = "Intramuscular injection at home",
            alternativeDate = altDate,
            alternativeTime = altTime
        )

        waitUntil("booking created") { db.bookingDao().observeAllBookings().first().any { it.phone == uniquePhone } }
        val created: ServiceBookingEntity = db.bookingDao().observeAllBookings().first().first { it.phone == uniquePhone }
        assertEquals(BookingStatus.PENDING, created.status)
        assertEquals(customDate, created.scheduledDate)
        assertEquals(customTime, created.scheduledTime)
        assertEquals("$altDate $altTime", created.alternativeDateTime)
        assertTrue(created.ownerUnread)

        // 3. RBAC check: Customer MUST NOT be able to invoke owner actions
        viewModel.ownerAcceptBooking(created.id, "Sneaky accept")
        viewModel.ownerProposeNewTime(created.id, altDate, "11:00", "Sneaky propose")
        viewModel.ownerDeclineBooking(created.id, "Sneaky decline")
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        Thread.sleep(150)
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        val afterUnauthorized = db.bookingDao().findById(created.id)!!
        assertEquals(BookingStatus.PENDING, afterUnauthorized.status)

        // 4. Logout & Log in as Pharmacy Owner
        viewModel.logout()
        waitUntil("logout customer 1") { viewModel.currentUser.value == null }
        viewModel.login(PharmacyConfig.OWNER_PHONE, PharmacyConfig.OWNER_INITIAL_PASSWORD)
        waitUntil("owner login 1") { viewModel.currentUser.value?.role == "owner" }

        // Owner suggests a different time
        val proposedDate = BookingDateTimeUtils.addDaysDateString(6)
        val proposedTime = "11:30"
        viewModel.ownerProposeNewTime(
            bookingId = created.id,
            proposedDate = proposedDate,
            proposedTime = proposedTime,
            message = "I'm available at this time"
        )
        waitUntil("owner propose 1") { db.bookingDao().findById(created.id)?.status == BookingStatus.PROPOSED }
        val afterPropose = db.bookingDao().findById(created.id)!!
        assertEquals(proposedDate, afterPropose.proposedDate)
        assertEquals(proposedTime, afterPropose.proposedTime)
        assertEquals("I'm available at this time", afterPropose.pharmacistMessage)
        assertTrue(afterPropose.customerUnread)

        // 5. Log back in as Customer -> sees proposed status -> counter-proposes -> Owner proposes again -> Customer accepts
        viewModel.logout()
        waitUntil("logout owner 1") { viewModel.currentUser.value == null }
        viewModel.login(uniquePhone, "pass1234")
        waitUntil("customer login 2") { viewModel.currentUser.value?.identifier == uniquePhone }

        // Customer counter-proposes first
        val counterDate = BookingDateTimeUtils.addDaysDateString(7)
        val counterTime = "16:10"
        viewModel.customerCounterProposeTime(created.id, counterDate, counterTime, "Evening works better")
        waitUntil("customer counter propose") { db.bookingDao().findById(created.id)?.status == BookingStatus.PENDING }
        val afterCounter = db.bookingDao().findById(created.id)!!
        assertEquals(counterDate, afterCounter.scheduledDate)
        assertEquals(counterTime, afterCounter.scheduledTime)
        assertTrue(afterCounter.ownerUnread)

        // Owner proposes final slot
        viewModel.logout()
        waitUntil("logout customer 2") { viewModel.currentUser.value == null }
        viewModel.login(PharmacyConfig.OWNER_PHONE, PharmacyConfig.OWNER_INITIAL_PASSWORD)
        waitUntil("owner login 2") { viewModel.currentUser.value?.role == "owner" }

        val finalDate = BookingDateTimeUtils.addDaysDateString(8)
        val finalTime = "19:15"
        viewModel.ownerProposeNewTime(created.id, finalDate, finalTime, "Confirmed for evening")
        waitUntil("owner propose final") { db.bookingDao().findById(created.id)?.status == BookingStatus.PROPOSED }

        // Customer accepts proposed slot -> status becomes ACCEPTED and scheduledDate/Time updated
        viewModel.logout()
        waitUntil("logout owner 2") { viewModel.currentUser.value == null }
        viewModel.login(uniquePhone, "pass1234")
        waitUntil("customer login 3") { viewModel.currentUser.value?.identifier == uniquePhone }

        viewModel.customerAcceptProposedTime(created.id)
        waitUntil("customer accept proposed") { db.bookingDao().findById(created.id)?.status == BookingStatus.ACCEPTED }
        val accepted = db.bookingDao().findById(created.id)!!
        assertEquals(finalDate, accepted.scheduledDate)
        assertEquals(finalTime, accepted.scheduledTime)
        assertEquals("", accepted.proposedDate)
        assertEquals("", accepted.proposedTime)

        // 6. Customer cancels accepted booking -> status becomes CANCELLED & pharmacist notified
        viewModel.customerCancelBooking(created.id)
        waitUntil("customer cancel") { db.bookingDao().findById(created.id)?.status == BookingStatus.CANCELLED }
        val cancelled = db.bookingDao().findById(created.id)!!
        assertTrue(cancelled.ownerUnread)
    }

    private suspend fun waitUntil(label: String, timeoutMs: Long = 5_000L, predicate: suspend () -> Boolean) {
        val start = System.currentTimeMillis()
        while (true) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            if (predicate()) return
            if (System.currentTimeMillis() - start > timeoutMs) {
                throw AssertionError("Condition [$label] not met within ${timeoutMs}ms")
            }
            kotlinx.coroutines.delay(40)
        }
    }
}
