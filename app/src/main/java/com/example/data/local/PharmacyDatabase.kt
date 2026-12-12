package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ProductEntity::class,
        OrderEntity::class,
        ServiceBookingEntity::class,
        UserEntity::class,
        ImageCacheEntity::class,
        MedicationEntity::class,
        DoseLogEntity::class,
        HealthProfileEntity::class,
        HealthSettingsEntity::class,
        BloodSugarEntity::class,
        BloodPressureEntity::class,
        WeightEntryEntity::class,
        CalorieEntryEntity::class,
        DailyTrackingPrefsEntity::class
    ],
    version = 10,
    exportSchema = false
)
abstract class PharmacyDatabase : RoomDatabase() {
    abstract fun productDao(): ProductDao
    abstract fun orderDao(): OrderDao
    abstract fun bookingDao(): ServiceBookingDao
    abstract fun userDao(): UserDao
    abstract fun imageCacheDao(): ImageCacheDao
    abstract fun healthDao(): HealthDao

    companion object {
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE users ADD COLUMN profilePhotoPath TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE users ADD COLUMN avatarId TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE users ADD COLUMN activeAvatarType TEXT NOT NULL DEFAULT 'default'")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE products ADD COLUMN stableKey TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE products ADD COLUMN subcategoryEn TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE products ADD COLUMN subcategoryAr TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE products ADD COLUMN extraFieldsJson TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_products_stableKey ON products(stableKey)")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `health_medications` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `userId` INTEGER NOT NULL,
                        `catalogProductId` INTEGER,
                        `name` TEXT NOT NULL,
                        `strength` TEXT NOT NULL,
                        `dosageForm` TEXT NOT NULL,
                        `activeIngredient` TEXT NOT NULL,
                        `doseAmount` REAL NOT NULL,
                        `doseUnit` TEXT NOT NULL,
                        `frequencyType` TEXT NOT NULL,
                        `everyXHours` INTEGER NOT NULL,
                        `specificDaysCsv` TEXT NOT NULL,
                        `timesCsv` TEXT NOT NULL,
                        `mealRelation` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `remainingQuantity` REAL NOT NULL,
                        `packQuantity` REAL NOT NULL,
                        `lowStockAlertDays` INTEGER NOT NULL,
                        `alertTriggeredForThreshold` INTEGER NOT NULL,
                        `startDate` TEXT NOT NULL,
                        `endDate` TEXT NOT NULL,
                        `remindersEnabled` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_health_medications_userId` ON `health_medications` (`userId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_health_medications_userId_status` ON `health_medications` (`userId`, `status`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `health_dose_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `userId` INTEGER NOT NULL,
                        `medicationId` INTEGER NOT NULL,
                        `scheduledDate` TEXT NOT NULL,
                        `scheduledTime` TEXT NOT NULL,
                        `scheduledAtMillis` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `snoozedUntilMillis` INTEGER,
                        `actedAtMillis` INTEGER,
                        `followUpSent` INTEGER NOT NULL,
                        `stockDeducted` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_health_dose_logs_userId` ON `health_dose_logs` (`userId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_health_dose_logs_medicationId` ON `health_dose_logs` (`medicationId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_health_dose_logs_userId_scheduledDate` ON `health_dose_logs` (`userId`, `scheduledDate`)")
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_health_dose_logs_userId_medicationId_scheduledDate_scheduledTime` ON `health_dose_logs` (`userId`, `medicationId`, `scheduledDate`, `scheduledTime`)"
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `health_profiles` (
                        `userId` INTEGER NOT NULL,
                        `chronicConditionsCsv` TEXT NOT NULL,
                        `allergiesCsv` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`userId`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `health_settings` (
                        `userId` INTEGER NOT NULL,
                        `consentAccepted` INTEGER NOT NULL,
                        `consentAcceptedAt` INTEGER,
                        `remindersEnabled` INTEGER NOT NULL,
                        `followUpEnabled` INTEGER NOT NULL,
                        `defaultSnoozeMinutes` INTEGER NOT NULL,
                        `quietHoursEnabled` INTEGER NOT NULL,
                        `quietStartHHmm` TEXT NOT NULL,
                        `quietEndHHmm` TEXT NOT NULL,
                        `missedGraceMinutes` INTEGER NOT NULL,
                        `soundEnabled` INTEGER NOT NULL,
                        `vibrationEnabled` INTEGER NOT NULL,
                        `privateNotificationMode` INTEGER NOT NULL,
                        PRIMARY KEY(`userId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE products ADD COLUMN name TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE products ADD COLUMN normalizedName TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE users ADD COLUMN gender TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `blood_sugar_readings` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `userId` INTEGER NOT NULL,
                        `valueMgDl` REAL NOT NULL,
                        `context` TEXT NOT NULL,
                        `timestampMillis` INTEGER NOT NULL,
                        `note` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_blood_sugar_readings_userId` ON `blood_sugar_readings` (`userId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_blood_sugar_readings_userId_timestampMillis` ON `blood_sugar_readings` (`userId`, `timestampMillis`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `blood_pressure_readings` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `userId` INTEGER NOT NULL,
                        `systolic` INTEGER NOT NULL,
                        `diastolic` INTEGER NOT NULL,
                        `pulse` INTEGER,
                        `timestampMillis` INTEGER NOT NULL,
                        `note` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_blood_pressure_readings_userId` ON `blood_pressure_readings` (`userId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_blood_pressure_readings_userId_timestampMillis` ON `blood_pressure_readings` (`userId`, `timestampMillis`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `weight_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `userId` INTEGER NOT NULL,
                        `weightKg` REAL NOT NULL,
                        `dateMillis` INTEGER NOT NULL,
                        `note` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_weight_entries_userId` ON `weight_entries` (`userId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_weight_entries_userId_dateMillis` ON `weight_entries` (`userId`, `dateMillis`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `calorie_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `userId` INTEGER NOT NULL,
                        `mealType` TEXT NOT NULL,
                        `foodName` TEXT NOT NULL,
                        `calories` INTEGER NOT NULL,
                        `dateStr` TEXT NOT NULL,
                        `timestampMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_calorie_entries_userId` ON `calorie_entries` (`userId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_calorie_entries_userId_dateStr` ON `calorie_entries` (`userId`, `dateStr`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_calorie_entries_userId_timestampMillis` ON `calorie_entries` (`userId`, `timestampMillis`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_tracking_prefs` (
                        `userId` INTEGER NOT NULL,
                        `heightCm` REAL,
                        `goalWeightKg` REAL,
                        `dailyCalorieGoal` INTEGER,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`userId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE users ADD COLUMN nameAr TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE users ADD COLUMN nameEn TEXT NOT NULL DEFAULT ''")
            }
        }

        @Volatile
        private var INSTANCE: PharmacyDatabase? = null

        fun getInstance(context: Context): PharmacyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PharmacyDatabase::class.java,
                    "risha_pharmacy.db"
                )
                    .addMigrations(
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10
                    )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
