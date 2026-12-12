package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.DoseLogEntity
import com.example.data.local.DoseStatus
import com.example.data.local.HealthProfileEntity
import com.example.data.local.HealthSettingsEntity
import com.example.data.local.MedicationEntity
import com.example.data.local.PharmacyDatabase
import com.example.data.repository.LocalPharmacyRepository
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MyHealthUserIsolationTest {

    private lateinit var db: PharmacyDatabase
    private lateinit var repository: LocalPharmacyRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, PharmacyDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = LocalPharmacyRepository(
            productDao = db.productDao(),
            orderDao = db.orderDao(),
            bookingDao = db.bookingDao(),
            userDao = db.userDao(),
            imageCacheDao = db.imageCacheDao(),
            healthDao = db.healthDao()
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun healthRecords_areStrictlyScopedByUserId() = runTest {
        val userA = 101L
        val userB = 202L

        val medAId = repository.saveUserMedication(
            MedicationEntity(
                userId = userA,
                name = "Concor 5mg",
                doseAmount = 1.0,
                startDate = "2026-11-20"
            )
        )
        val medBId = repository.saveUserMedication(
            MedicationEntity(
                userId = userB,
                name = "Glucophage 1000",
                doseAmount = 1.0,
                startDate = "2026-11-20"
            )
        )

        repository.insertMissingDoseLogs(
            listOf(
                DoseLogEntity(
                    userId = userA,
                    medicationId = medAId,
                    scheduledDate = "2026-11-20",
                    scheduledTime = "08:00",
                    scheduledAtMillis = 1_700_000_000_000L,
                    status = DoseStatus.UPCOMING
                ),
                DoseLogEntity(
                    userId = userB,
                    medicationId = medBId,
                    scheduledDate = "2026-11-20",
                    scheduledTime = "20:00",
                    scheduledAtMillis = 1_700_040_000_000L,
                    status = DoseStatus.TAKEN
                )
            )
        )

        repository.upsertUserHealthProfile(
            HealthProfileEntity(userId = userA, chronicConditionsCsv = "hypertension", allergiesCsv = "penicillin")
        )
        repository.upsertUserHealthProfile(
            HealthProfileEntity(userId = userB, chronicConditionsCsv = "diabetes", allergiesCsv = "sulfa")
        )
        repository.upsertUserHealthSettings(HealthSettingsEntity(userId = userA, consentAccepted = true))
        repository.upsertUserHealthSettings(HealthSettingsEntity(userId = userB, consentAccepted = true, quietHoursEnabled = true))

        val userAMeds = repository.getUserMedicationsSnapshot(userA)
        val userBMeds = repository.getUserMedicationsSnapshot(userB)
        assertEquals(listOf("Concor 5mg"), userAMeds.map { it.name })
        assertEquals(listOf("Glucophage 1000"), userBMeds.map { it.name })

        assertNull(repository.getUserMedicationById(medAId, userB))
        assertEquals("penicillin", repository.getUserHealthProfile(userA)?.allergiesCsv)
        assertEquals("sulfa", repository.getUserHealthProfile(userB)?.allergiesCsv)
        assertEquals(1, repository.getUserDoseLogsSnapshot(userA).size)
        assertEquals(1, repository.getUserDoseLogsSnapshot(userB).size)
    }

    @Test
    fun repository_blocksCrossUserMutationAndDeletesOnlyTargetUser() = runTest {
        val userA = 101L
        val userB = 202L

        val medAId = repository.saveUserMedication(
            MedicationEntity(
                userId = userA,
                name = "Aspirin 81",
                doseAmount = 1.0,
                startDate = "2026-11-20"
            )
        )
        repository.saveUserMedication(
            MedicationEntity(
                userId = userB,
                name = "Vitamin D",
                doseAmount = 1.0,
                startDate = "2026-11-20"
            )
        )
        repository.upsertUserHealthProfile(HealthProfileEntity(userId = userA, notes = "A"))
        repository.upsertUserHealthProfile(HealthProfileEntity(userId = userB, notes = "B"))
        repository.upsertUserHealthSettings(HealthSettingsEntity(userId = userA, consentAccepted = true))
        repository.upsertUserHealthSettings(HealthSettingsEntity(userId = userB, consentAccepted = true))

        // Attempt to mutate User A's medication while claiming User B must throw SecurityException
        var threwSecurity = false
        try {
            repository.saveUserMedication(
                MedicationEntity(
                    id = medAId,
                    userId = userB,
                    name = "Tampered",
                    doseAmount = 1.0,
                    startDate = "2026-11-20"
                )
            )
        } catch (_: SecurityException) {
            threwSecurity = true
        }
        assertTrue(threwSecurity)

        // Delete all health data for User A and verify User B remains untouched
        repository.deleteAllUserHealthData(userA)
        assertTrue(repository.getUserMedicationsSnapshot(userA).isEmpty())
        assertTrue(repository.getUserDoseLogsSnapshot(userA).isEmpty())
        assertNull(repository.getUserHealthProfile(userA))
        assertNull(repository.getUserHealthSettings(userA))

        assertEquals(listOf("Vitamin D"), repository.getUserMedicationsSnapshot(userB).map { it.name })
        assertEquals("B", repository.getUserHealthProfile(userB)?.notes)
    }
}
