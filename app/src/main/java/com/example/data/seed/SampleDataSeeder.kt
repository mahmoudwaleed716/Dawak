package com.example.data.seed

import com.example.config.PharmacyConfig
import com.example.data.local.OrderDao
import com.example.data.local.ProductDao
import com.example.data.local.ServiceBookingDao
import com.example.data.local.ServiceBookingEntity
import com.example.data.local.UserDao
import com.example.data.local.UserEntity
import org.json.JSONArray
import org.json.JSONObject

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

object SampleDataSeeder {
    private val seedMutex = Mutex()

    suspend fun seedIfEmpty(
        productDao: ProductDao,
        orderDao: OrderDao,
        bookingDao: ServiceBookingDao,
        userDao: UserDao
    ) = seedMutex.withLock {
        // Seed Owner Account (Pharmacist Mohamed Walid Haggag)
        val ownerUser = userDao.findByIdentifier(PharmacyConfig.OWNER_PHONE) ?: userDao.findByIdentifier("owner@dawak.com")
        if (ownerUser == null) {
            val hashedPw = com.example.util.SecurityUtils.hashPassword(PharmacyConfig.OWNER_INITIAL_PASSWORD)
            runCatching {
                userDao.insert(
                    UserEntity(
                        name = PharmacyConfig.OWNER_NAME,
                        identifier = PharmacyConfig.OWNER_PHONE,
                        password = hashedPw,
                        role = "owner",
                        gender = "male",
                        savedAddresses = "Shebin El Kom - Kafr El Maslaha"
                    )
                )
            }
        } else if (ownerUser.gender.isBlank()) {
            runCatching {
                userDao.update(ownerUser.copy(gender = "male"))
            }
        }
        // Seed Behind Dawak team member accounts (idempotent: never duplicates or overwrites existing accounts)
        seedTeamMemberAccounts(userDao)

        // Seed demo customer so sample orders have a valid customer
        val demoCustomer = userDao.findByIdentifier("sara.ahmed@example.com")
        val demoCustomerId = demoCustomer?.id
            ?: runCatching {
                userDao.insert(
                    UserEntity(
                        name = "Sara Ahmed",
                        identifier = "sara.ahmed@example.com",
                        password = "Password123",
                        role = "customer",
                        gender = "female",
                        savedAddresses = "14 El Tahrir St, Dokki, Giza\n22 Road 9, Maadi, Cairo"
                    )
                )
            }.getOrNull()
            ?: userDao.findByIdentifier("sara.ahmed@example.com")?.id
            ?: 1L

        if (demoCustomer != null && demoCustomer.gender.isBlank()) {
            runCatching {
                userDao.update(demoCustomer.copy(gender = "female"))
            }
        }

        // Remove any legacy hardcoded demo products seeded by earlier app versions
        removeSeededDemoProducts(productDao)

        // Remove any legacy demo orders seeded by earlier app versions without touching real orders
        removeSeededDemoOrders(orderDao)

        if (bookingDao.countBookings() == 0) {
            bookingDao.insertAll(sampleBookings(demoCustomerId))
        }
    }

    /**
     * Idempotently seeds the 5 Behind Dawak team member accounts using names from [com.example.data.TEAM_MEMBERS]
     * and pre-hashed initial password digests. Running this again never creates duplicates or overwrites
     * a password, name, address, or profile photo that a member has already changed.
     */
    suspend fun seedTeamMemberAccounts(userDao: UserDao) {
        for (seed in com.example.data.TEAM_MEMBER_ACCOUNT_SEEDS) {
            val member = com.example.data.TEAM_MEMBERS.firstOrNull { it.id == seed.memberId } ?: continue
            val identifier = seed.resolveIdentifier()
            val existing = userDao.findByIdentifier(identifier)
            if (existing == null) {
                runCatching {
                    userDao.insert(
                        UserEntity(
                            name = member.fullNameAr,
                            identifier = identifier,
                            password = seed.initialPasswordHash,
                            role = "member",
                            gender = member.gender,
                            savedAddresses = "",
                            profilePhotoPath = "",
                            avatarId = "",
                            activeAvatarType = com.example.data.local.AvatarSourceType.DEFAULT
                        )
                    )
                }
            } else {
                if (existing.role != "member" || existing.gender.isBlank()) {
                    runCatching {
                        userDao.update(
                            existing.copy(
                                name = existing.name.ifBlank { member.fullNameAr },
                                identifier = identifier,
                                role = "member",
                                gender = existing.gender.ifBlank { member.gender }
                            )
                        )
                    }
                }
            }
        }
    }

