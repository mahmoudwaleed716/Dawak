package com.example.notifications

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.orders.OrderCloudStatus
import com.example.data.orders.OrdersRepository
import com.example.data.prescriptions.PrescriptionStatus
import com.example.data.prescriptions.PrescriptionsRepository
import com.example.i18n.AppStrings
import com.example.ui.theme.AppLanguage
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor

private const val TAG = "PharmacistOrderFGS"

/**
 * Foreground service started ONLY for pharmacist / team accounts after login and stopped on logout.
 * Keeps real-time Firestore listeners active in the background for orders, prescriptions, and patient chats
 * so local notifications fire reliably even when the app is backgrounded.
 */
class PharmacistOrderForegroundService : Service() {

    private val bgExecutor = Dispatchers.Default.asExecutor()
    private val notifPrefs by lazy {
        applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private var ordersListener: ListenerRegistration? = null
    private var prescriptionsListener: ListenerRegistration? = null
    private var chatsListener: ListenerRegistration? = null

    private var ordersSeeded = false
    private var prescriptionsSeeded = false
    private var chatsSeeded = false

    private var activeWatchOrders = false
    private var activeWatchPrescriptions = false
    private var activeWatchChats = false
    private var activeLanguage: AppLanguage = AppLanguage.AR

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            detachAllListeners()
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val langName = intent?.getStringExtra(EXTRA_LANGUAGE) ?: AppLanguage.AR.name
        activeLanguage = if (langName == AppLanguage.EN.name) AppLanguage.EN else AppLanguage.AR
        val watchOrders = intent?.getBooleanExtra(EXTRA_WATCH_ORDERS, true) ?: true
        val watchPrescriptions = intent?.getBooleanExtra(EXTRA_WATCH_PRESCRIPTIONS, true) ?: true
        val watchChats = intent?.getBooleanExtra(EXTRA_WATCH_CHATS, true) ?: true

        val strings = AppStrings.get(activeLanguage)
        val ongoingNotification = NotificationHelper.buildPharmacistServiceNotification(
            context = this,
            title = strings.pharmacistServiceNotificationTitle
        )

        try {
            val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            } else {
                0
            }
            ServiceCompat.startForeground(this, FOREGROUND_NOTIFICATION_ID, ongoingNotification, fgsType)
        } catch (t: Throwable) {
            Log.w(TAG, "Unable to promote PharmacistOrderForegroundService to foreground: ${t.message}")
            stopSelf()
            return START_NOT_STICKY
        }

        syncListeners(
            watchOrders = watchOrders,
            watchPrescriptions = watchPrescriptions,
            watchChats = watchChats
        )

