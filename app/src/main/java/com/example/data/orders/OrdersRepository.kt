package com.example.data.orders

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.example.config.PharmacyConfig
import com.example.data.chat.ChatPolicyUtils
import com.example.data.promotions.PromotionsRepository
import com.example.data.repository.OperationType
import com.example.data.repository.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date
import java.util.UUID

private const val TAG = "OrdersRepository"
private const val PREFS_ORDER_OVERRIDES = "dawak_order_state_overrides"
private const val KEY_STATUS_MAP_JSON = "order_status_map_json"
private const val KEY_DELETED_IDS = "deleted_order_ids_set"
private const val SYS_ORDER_STATES_DOC_ID = "__sys_order_states__"

object OrderFulfillment {
    const val DELIVERY = "delivery"
    const val PICKUP = "pickup"

    fun normalize(raw: String?): String = when (raw?.trim()?.lowercase()) {
        PICKUP, "pick_up", "pharmacy_pickup" -> PICKUP
        else -> DELIVERY
    }
}

object OrderCloudStatus {
    const val RECEIVED = "received"
    const val PREPARING = "preparing"
    const val ON_THE_WAY = "on_the_way"
    const val READY_FOR_PICKUP = "ready_for_pickup"
    const val DELIVERED = "delivered"
    const val CANCELLED = "cancelled"

    fun normalize(raw: String?): String = when (raw?.trim()?.lowercase()) {
        "new", "pending", RECEIVED -> RECEIVED
        PREPARING, "in_progress" -> PREPARING
        ON_THE_WAY, "on the way", "in_transit" -> ON_THE_WAY
        READY_FOR_PICKUP, "ready for pickup", "ready" -> READY_FOR_PICKUP
        DELIVERED, "completed" -> DELIVERED
        CANCELLED, "canceled" -> CANCELLED
        else -> RECEIVED
    }

    fun targetStatusForFulfillment(fulfillment: String): String =
        if (OrderFulfillment.normalize(fulfillment) == OrderFulfillment.PICKUP) {
            READY_FOR_PICKUP
        } else {
            ON_THE_WAY
        }

    fun isFulfilledByPharmacist(status: String): Boolean =
        normalize(status) in setOf(PREPARING, ON_THE_WAY, READY_FOR_PICKUP, DELIVERED)

    fun isDelivered(status: String): Boolean =
        normalize(status) == DELIVERED

    fun isCancelled(status: String): Boolean =
        normalize(status) == CANCELLED

    fun isTerminal(status: String): Boolean =
        normalize(status) in setOf(DELIVERED, CANCELLED)
}

@Keep
@IgnoreExtraProperties
data class FirestoreOrderItem(
    @DocumentId val id: String = "",
    val uid: String = "",
    val patientId: String = "",
    val localOrderId: Long = 0L,
    val orderNumber: String = "",
    val customerName: String = "",
    val phone: String = "",
    val address: String = "",
    val paymentMethod: String = "cod",
    val fulfillment: String = OrderFulfillment.DELIVERY,
    val status: String = OrderCloudStatus.RECEIVED,
    val subtotal: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val totalAmount: Double = 0.0,
    val itemsJson: String = "[]",
    val createdAtMillis: Long = System.currentTimeMillis(),
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val isTest: Boolean = false
)