    suspend fun removeSeededDemoProducts(productDao: ProductDao) {
        val legacyBarcodes = listOf(
            "6221000001001", "6221000001002", "6221000001003", "6221000001004",
            "6221000001005", "6221000001006", "6221000001007", "6221000001008",
            "6221000001009", "6221000001010", "6221000001011", "6221000001012",
            "6221000002001", "6221000002002", "6221000002003", "6221000002004",
            "6221000002005", "6221000002006", "6221000002007", "6221000002008",
            "6221000002009", "6221000002010"
        )
        productDao.deleteByBarcodes(legacyBarcodes)
    }

    /**
     * Deletes ONLY the exact hardcoded demo orders created by earlier versions of SampleDataSeeder
     * (identified by exact name, phone, address, paymentMethod, totalAmount, and itemsJson).
     * Never deletes real customer orders.
     */
    suspend fun removeSeededDemoOrders(orderDao: OrderDao) {
        for (sig in legacySeededOrderSignatures()) {
            orderDao.deleteByExactSeedSignature(
                customerName = sig.customerName,
                phone = sig.phone,
                address = sig.address,
                paymentMethod = sig.paymentMethod,
                totalAmount = sig.totalAmount,
                itemsJson = sig.itemsJson
            )
        }
    }

    private fun orderItemsJson(vararg items: Triple<Long, String, Pair<Int, Double>>): String {
        val arr = JSONArray()
        items.forEach { (id, name, qtyPrice) ->
            arr.put(JSONObject().apply {
                put("productId", id)
                put("name", name)
                put("quantity", qtyPrice.first)
                put("price", qtyPrice.second)
            })
        }
        return arr.toString()
    }

    private data class SeededOrderSignature(
        val customerName: String,
        val phone: String,
        val address: String,
        val paymentMethod: String,
        val totalAmount: Double,
        val itemsJson: String
    )

    private fun legacySeededOrderSignatures(): List<SeededOrderSignature> = listOf(
        SeededOrderSignature(
            customerName = "Sara Ahmed",
            phone = "01012345678",
            address = "14 El Tahrir St, Dokki, Giza",
            paymentMethod = "card",
            totalAmount = 743.0,
            itemsJson = orderItemsJson(
                Triple(1L, "Panadol Extra 500mg", 2 to 78.0),
                Triple(15L, "La Roche-Posay Anthelios UVmune 400 SPF 50+", 1 to 780.0)
            )
        ),
        SeededOrderSignature(
            customerName = "Karim Hassan",
            phone = "01198765432",
            address = "8 El Hegaz St, Heliopolis, Cairo",
            paymentMethod = "cod",
            totalAmount = 515.0,
            itemsJson = orderItemsJson(
                Triple(5L, "Centrum Adults Multivitamin", 1 to 340.0),
                Triple(7L, "Milga Advance Nerve Support", 1 to 165.0)
            )
        ),
        SeededOrderSignature(
            customerName = "Nourhan Tarek",
            phone = "01244556677",
            address = "55 Makram Ebeid, Nasr City, Cairo",
            paymentMethod = "cod",
            totalAmount = 825.0,
            itemsJson = orderItemsJson(
                Triple(13L, "La Roche-Posay Effaclar Purifying Gel", 1 to 640.0),
                Triple(10L, "Augmentin 1g Tablets", 1 to 185.0)
            )
        ),
        SeededOrderSignature(
            customerName = "Sara Ahmed",
            phone = "01012345678",
            address = "22 Road 9, Maadi, Cairo",
            paymentMethod = "card",
            totalAmount = 612.0,
            itemsJson = orderItemsJson(
                Triple(2L, "Brufen 400mg Tablets", 2 to 92.0),
                Triple(8L, "Concor 5mg Bisoprolol", 1 to 110.0),
                Triple(9L, "Glucophage XR 1000mg", 2 to 138.0)
            )
        ),
        SeededOrderSignature(
            customerName = "Youssef El-Masry",
            phone = "01533445566",
            address = "19 Smouha St, Alexandria",
            paymentMethod = "cod",
            totalAmount = 945.0,
            itemsJson = orderItemsJson(
                Triple(18L, "Vichy Mineral 89 Hyaluronic Booster", 1 to 890.0),
                Triple(3L, "Congestal Cold & Flu", 1 to 46.0)
            )
        ),
        SeededOrderSignature(
            customerName = "Mona Ibrahim",
            phone = "01088776655",
            address = "31 Gameat El Dewal, Mohandessin",
            paymentMethod = "card",
            totalAmount = 755.0,
            itemsJson = orderItemsJson(
                Triple(20L, "Vichy Dercos Anti-Dandruff Shampoo", 1 to 540.0),
                Triple(12L, "Nexium 40mg Gastric Care", 1 to 215.0)
            )
        ),
        SeededOrderSignature(
            customerName = "Omar Adel",
            phone = "01122334455",
            address = "7 Sheikh Zayed Central Axis",
            paymentMethod = "cod",
            totalAmount = 1150.0,
            itemsJson = orderItemsJson(
                Triple(19L, "La Roche-Posay Retinol B3 Serum", 1 to 1150.0)
            )
        ),
        SeededOrderSignature(
            customerName = "Salma Khaled",
            phone = "01066778899",
            address = "12 Rehab City Gate 6",
            paymentMethod = "card",
            totalAmount = 668.0,
            itemsJson = orderItemsJson(
                Triple(14L, "CeraVe Hydrating Cleanser", 1 to 590.0),
                Triple(1L, "Panadol Extra 500mg", 1 to 78.0)
            )
        )
    )

