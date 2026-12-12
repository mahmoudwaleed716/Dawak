package com.example.data.local

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

object ImageStatus {
    const val FOUND = "found"
    const val MISSING = "missing"
    const val NEEDS_REVIEW = "needs_review"
}

@Immutable
@Entity(
    tableName = "products",
    indices = [
        Index(value = ["barcode"]),
        Index(value = ["stableKey"]),
        Index(value = ["section"]),
        Index(value = ["nameEn"]),
        Index(value = ["nameAr"]),
        Index(value = ["imageStatus"])
    ]
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val stableKey: String = "",
    val barcode: String = "",
    val name: String = "",
    val normalizedName: String = "",
    val nameEn: String,
    val nameAr: String,
    val section: String, // "medicine" | "skincare"
    val categoryEn: String,
    val categoryAr: String,
    val subcategoryEn: String = "",
    val subcategoryAr: String = "",
    val skinType: String = "all", // "all" | "oily" | "dry" | "sensitive" | "combination" | "acne"
    val activeIngredient: String = "",
    val dosageForm: String = "",
    val strength: String = "",
    val manufacturer: String = "",
    val descriptionEn: String = "",
    val descriptionAr: String = "",
    val usageInstructionsEn: String = "",
    val usageInstructionsAr: String = "",
    val extraFieldsJson: String = "",
    val price: Double,
    val stock: Int,
    val imageUrl: String = "",
    val imageSourcePage: String = "",
    val imageConfidence: Double = 0.0,
    val imageStatus: String = ImageStatus.MISSING, // "found" | "missing" | "needs_review"
    val imageFailureReason: String = "",
    val imageApproved: Boolean = false,
    val isFeatured: Boolean = false,
    val salesCount: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long,
    val customerName: String,
    val phone: String,
    val address: String,
    val paymentMethod: String, // "cod" | "card"
    val status: String, // "received" | "preparing" | "out_for_delivery" | "delivered"
    val totalAmount: Double,
    val itemsJson: String, // serialized list of OrderItemDto
    val prescriptionUri: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

object BookingStatus {
    const val PENDING = "pending"
    const val ACCEPTED = "accepted"
    const val PROPOSED = "proposed"
    const val DECLINED = "declined"
    const val COMPLETED = "completed"
    const val CANCELLED = "cancelled"

    fun normalize(raw: String): String = when (raw.lowercase()) {
        "confirmed" -> ACCEPTED
        else -> raw.lowercase()
    }
}

@Immutable
@Entity(tableName = "service_bookings")
data class ServiceBookingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long,
    val customerName: String,
    val phone: String,
    val serviceType: String, // blood_pressure, glucose, injections, home_nursing
    val scheduledDate: String, // yyyy-MM-dd
    val scheduledTime: String, // HH:mm
    val alternativeDateTime: String = "", // optional yyyy-MM-dd HH:mm
    val notes: String = "",
    val status: String = BookingStatus.PENDING, // pending | accepted | proposed | declined | completed | cancelled
    val proposedDate: String = "",
    val proposedTime: String = "",
    val pharmacistMessage: String = "",
    val lastActionBy: String = "customer", // "customer" | "owner"
    val ownerUnread: Boolean = true,
    val customerUnread: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

object AvatarSourceType {
    const val DEFAULT = "default"
    const val AVATAR = "avatar"
    const val PHOTO = "photo"
}

@Immutable
@Entity(
    tableName = "users",
    indices = [Index(value = ["identifier"], unique = true)]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val nameAr: String = "",
    val nameEn: String = "",
    val identifier: String, // phone or email
    val password: String,
    val role: String = "customer", // "customer" | "owner"
    val savedAddresses: String = "", // newline-delimited saved addresses
    val profilePhotoPath: String = "",
    val avatarId: String = "",
    val activeAvatarType: String = AvatarSourceType.DEFAULT,
    val gender: String = "", // "male" | "female"
    val createdAt: Long = System.currentTimeMillis()
)

@Immutable
@Entity(tableName = "image_cache")
data class ImageCacheEntity(
    @PrimaryKey val productId: Long,
    val queryUsed: String = "",
    val imageUrl: String = "",
    val sourcePage: String = "",
    val confidence: Double = 0.0,
    val status: String = ImageStatus.MISSING, // "found" | "missing" | "needs_review"
    val failureReason: String = "",
    val cachedAt: Long = System.currentTimeMillis()
)