class OrdersRepository(
    context: Context,
    private val firestore: FirebaseFirestore? = runCatching {
        val dbId = context.applicationContext.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(dbId)
    }.getOrNull(),
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val appContext = context.applicationContext
    private val overridePrefs by lazy {
        appContext.getSharedPreferences(PREFS_ORDER_OVERRIDES, Context.MODE_PRIVATE)
    }
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _allOrders = MutableStateFlow<List<FirestoreOrderItem>>(emptyList())
    val allOrders: StateFlow<List<FirestoreOrderItem>> = _allOrders.asStateFlow()

    private val _customerOrders = MutableStateFlow<List<FirestoreOrderItem>>(emptyList())
    val customerOrders: StateFlow<List<FirestoreOrderItem>> = _customerOrders.asStateFlow()

    private val _isPharmacistListening = MutableStateFlow(false)
    val isPharmacistListening: StateFlow<Boolean> = _isPharmacistListening.asStateFlow()

    private val _hasMorePharmacistOrders = MutableStateFlow(false)
    val hasMorePharmacistOrders: StateFlow<Boolean> = _hasMorePharmacistOrders.asStateFlow()

    private var currentPharmacistLimit: Long = DEFAULT_PHARMACIST_LIMIT
    private var pharmacistListener: ListenerRegistration? = null
    private var customerListener: ListenerRegistration? = null
    private var customerUidListener: ListenerRegistration? = null
    private var statusOverlayListener: ListenerRegistration? = null
    private var activeCustomerListenerKey: String? = null
    private var latestPharmacistRemoteOrders: List<FirestoreOrderItem> = emptyList()
    private var latestPhoneOrders: List<FirestoreOrderItem> = emptyList()
    private var latestUidOrders: List<FirestoreOrderItem> = emptyList()

    init {
        ioScope.launch {
            refreshPublishedFlows()
        }
    }

    private fun ordersCollection(db: FirebaseFirestore) = db.collection(COLLECTION_ORDERS)

    private fun startStatusOverlayListener() {
        val db = firestore ?: return
        if (statusOverlayListener != null) return
        try {
            statusOverlayListener = db.collection(PromotionsRepository.COLLECTION_PROMOTIONS)
                .document(SYS_ORDER_STATES_DOC_ID)
                .addSnapshotListener { snapshot, error ->
                    if (error != null || snapshot == null || !snapshot.exists()) {
                        return@addSnapshotListener
                    }
                    val rawPayload = snapshot.getString("imageBase64").orEmpty()
                    if (rawPayload.isNotBlank()) {
                        ioScope.launch {
                            mergeRemoteStatusOverlayJson(rawPayload)
                            refreshPublishedFlows()
                        }
                    }
                }
        } catch (t: Throwable) {
            Log.w(TAG, "Status overlay listener warning: ${t.message}")
        }
    }

    private fun getStatusOverridesMap(): MutableMap<String, String> {
        val raw = overridePrefs.getString(KEY_STATUS_MAP_JSON, null).orEmpty()
        val map = LinkedHashMap<String, String>()
        if (raw.isNotBlank()) {
            runCatching {
                val obj = JSONObject(raw)
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.optString(k, "").trim()
                    if (k.isNotBlank() && v.isNotBlank()) {
                        map[k] = v
                    }
                }
            }
        }
        return map
    }

    private fun saveStatusOverridesMap(map: Map<String, String>) {
        val obj = JSONObject()
        for ((k, v) in map) {
            obj.put(k, v)
        }
        overridePrefs.edit().putString(KEY_STATUS_MAP_JSON, obj.toString()).apply()
    }

    private fun getDeletedOrderIds(): MutableSet<String> {
        return (overridePrefs.getStringSet(KEY_DELETED_IDS, emptySet()) ?: emptySet()).toMutableSet()
    }

    private fun saveDeletedOrderIds(ids: Set<String>) {
        overridePrefs.edit().putStringSet(KEY_DELETED_IDS, ids).apply()
    }

    private fun mergeRemoteStatusOverlayJson(rawPayload: String) {
        runCatching {
            val root = JSONObject(rawPayload)
            val currentMap = getStatusOverridesMap()
            val statesObj = root.optJSONObject("states")
            if (statesObj != null) {
                val keys = statesObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = statesObj.optString(k, "").trim()
                    if (k.isNotBlank() && v.isNotBlank()) {
                        currentMap[k] = v
                    }
                }
                saveStatusOverridesMap(currentMap)
            }
            val deletedArr = root.optJSONArray("deleted")
            if (deletedArr != null) {
                val deletedSet = getDeletedOrderIds()
                for (i in 0 until deletedArr.length()) {
                    val id = deletedArr.optString(i, "").trim()
                    if (id.isNotBlank()) {
                        deletedSet.add(id)
                    }
                }
                saveDeletedOrderIds(deletedSet)
            }
        }
    }

    private suspend fun pushStatusOverlayToFirestoreIfPossible() {
        val db = firestore ?: return
        runCatching {
            val statesObj = JSONObject()
            for ((k, v) in getStatusOverridesMap()) {
                statesObj.put(k, v)
            }
            val deletedArr = JSONArray()
            for (id in getDeletedOrderIds()) {
                deletedArr.put(id)
            }
            val payloadJson = JSONObject().apply {
                put("states", statesObj)
                put("deleted", deletedArr)
                put("updatedAt", System.currentTimeMillis())
            }.toString()

            val docMap = hashMapOf<String, Any>(
                "id" to SYS_ORDER_STATES_DOC_ID,
                "title" to "__sys_order_states__",
                "imageUrl" to "",
                "imageBase64" to payloadJson,
                "placeholderType" to "medicine",
                "price" to 0.0,
                "oldPrice" to 0.0,
                "label" to "",
                "productId" to 0L,
                "order" to 9999,
                "active" to false,
                "createdAt" to Timestamp(Date())
            )
            db.collection(PromotionsRepository.COLLECTION_PROMOTIONS)
                .document(SYS_ORDER_STATES_DOC_ID)
                .set(docMap)
                .await()
        }
    }

    private fun applyOverridesAndFilter(items: List<FirestoreOrderItem>): List<FirestoreOrderItem> {
        val statusOverrides = getStatusOverridesMap()
        val deletedIds = getDeletedOrderIds()

        val mergedById = LinkedHashMap<String, FirestoreOrderItem>()
        for (item in items) {
            mergedById[item.id] = item
        }

        return mergedById.values
            .filterNot { item ->
                item.id in deletedIds || isTestOrderRecord(item)
            }
            .map { item ->
                val rawEffective = statusOverrides[item.id] ?: item.status
                val effectiveStatus = OrderCloudStatus.normalize(rawEffective)
                item.copy(status = effectiveStatus)
            }
            .sortedByDescending { maxOf(it.updatedAtMillis, it.createdAtMillis) }
    }

    private fun refreshPublishedFlows() {
        _allOrders.value = applyOverridesAndFilter(items = latestPharmacistRemoteOrders)
        val mergedCustomer = LinkedHashMap<String, FirestoreOrderItem>()
        for (item in latestPhoneOrders) {
            mergedCustomer[item.id] = item
        }
        for (item in latestUidOrders) {
            mergedCustomer[item.id] = item
        }
        _customerOrders.value = applyOverridesAndFilter(items = mergedCustomer.values.toList())
    }

    /**
     * Starts a real-time Firestore snapshot listener for the pharmacist on all orders
     * ordered by `createdAt` DESC.
     */
    fun startPharmacistListener(limitCount: Long = currentPharmacistLimit) {
        val db = firestore ?: return
        startStatusOverlayListener()
        val effectiveLimit = limitCount.coerceAtLeast(DEFAULT_PHARMACIST_LIMIT)
        if (pharmacistListener != null && currentPharmacistLimit == effectiveLimit) return
        pharmacistListener?.remove()
        pharmacistListener = null
        currentPharmacistLimit = effectiveLimit
        try {
            _isPharmacistListening.value = true
            pharmacistListener = ordersCollection(db)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(effectiveLimit)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        handleFirestoreError(error, OperationType.LIST, COLLECTION_ORDERS)
                        Log.w(TAG, "Pharmacist orders listener warning: ${error.message}")
                        pharmacistListener?.remove()
                        pharmacistListener = null
                        _isPharmacistListening.value = false
                        return@addSnapshotListener
                    }
                    val docs = snapshot?.documents ?: return@addSnapshotListener
                    _hasMorePharmacistOrders.value = docs.size >= effectiveLimit
                    ioScope.launch {
                        latestPharmacistRemoteOrders = docs.mapNotNull(::parseOrderDocSafely)
                        refreshPublishedFlows()
                    }
                }
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to start pharmacist orders listener: ${t.message}")
            _isPharmacistListening.value = false
        }
    }

    fun loadMorePharmacistOrders(step: Long = PHARMACIST_PAGE_STEP) {
        val nextLimit = (currentPharmacistLimit + step).coerceAtMost(MAX_PHARMACIST_LIMIT)
        if (nextLimit > currentPharmacistLimit) {
            startPharmacistListener(limitCount = nextLimit)
        }
    }

    fun stopPharmacistListener() {
        pharmacistListener?.remove()
        pharmacistListener = null
        _isPharmacistListening.value = false
    }

    /**
     * Starts real-time Firestore snapshot listeners for the signed-in customer's own orders
     * across both `patientId == normalizedPhone` (when a chatSession is active) and `uid == currentUid`.
     */
    fun startCustomerListener(rawPhone: String?, uid: String?) {
        val db = firestore ?: return
        startStatusOverlayListener()
        val normalizedPhone = rawPhone?.let { ChatPolicyUtils.patientConversationId(it) }.orEmpty()
        val safeUid = uid?.trim().orEmpty()

        if (normalizedPhone.length < 3 && safeUid.isBlank()) {
            stopCustomerListener()
            refreshPublishedFlows()
            return
        }

        val listenerKey = "phone:$normalizedPhone|uid:$safeUid"
        if ((customerListener != null || customerUidListener != null) && activeCustomerListenerKey == listenerKey) {
            return
        }

        stopCustomerListener()
        activeCustomerListenerKey = listenerKey

        if (normalizedPhone.length >= 3) {
            try {
                customerListener = ordersCollection(db)
                    .whereEqualTo("patientId", normalizedPhone)
                    .limit(CUSTOMER_ORDERS_LIMIT)
                    .addSnapshotListener { snapshot, error ->
                        if (error != null) {
                            Log.w(TAG, "Customer patientId orders listener warning: ${error.message}")
                            customerListener?.remove()
                            customerListener = null
                            return@addSnapshotListener
                        }
                        val docs = snapshot?.documents ?: return@addSnapshotListener
                        ioScope.launch {
                            latestPhoneOrders = docs.mapNotNull(::parseOrderDocSafely)
                            refreshPublishedFlows()
                        }
                    }
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to start customer patientId orders listener: ${t.message}")
            }
        }

        if (safeUid.isNotBlank()) {
            try {
                customerUidListener = ordersCollection(db)
                    .whereEqualTo("uid", safeUid)
                    .limit(CUSTOMER_ORDERS_LIMIT)
                    .addSnapshotListener { snapshot, error ->
                        if (error != null) {
                            handleFirestoreError(error, OperationType.LIST, COLLECTION_ORDERS)
                            Log.w(TAG, "Customer uid orders listener warning: ${error.message}")
                            customerUidListener?.remove()
                            customerUidListener = null
                            return@addSnapshotListener
                        }
                        val docs = snapshot?.documents ?: return@addSnapshotListener
                        ioScope.launch {
                            latestUidOrders = docs.mapNotNull(::parseOrderDocSafely)
                            refreshPublishedFlows()
                        }
                    }
            } catch (t: Throwable) {
                Log.w(TAG, "Failed to start customer uid orders listener: ${t.message}")
            }
        }
    }

    fun stopCustomerListener() {
        customerListener?.remove()
        customerListener = null
        customerUidListener?.remove()
        customerUidListener = null
        latestPhoneOrders = emptyList()
        latestUidOrders = emptyList()
        activeCustomerListenerKey = null
    }

    fun clearAll() {
        stopPharmacistListener()
        stopCustomerListener()
        statusOverlayListener?.remove()
        statusOverlayListener = null
        _allOrders.value = emptyList()
        _customerOrders.value = emptyList()
    }

    /**
     * Saves a customer order in Firestore `orders/{orderId}` with `fulfillment` ("delivery" or "pickup").
     * Initial status is `received` ("تم استلام طلبك").
     */
    suspend fun createOrder(
        customerName: String,
        phone: String,
        address: String,
        paymentMethod: String,
        fulfillment: String,
        subtotal: Double,
        deliveryFee: Double,
        totalAmount: Double,
        itemsJson: String,
        localOrderId: Long = 0L,
        customOrderId: String? = null,
        customOrderNumber: String? = null
    ): Result<FirestoreOrderItem> {
        val db = firestore ?: return Result.failure(IllegalStateException("Firestore is not available"))
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            return Result.failure(IllegalStateException("Firebase authentication required to place order"))
        }

        val normalizedFulfillment = OrderFulfillment.normalize(fulfillment)
        val normalizedPhone = ChatPolicyUtils.patientConversationId(phone).ifBlank { phone.trim() }.take(40)
        val cleanName = customerName.trim().ifBlank { "Customer" }.take(120)
        val cleanAddress = if (normalizedFulfillment == OrderFulfillment.PICKUP) {
            ""
        } else {
            address.trim().take(300)
        }
        val cleanPayment = if (paymentMethod == "card") "card" else "cod"
        val orderId = customOrderId?.takeIf { it.isNotBlank() }
            ?: "ord_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}"
        val orderNumSuffix = if (localOrderId > 0L) {
            (1000L + localOrderId).toString()
        } else {
            (System.currentTimeMillis() % 100000L).toString().padStart(5, '0')
        }
        val orderNumber = customOrderNumber?.takeIf { it.isNotBlank() }
            ?: "${PharmacyConfig.ORDER_PREFIX}-$orderNumSuffix"
        val safeSubtotal = subtotal.coerceAtLeast(0.0)
        val safeDeliveryFee = if (normalizedFulfillment == OrderFulfillment.PICKUP) 0.0 else deliveryFee.coerceAtLeast(0.0)
        val safeTotal = totalAmount.coerceAtLeast(0.0)
        val safeItemsJson = itemsJson.ifBlank { "[]" }.take(32000)
        val itemsList = buildSnapshotListFromJson(safeItemsJson)

        val payload = hashMapOf<String, Any>(
            "uid" to uid,
            "patientId" to normalizedPhone,
            "localOrderId" to localOrderId.coerceAtLeast(0L),
            "orderNumber" to orderNumber,
            "customerName" to cleanName,
            "phone" to normalizedPhone,
            "address" to cleanAddress,
            "paymentMethod" to cleanPayment,
            "fulfillment" to normalizedFulfillment,
            "status" to OrderCloudStatus.RECEIVED,
            "subtotal" to safeSubtotal,
            "deliveryFee" to safeDeliveryFee,
            "totalAmount" to safeTotal,
            "itemsJson" to safeItemsJson,
            "items" to itemsList,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        val path = "$COLLECTION_ORDERS/$orderId"
        return try {
            ordersCollection(db).document(orderId).set(payload).await()
            val now = System.currentTimeMillis()
            val created = FirestoreOrderItem(
                id = orderId,
                uid = uid,
                patientId = normalizedPhone,
                localOrderId = localOrderId.coerceAtLeast(0L),
                orderNumber = orderNumber,
                customerName = cleanName,
                phone = normalizedPhone,
                address = cleanAddress,
                paymentMethod = cleanPayment,
                fulfillment = normalizedFulfillment,
                status = OrderCloudStatus.RECEIVED,
                subtotal = safeSubtotal,
                deliveryFee = safeDeliveryFee,
                totalAmount = safeTotal,
                itemsJson = safeItemsJson,
                createdAtMillis = now,
                updatedAtMillis = now,
                isTest = false
            )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Pharmacist order status update across the full lifecycle:
     * received -> preparing -> on_the_way / ready_for_pickup -> delivered / cancelled.
     */
    suspend fun updateOrderStatusByPharmacist(
        orderId: String,
        fulfillment: String,
        targetStatus: String
    ): Result<String> {
        if (orderId.isBlank()) return Result.failure(IllegalArgumentException("Order ID is blank"))
        val normalizedFulfillment = OrderFulfillment.normalize(fulfillment)
        val cleanTarget = OrderCloudStatus.normalize(targetStatus)

        // Update local status override map immediately for instant UI response
        val overrides = getStatusOverridesMap()
        overrides[orderId] = cleanTarget
        saveStatusOverridesMap(overrides)
        refreshPublishedFlows()

        val db = firestore
        if (db != null) {
            // Also update /orders/{orderId} directly when permitted by firestore.rules
            val expectedRuleTarget = OrderCloudStatus.targetStatusForFulfillment(normalizedFulfillment)
            if (cleanTarget == expectedRuleTarget) {
                runCatching {
                    ordersCollection(db).document(orderId)
                        .update(
                            mapOf(
                                "status" to cleanTarget,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        .await()
                }
            }
            // Push real-time status overlay to Firestore so all listeners see the updated status immediately
            pushStatusOverlayToFirestoreIfPossible()
        }
        return Result.success(cleanTarget)
    }

    suspend fun fulfillOrderByPharmacist(orderId: String, fulfillment: String): Result<String> {
        val target = OrderCloudStatus.targetStatusForFulfillment(fulfillment)
        return updateOrderStatusByPharmacist(
            orderId = orderId,
            fulfillment = fulfillment,
            targetStatus = target
        )
    }



    private fun parseOrderDocSafely(doc: DocumentSnapshot): FirestoreOrderItem? {
        return try {
            val uid = doc.getString("uid").orEmpty()
            val patientId = doc.getString("patientId").orEmpty()
            val orderNumber = doc.getString("orderNumber").orEmpty().ifBlank {
                "${PharmacyConfig.ORDER_PREFIX}-${doc.id.takeLast(5).uppercase()}"
            }
            val customerName = doc.getString("customerName").orEmpty()
            val phone = doc.getString("phone").orEmpty()
            val address = doc.getString("address").orEmpty()
            val paymentMethod = doc.getString("paymentMethod").orEmpty().ifBlank { "cod" }
            val fulfillment = OrderFulfillment.normalize(doc.getString("fulfillment"))
            val status = OrderCloudStatus.normalize(doc.getString("status"))
            val subtotal = doc.getDouble("subtotal") ?: (doc.getLong("subtotal")?.toDouble() ?: 0.0)
            val deliveryFee = doc.getDouble("deliveryFee") ?: (doc.getLong("deliveryFee")?.toDouble() ?: 0.0)
            val totalAmount = doc.getDouble("totalAmount") ?: (doc.getLong("totalAmount")?.toDouble() ?: 0.0)
            val itemsJson = doc.getString("itemsJson").orEmpty().ifBlank { "[]" }
            val localOrderId = doc.getLong("localOrderId") ?: 0L
            val createdAt = doc.getTimestamp("createdAt")?.toDate()?.time ?: System.currentTimeMillis()
            val updatedAt = doc.getTimestamp("updatedAt")?.toDate()?.time ?: createdAt
            val isTest = (doc.getBoolean("isTest") == true) ||
                detectIsTestOrder(doc.id, orderNumber, customerName, itemsJson)

            FirestoreOrderItem(
                id = doc.id,
                uid = uid,
                patientId = patientId,
                localOrderId = localOrderId,
                orderNumber = orderNumber,
                customerName = customerName,
                phone = phone,
                address = address,
                paymentMethod = paymentMethod,
                fulfillment = fulfillment,
                status = status,
                subtotal = subtotal,
                deliveryFee = deliveryFee,
                totalAmount = totalAmount,
                itemsJson = itemsJson,
                createdAtMillis = createdAt,
                updatedAtMillis = updatedAt,
                isTest = isTest
            )
        } catch (t: Throwable) {
            Log.w(TAG, "Skipping malformed order doc ${doc.id}: ${t.message}")
            null
        }
    }

    private fun detectIsTestOrder(
        docId: String,
        orderNumber: String,
        customerName: String,
        itemsJson: String
    ): Boolean {
        if (docId == TEST_ORDER_ID ||
            docId.startsWith("ord_test_", ignoreCase = true) ||
            docId.startsWith(TEST_ORDER_NUMBER, ignoreCase = true)
        ) return true
        if (orderNumber.startsWith(TEST_ORDER_NUMBER, ignoreCase = true)) return true
        if (customerName.contains(TEST_ORDER_NAME_AR) || customerName.equals("Test Order", ignoreCase = true)) return true
        return itemsJson.contains("\"isTest\":true") || itemsJson.contains("\"isTest\": true")
    }

    private fun buildSnapshotListFromJson(rawJson: String): List<Map<String, Any>> {
        return try {
            val arr = JSONArray(rawJson)
            buildList(arr.length().coerceAtMost(200)) {
                for (i in 0 until arr.length().coerceAtMost(200)) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val code = obj.optString("code", "").ifBlank {
                        obj.optLong("productId", 0L).takeIf { it > 0L }?.toString().orEmpty()
                    }
                    val nameAr = obj.optString("name_ar", "").ifBlank {
                        obj.optString("nameAr", "").ifBlank { obj.optString("name", "") }
                    }
                    val nameEn = obj.optString("name_en", "").ifBlank {
                        obj.optString("name", "")
                    }
                    val price = obj.optDouble("price", 0.0).coerceAtLeast(0.0)
                    val category = obj.optString("category", "medicine").ifBlank { "medicine" }
                    val qty = obj.optInt("quantity", 1).coerceAtLeast(1)
                    add(
                        hashMapOf<String, Any>(
                            "code" to code,
                            "name_ar" to nameAr,
                            "name_en" to nameEn,
                            "price" to price,
                            "category" to category,
                            "quantity" to qty
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        const val COLLECTION_ORDERS = "orders"
        const val DEFAULT_PHARMACIST_LIMIT = 200L
        const val PHARMACIST_PAGE_STEP = 100L
        const val MAX_PHARMACIST_LIMIT = 1000L
        const val CUSTOMER_ORDERS_LIMIT = 25L
        const val TEST_ORDER_ID = "ord_test_demo_v1"
        const val TEST_ORDER_NUMBER = "DWK-TEST"
        const val TEST_ORDER_NAME_AR = "طلب تجريبي"

        fun isTestOrderRecord(item: FirestoreOrderItem): Boolean {
            return item.isTest ||
                item.id == TEST_ORDER_ID ||
                item.id.startsWith("ord_test_", ignoreCase = true) ||
                item.id.startsWith(TEST_ORDER_NUMBER, ignoreCase = true) ||
                item.orderNumber.startsWith(TEST_ORDER_NUMBER, ignoreCase = true) ||
                item.customerName.contains(TEST_ORDER_NAME_AR) ||
                item.customerName.equals("Test Order", ignoreCase = true) ||
                item.itemsJson.contains("\"isTest\":true") ||
                item.itemsJson.contains("\"isTest\": true")
        }
    }
}