    private fun sampleBookings(customerId: Long): List<ServiceBookingEntity> {
        val now = System.currentTimeMillis()
        val tomorrow = com.example.util.BookingDateTimeUtils.addDaysDateString(1, now)
        val inTwoDays = com.example.util.BookingDateTimeUtils.addDaysDateString(2, now)
        val yesterday = com.example.util.BookingDateTimeUtils.addDaysDateString(-1, now)
        return listOf(
            ServiceBookingEntity(
                customerId = customerId,
                customerName = "Sara Ahmed",
                phone = "01012345678",
                serviceType = "blood_pressure",
                scheduledDate = tomorrow,
                scheduledTime = "10:00",
                alternativeDateTime = "$tomorrow 17:00",
                notes = "Morning checkup before Concor dose",
                status = com.example.data.local.BookingStatus.ACCEPTED,
                pharmacistMessage = "See you at 10:00 AM in the care room.",
                lastActionBy = "owner",
                ownerUnread = false,
                customerUnread = true,
                createdAt = now - 3_600_000L * 4,
                updatedAt = now - 3_600_000L * 2
            ),
            ServiceBookingEntity(
                customerId = 9001L,
                customerName = "Hoda Mahmoud",
                phone = "01155443322",
                serviceType = "glucose",
                scheduledDate = tomorrow,
                scheduledTime = "09:30",
                alternativeDateTime = "$inTwoDays 09:30",
                notes = "Fasting blood glucose test",
                status = com.example.data.local.BookingStatus.PENDING,
                lastActionBy = "customer",
                ownerUnread = true,
                customerUnread = false,
                createdAt = now - 3_600_000L * 2,
                updatedAt = now - 3_600_000L * 2
            ),
            ServiceBookingEntity(
                customerId = 9002L,
                customerName = "Tarek Mansour",
                phone = "01277889900",
                serviceType = "home_nursing",
                scheduledDate = inTwoDays,
                scheduledTime = "16:00",
                notes = "Post-op wound dressing change",
                status = com.example.data.local.BookingStatus.PENDING,
                lastActionBy = "customer",
                ownerUnread = true,
                customerUnread = false,
                createdAt = now - 3_600_000L,
                updatedAt = now - 3_600_000L
            ),
            ServiceBookingEntity(
                customerId = customerId,
                customerName = "Sara Ahmed",
                phone = "01012345678",
                serviceType = "injections",
                scheduledDate = yesterday,
                scheduledTime = "14:00",
                notes = "Vitamin B12 intramuscular injection",
                status = com.example.data.local.BookingStatus.COMPLETED,
                pharmacistMessage = "Completed safely in the pharmacy care room.",
                lastActionBy = "owner",
                ownerUnread = false,
                customerUnread = false,
                createdAt = now - 86_400_000L * 2,
                updatedAt = now - 86_400_000L
            )
        )
    }
}