        return START_STICKY
    }

    override fun onDestroy() {
        detachAllListeners()
        super.onDestroy()
    }

    private fun getFirestore(): FirebaseFirestore? = runCatching {
        val dbId = applicationContext.getString(R.string.firestore_database_id)
        FirebaseFirestore.getInstance(dbId)
    }.getOrNull()

    private fun syncListeners(
        watchOrders: Boolean,
        watchPrescriptions: Boolean,
        watchChats: Boolean
    ) {
        val db = getFirestore() ?: return

        if (watchOrders && (!activeWatchOrders || ordersListener == null)) {
            activeWatchOrders = true
            ordersSeeded = false
            ordersListener?.remove()
            ordersListener = runCatching {
                db.collection(OrdersRepository.COLLECTION_ORDERS)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(200L)
                    .addSnapshotListener(bgExecutor) { snapshot, error ->
                        if (error != null || snapshot == null) return@addSnapshotListener
                        val known = getNotifiedSet(KEY_NOTIFIED_ORDER_IDS)
                        if (!ordersSeeded) {
                            snapshot.documents.forEach { doc -> known.add(doc.id) }
                            saveNotifiedSet(KEY_NOTIFIED_ORDER_IDS, known)
                            ordersSeeded = true
                            return@addSnapshotListener
                        }
                        var changed = false
                        val strings = AppStrings.get(activeLanguage)
                        for (doc in snapshot.documents) {
                            if (doc.id in known) continue
                            val isTest = doc.getBoolean("isTest") ?: false
                            val status = OrderCloudStatus.normalize(doc.getString("status"))
                            known.add(doc.id)
                            changed = true
                            if (!isTest && status == OrderCloudStatus.RECEIVED) {
                                val orderNum = doc.getString("orderNumber").orEmpty().ifBlank { doc.id.take(6) }
                                val customerName = doc.getString("customerName").orEmpty().trim()
                                val bodyText = if (customerName.isNotBlank()) {
                                    "#$orderNum • $customerName"
                                } else {
                                    "#$orderNum • ${strings.orderNewPharmacistNotifBody}"
                                }
                                NotificationHelper.showPharmacyNotification(
                                    context = applicationContext,
                                    notificationId = 2100 + (doc.id.hashCode() and 0x7F),
                                    title = strings.orderNewPharmacistNotifTitle,
                                    body = bodyText,
                                    openTarget = NotificationHelper.TARGET_OWNER_ORDERS
                                )
                            }
                        }
                        if (changed) saveNotifiedSet(KEY_NOTIFIED_ORDER_IDS, known)
                    }
            }.getOrNull()
        } else if (!watchOrders && activeWatchOrders) {
            activeWatchOrders = false
            ordersListener?.remove()
            ordersListener = null
        }

        if (watchPrescriptions && (!activeWatchPrescriptions || prescriptionsListener == null)) {
            activeWatchPrescriptions = true
            prescriptionsSeeded = false
            prescriptionsListener?.remove()
            prescriptionsListener = runCatching {
                db.collection(PrescriptionsRepository.COLLECTION_PRESCRIPTIONS)
                    .orderBy("createdAt", Query.Direction.DESCENDING)
                    .limit(200L)
                    .addSnapshotListener(bgExecutor) { snapshot, error ->
                        if (error != null || snapshot == null) return@addSnapshotListener
                        val known = getNotifiedSet(KEY_NOTIFIED_RX_IDS)
                        if (!prescriptionsSeeded) {
                            snapshot.documents.forEach { doc -> known.add(doc.id) }
                            saveNotifiedSet(KEY_NOTIFIED_RX_IDS, known)
                            prescriptionsSeeded = true
                            return@addSnapshotListener
                        }
                        var changed = false
                        val isAr = activeLanguage == AppLanguage.AR
                        for (doc in snapshot.documents) {
                            if (doc.id in known) continue
                            val status = PrescriptionStatus.normalize(doc.getString("status"))
                            known.add(doc.id)
                            changed = true
                            if (status == PrescriptionStatus.NEW) {
                                val patientName = doc.getString("name").orEmpty().trim()
                                val title = if (isAr) "روشتة جديدة" else "New Prescription"
                                val body = if (patientName.isNotBlank()) {
                                    if (isAr) "وصلت روشتة جديدة من $patientName" else "New prescription from $patientName"
                                } else {
                                    if (isAr) "وصلت روشتة جديدة للمراجعة" else "A new prescription is ready for review"
                                }
                                NotificationHelper.showPharmacyNotification(
                                    context = applicationContext,
                                    notificationId = 2300 + (doc.id.hashCode() and 0x7F),
                                    title = title,
                                    body = body,
                                    openTarget = NotificationHelper.TARGET_OWNER_PRESCRIPTIONS
                                )
                            }
                        }
                        if (changed) saveNotifiedSet(KEY_NOTIFIED_RX_IDS, known)
                    }
            }.getOrNull()
        } else if (!watchPrescriptions && activeWatchPrescriptions) {
            activeWatchPrescriptions = false
            prescriptionsListener?.remove()
            prescriptionsListener = null
        }

        if (watchChats && (!activeWatchChats || chatsListener == null)) {
            activeWatchChats = true
            chatsSeeded = false
            chatsListener?.remove()
            chatsListener = runCatching {
                db.collection("chats")
                    .orderBy("lastMessageAt", Query.Direction.DESCENDING)
                    .limit(100L)
                    .addSnapshotListener(bgExecutor) { snapshot, error ->
                        if (error != null || snapshot == null) return@addSnapshotListener
                        val known = getNotifiedSet(KEY_NOTIFIED_CHAT_KEYS)
                        if (!chatsSeeded) {
                            snapshot.documents.forEach { doc ->
                                val ts = doc.getTimestamp("lastMessageAt")?.toDate()?.time ?: 0L
                                val unread = doc.getLong("unreadForPharmacist") ?: 0L
                                if (unread > 0L) known.add("${doc.id}:$ts:$unread")
                            }
                            saveNotifiedSet(KEY_NOTIFIED_CHAT_KEYS, known)
                            chatsSeeded = true
                            return@addSnapshotListener
                        }
                        var changed = false
                        val isAr = activeLanguage == AppLanguage.AR
                        for (doc in snapshot.documents) {
                            val unread = doc.getLong("unreadForPharmacist") ?: 0L
                            if (unread <= 0L) continue
                            val lastRole = doc.getString("lastSenderRole").orEmpty()
                            if (lastRole.equals("pharmacist", ignoreCase = true)) continue
                            val ts = doc.getTimestamp("lastMessageAt")?.toDate()?.time ?: 0L
                            val key = "${doc.id}:$ts:$unread"
                            if (key in known) continue
                            known.add(key)
                            changed = true
                            val patientName = doc.getString("patientName").orEmpty().trim()
                                .ifBlank { doc.getString("patientPhone").orEmpty().trim() }
                            val preview = doc.getString("lastMessage").orEmpty().trim()
                                .ifBlank { if (isAr) "رسالة جديدة من عميل" else "New message from a patient" }
                            val title = if (patientName.isNotBlank()) {
                                if (isAr) "رسالة جديدة • $patientName" else "New chat • $patientName"
                            } else {
                                if (isAr) "رسالة جديدة في المحادثات" else "New patient chat message"
                            }
                            NotificationHelper.showPharmacyNotification(
                                context = applicationContext,
                                notificationId = 2500 + (doc.id.hashCode() and 0x7F),
                                title = title,
                                body = preview,
                                openTarget = NotificationHelper.TARGET_OWNER_CHATS
                            )
                        }
                        if (changed) saveNotifiedSet(KEY_NOTIFIED_CHAT_KEYS, known)
                    }
            }.getOrNull()
        } else if (!watchChats && activeWatchChats) {
            activeWatchChats = false
            chatsListener?.remove()
            chatsListener = null
        }
    }

    private fun detachAllListeners() {
        ordersListener?.remove()
        ordersListener = null
        prescriptionsListener?.remove()
        prescriptionsListener = null
        chatsListener?.remove()
        chatsListener = null
        activeWatchOrders = false
        activeWatchPrescriptions = false
        activeWatchChats = false
    }

    private fun getNotifiedSet(key: String): MutableSet<String> {
        return (notifPrefs.getStringSet(key, emptySet()) ?: emptySet()).toMutableSet()
    }

    private fun saveNotifiedSet(key: String, values: Set<String>) {
        // Keep bounded so SharedPreferences stays tiny
        val bounded = if (values.size > 300) values.toList().takeLast(250).toSet() else values
        notifPrefs.edit().putStringSet(key, bounded).apply()
    }

    companion object {
        private const val FOREGROUND_NOTIFICATION_ID = 9001
        private const val PREFS_NAME = "dawak_pharmacist_notified_events"
        private const val KEY_NOTIFIED_ORDER_IDS = "order_ids"
        private const val KEY_NOTIFIED_RX_IDS = "rx_ids"
        private const val KEY_NOTIFIED_CHAT_KEYS = "chat_keys"

        private const val ACTION_START = "com.example.notifications.ACTION_START_PHARMACIST_FGS"
        private const val ACTION_STOP = "com.example.notifications.ACTION_STOP_PHARMACIST_FGS"
        private const val EXTRA_LANGUAGE = "extra_language"
        private const val EXTRA_WATCH_ORDERS = "extra_watch_orders"
        private const val EXTRA_WATCH_PRESCRIPTIONS = "extra_watch_prescriptions"
        private const val EXTRA_WATCH_CHATS = "extra_watch_chats"

        fun start(
            context: Context,
            language: AppLanguage,
            watchOrders: Boolean,
            watchPrescriptions: Boolean,
            watchChats: Boolean
        ) {
            val appCtx = context.applicationContext
            val intent = Intent(appCtx, PharmacistOrderForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_LANGUAGE, language.name)
                putExtra(EXTRA_WATCH_ORDERS, watchOrders)
                putExtra(EXTRA_WATCH_PRESCRIPTIONS, watchPrescriptions)
                putExtra(EXTRA_WATCH_CHATS, watchChats)
            }
            runCatching {
                ContextCompat.startForegroundService(appCtx, intent)
            }.onFailure { t ->
                Log.w(TAG, "Failed to start PharmacistOrderForegroundService: ${t.message}")
            }
        }

        fun stop(context: Context) {
            val appCtx = context.applicationContext
            runCatching {
                appCtx.stopService(Intent(appCtx, PharmacistOrderForegroundService::class.java))
            }
        }
    }
}
