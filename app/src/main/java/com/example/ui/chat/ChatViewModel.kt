package com.example.ui.chat

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.config.PharmacyConfig
import com.example.data.chat.ChatConversation
import com.example.data.chat.ChatDisplayItem
import com.example.data.chat.ChatLimits
import com.example.data.chat.ChatMessage
import com.example.data.chat.ChatMessageStatus
import com.example.data.chat.ChatMessageType
import com.example.data.chat.ChatPolicyUtils
import com.example.data.chat.ChatRateLimiter
import com.example.data.chat.ChatReplyReference
import com.example.data.chat.ChatSenderRole
import com.example.data.chat.PendingChatMessage
import com.example.data.local.UserEntity
import com.example.data.preferences.ChatAppearancePref
import com.example.data.preferences.ChatContactOverride
import com.example.data.preferences.UserPreferences
import com.example.data.repository.ChatRepository
import com.example.data.repository.ChatStorageClientRejectedException
import com.example.data.repository.ChatStorageNotProvisionedException
import com.example.data.repository.ChatStoragePermissionDeniedException
import com.example.data.repository.ChatStorageTemporaryException
import com.example.data.repository.ChatVoiceSendException
import com.example.data.repository.extractFirestoreErrorCode
import com.example.util.BookingDateTimeUtils
import com.example.util.ChatFileTooLargeException
import com.example.util.authStateFlow
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.delay
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

private const val CHAT_VM_TAG = "ChatViewModel"

const val CHAT_ERR_STORAGE_NOT_ENABLED = "__CHAT_ERR_STORAGE_NOT_ENABLED__"
const val CHAT_ERR_STORAGE_PERMISSION = "__CHAT_ERR_STORAGE_PERMISSION__"
const val CHAT_ERR_FILE_TOO_LARGE = "__CHAT_ERR_FILE_TOO_LARGE__"
const val CHAT_ERR_STORAGE_REJECTED = "__CHAT_ERR_STORAGE_REJECTED__"
const val CHAT_ERR_NETWORK_TEMPORARY = "__CHAT_ERR_NETWORK_TEMPORARY__"
const val CHAT_ERR_VOICE_PREFIX = "__CHAT_VOICE_ERR__:"

fun isNonRetryableChatError(errorReason: String?): Boolean {
    return errorReason == CHAT_ERR_STORAGE_NOT_ENABLED ||
        errorReason == CHAT_ERR_STORAGE_PERMISSION ||
        errorReason == CHAT_ERR_FILE_TOO_LARGE ||
        errorReason == CHAT_ERR_STORAGE_REJECTED ||
        errorReason == "Local media file missing"
}

fun observeNetworkConnectivity(context: Context): Flow<Boolean> = callbackFlow {
    val appCtx = context.applicationContext
    val cm = appCtx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    if (cm == null) {
        trySend(true)
        close()
        return@callbackFlow
    }
    fun isConnected(): Boolean {
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
    trySend(isConnected())
    val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            trySend(true)
        }

        override fun onLost(network: Network) {
            trySend(isConnected())
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            trySend(networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET))
        }
    }
    val request = NetworkRequest.Builder()
        .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        .build()
    try {
        cm.registerNetworkCallback(request, callback)
    } catch (_: Exception) {
        trySend(isConnected())
    }
    awaitClose {
        try {
            cm.unregisterNetworkCallback(callback)
        } catch (_: Exception) {
        }
    }
}.distinctUntilChanged()

data class ChatThreadUiState(
    val conversation: ChatConversation? = null,
    val messages: List<ChatDisplayItem> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingOlder: Boolean = false,
    val hasMoreOlder: Boolean = false,
    val error: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModel(
    private val repository: ChatRepository,
    private val preferences: UserPreferences,
    private val networkFlow: Flow<Boolean>,
    private val auth: FirebaseAuth = Firebase.auth,
    private val appContext: Context? = null
) : ViewModel() {

    private val rateLimiter = ChatRateLimiter(ChatLimits.MAX_MESSAGES_PER_MINUTE, 60_000L)

    val firebaseUser: StateFlow<FirebaseUser?> = auth.authStateFlow()
        .stateIn(viewModelScope, SharingStarted.Eagerly, auth.currentUser)

    val isOnline: StateFlow<Boolean> = networkFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    val chatContactOverrides: StateFlow<Map<String, ChatContactOverride>> = preferences.chatContactOverrides
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val chatAppearanceByUser: StateFlow<Map<String, ChatAppearancePref>> = preferences.chatAppearanceByUser
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    private val _pendingQueue = MutableStateFlow<List<PendingChatMessage>>(emptyList())
    val pendingQueue: StateFlow<List<PendingChatMessage>> = _pendingQueue.asStateFlow()

    private val _chatNoticeMessage = MutableStateFlow<String?>(null)
    val chatNoticeMessage: StateFlow<String?> = _chatNoticeMessage.asStateFlow()

    private val _isDeletingConversation = MutableStateFlow(false)
    val isDeletingConversation: StateFlow<Boolean> = _isDeletingConversation.asStateFlow()

    // Silent background session state (tied to logged-in Dawak phone account, no Google Sign-In)
    private val _sessionReady = MutableStateFlow(false)
    val chatSessionReady: StateFlow<Boolean> = _sessionReady.asStateFlow()

    private val _isConnectingSession = MutableStateFlow(false)
    val isConnectingSession: StateFlow<Boolean> = _isConnectingSession.asStateFlow()

    private val _sessionError = MutableStateFlow<String?>(null)
    val chatSessionError: StateFlow<String?> = _sessionError.asStateFlow()

    private val _currentPatientId = MutableStateFlow<String?>(null)
    val currentPatientId: StateFlow<String?> = _currentPatientId.asStateFlow()

    private var boundSessionKey: String? = null

    // Active conversation ID being viewed (normalized patient phone) + any merged legacy session IDs
    private val _activeConversationPatientId = MutableStateFlow<String?>(null)
    private val _activeConversationMergedIds = MutableStateFlow<List<String>>(emptyList())
    private val _olderMessages = MutableStateFlow<List<ChatMessage>>(emptyList())
    private val _isLoadingOlder = MutableStateFlow(false)
    private val _hasMoreOlder = MutableStateFlow(false)
    private val _threadError = MutableStateFlow<String?>(null)

    // Optimistic pharmacist read/unread overrides keyed by normalized phone so badge clears instantly
    private val _optimisticUnreadOverrideByPhone = MutableStateFlow<Map<String, Long>>(emptyMap())

    private val _isPharmacistSession = MutableStateFlow(false)
    private val _activeStaffActor = MutableStateFlow<Pair<String, String>?>(null)

    private val _pharmacistConversationsLimit = MutableStateFlow(100L)
    private val _hasMorePharmacistConversations = MutableStateFlow(false)
    val hasMorePharmacistConversations: StateFlow<Boolean> = _hasMorePharmacistConversations.asStateFlow()

    fun loadMorePharmacistConversations(step: Long = 50L) {
        _pharmacistConversationsLimit.update { (it + step).coerceAtMost(500L) }
    }

    // Real-time patient own conversation keyed by normalized phone (single doc; stays active in background for pharmacist reply notifications)
    val patientOwnConversation: StateFlow<ChatConversation?> = combine(
        _sessionReady,
        _currentPatientId,
        _isPharmacistSession
    ) { ready, patientId, isPharmacist ->
        if (ready && !isPharmacist && !patientId.isNullOrBlank()) patientId else null
    }.flatMapLatest { patientId ->
        if (patientId == null) flowOf(null)
        else repository.observeConversation(patientId)
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                Log.w(CHAT_VM_TAG, "Error observing own conversation", fsErr ?: error)
                emit(null)
            }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val unreadPatientChatCount: StateFlow<Int> = combine(
        patientOwnConversation,
        _isPharmacistSession
    ) { conv, isPharmacist ->
        if (isPharmacist) 0 else (conv?.unreadForPatient ?: 0L).toInt().coerceAtLeast(0)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    // Real-time all conversations for Pharmacist inbox grouped strictly to ONE row per normalized phone (initial limit 100 + Load more)
    private val rawPharmacistConversations: Flow<List<ChatConversation>> = combine(
        _sessionReady,
        _isPharmacistSession,
        _pharmacistConversationsLimit
    ) { ready, isPharmacist, limitCount ->
        if (ready && isPharmacist) limitCount else 0L
    }.flatMapLatest { limitCount ->
        if (limitCount <= 0L) {
            _hasMorePharmacistConversations.value = false
            flowOf(emptyList())
        } else {
            repository.observeAllConversations(limitCount = limitCount)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    Log.w(CHAT_VM_TAG, "Error observing pharmacist inbox", fsErr ?: error)
                    emit(emptyList())
                }
        }
    }

    val pharmacistConversations: StateFlow<List<ChatConversation>> = combine(
        rawPharmacistConversations,
        _optimisticUnreadOverrideByPhone
    ) { rawList, overrides ->
        _hasMorePharmacistConversations.value = rawList.size >= _pharmacistConversationsLimit.value
        val grouped = ChatPolicyUtils.groupConversationsByNormalizedPhone(rawList)
        if (overrides.isEmpty()) {
            grouped
        } else {
            grouped.map { conv ->
                val key = ChatPolicyUtils.normalizePhoneKey(conv.patientPhone.ifBlank { conv.patientId })
                val overrideVal = overrides[key]
                if (overrideVal != null) {
                    if (conv.unreadForPharmacist == overrideVal) {
                        // Remote caught up; prune override cleanly
                        _optimisticUnreadOverrideByPhone.update { it - key }
                    }
                    conv.copy(unreadForPharmacist = overrideVal)
                } else {
                    conv
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val unreadPharmacistChatCount: StateFlow<Int> = combine(
        pharmacistConversations,
        _isPharmacistSession
    ) { convs, isPharmacist ->
        if (!isPharmacist) 0 else convs.sumOf { it.unreadForPharmacist.toInt().coerceAtLeast(0) }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    private val activeRemoteConversation: StateFlow<ChatConversation?> = combine(
        _sessionReady,
        _activeConversationPatientId
    ) { ready, patientId ->
        if (ready && !patientId.isNullOrBlank()) patientId else null
    }.flatMapLatest { patientId ->
        if (patientId == null) flowOf(null)
        else repository.observeConversation(patientId)
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                Log.w(CHAT_VM_TAG, "Error observing active conversation", fsErr ?: error)
                emit(null)
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    private val activeLiveMessages: StateFlow<List<ChatMessage>> = combine(
        _sessionReady,
        _activeConversationPatientId,
        _activeConversationMergedIds
    ) { ready, patientId, mergedIds ->
        if (!ready || patientId.isNullOrBlank()) emptyList()
        else (listOf(patientId) + mergedIds).map { it.trim() }.filter { it.isNotBlank() }.distinct()
    }.flatMapLatest { docIds ->
        if (docIds.isEmpty()) flowOf(emptyList())
        else repository.observeMessagesForPatientIds(docIds, ChatLimits.PAGE_SIZE)
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val rootError = fsErr ?: error
                Log.w(CHAT_VM_TAG, "Error observing messages", rootError)
                _threadError.value = rootError.localizedMessage ?: "Failed to load messages"
                emit(emptyList())
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeThreadState: StateFlow<ChatThreadUiState> = combine(
        activeRemoteConversation,
        activeLiveMessages,
        _olderMessages,
        _pendingQueue,
        combine(
            _activeConversationPatientId,
            _activeConversationMergedIds,
            _isLoadingOlder,
            _hasMoreOlder,
            _threadError
        ) { id, mergedIds, loadingOlder, hasMore, err ->
            Penta(id, mergedIds, loadingOlder, hasMore, err)
        }
    ) { conv, live, older, pending, meta ->
        val patientId = meta.first.orEmpty()
        val allPatientIds = (listOf(patientId) + meta.second).filter { it.isNotBlank() }.toSet()
        val liveIds = live.map { it.id }.toSet()
        val combinedRemote = (older.filter { it.id !in liveIds } + live)
            .sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
        val merged = if (patientId.isBlank()) emptyList() else {
            ChatPolicyUtils.mergeWithoutDuplicates(combinedRemote, pending, allPatientIds)
        }
        val canLoadMore = meta.fourth || live.size >= ChatLimits.PAGE_SIZE
        ChatThreadUiState(
            conversation = conv,
            messages = merged,
            isLoading = false,
            isLoadingOlder = meta.third,
            hasMoreOlder = canLoadMore && combinedRemote.isNotEmpty(),
            error = meta.fifth
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ChatThreadUiState())

    private val flushingIds = mutableSetOf<String>()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val savedJson = preferences.pendingChatQueueJson.first()
            val decoded = ChatPolicyUtils.decodePendingQueue(savedJson)
            if (decoded.isNotEmpty()) {
                _pendingQueue.value = decoded
            }
        }
        // Automatically flush queued offline messages whenever connectivity returns and session is ready
        viewModelScope.launch {
            combine(isOnline, _sessionReady) { online, ready -> online && ready }
                .distinctUntilChanged()
                .collect { canSend ->
                    if (canSend) {
                        flushPendingQueue()
                    }
                }
        }
        // Customer pharmacist-reply notifications (stays active in background via single-doc chats/{patientId} listener)
        if (appContext != null) {
            viewModelScope.launch {
                val notifPrefs = appContext.getSharedPreferences("dawak_customer_chat_notifs", Context.MODE_PRIVATE)
                var lastSeenUnreadByPatient: Pair<String, Long>? = null
                patientOwnConversation.collect { conv ->
                    if (_isPharmacistSession.value || conv == null) return@collect
                    val pid = conv.patientId.ifBlank { conv.id }
                    if (pid.isBlank()) return@collect
                    val unread = conv.unreadForPatient
                    val msgTs = conv.lastMessageAt?.toDate()?.time ?: 0L
                    val prev = lastSeenUnreadByPatient
                    lastSeenUnreadByPatient = pid to unread
                    // Do not spam while the customer is actively looking at this chat in the foreground
                    val isViewingChatForeground =
                        com.example.ui.perf.DawakPerformanceManager.isAppInForeground &&
                            _activeConversationPatientId.value == pid
                    if (unread <= 0L || msgTs <= 0L || isViewingChatForeground) return@collect
                    val prefKey = "last_reply_ts_$pid"
                    val lastNotifiedTs = notifPrefs.getLong(prefKey, 0L)
                    if (lastNotifiedTs == 0L && prev == null) {
                        // Seed on first attach so historical unread doesn't re-alert on app launch
                        notifPrefs.edit().putLong(prefKey, msgTs).apply()
                        return@collect
                    }
                    if (msgTs > lastNotifiedTs) {
                        notifPrefs.edit().putLong(prefKey, msgTs).apply()
                        val lang = runCatching { preferences.language.first() }.getOrDefault(com.example.ui.theme.AppLanguage.AR)
                        val isAr = lang == com.example.ui.theme.AppLanguage.AR
                        val title = if (isAr) "رد جديد من صيدلية دواك" else "New reply from Dawak Pharmacy"
                        val body = conv.lastMessage.trim().ifBlank {
                            if (isAr) "لديك رسالة جديدة من الصيدلي" else "You have a new message from the pharmacist"
                        }
                        com.example.notifications.NotificationHelper.showPharmacyNotification(
                            context = appContext,
                            notificationId = 1040 + (pid.hashCode() and 0x3F),
                            title = title,
                            body = body,
                            openTarget = com.example.notifications.NotificationHelper.TARGET_CUSTOMER_CHAT
                        )
                    }
                }
            }
        }
    }

    /**
     * Silently establishes Firebase Anonymous Auth + /chatSessions/{uid} for the logged-in app user.
     * No Google Sign-In prompt is ever shown.
     */
    fun ensureChatSession(
        currentUser: UserEntity?,
        nameOverride: String? = null,
        phoneOverride: String? = null,
        forceRetry: Boolean = false
    ) {
        if (_activeStaffActor.value != null && currentUser == null) {
            return
        }
        if (currentUser == null) {
            boundSessionKey = null
            _currentPatientId.value = null
            _isPharmacistSession.value = false
            _sessionReady.value = false
            _sessionError.value = null
            _isConnectingSession.value = false
            return
        }

        val effectiveRawPhone = phoneOverride?.takeIf { ChatPolicyUtils.hasValidPhone(it) }
            ?: currentUser.identifier
        val effectiveName = nameOverride?.trim()?.takeIf { it.isNotBlank() }
            ?: currentUser.name.trim()
        val normalizedPhone = ChatPolicyUtils.patientConversationId(effectiveRawPhone)
        val isPharmacist = normalizedPhone == PharmacyConfig.OWNER_PHONE || currentUser.role == "owner"
        val sessionKey = "$normalizedPhone|$effectiveName|$isPharmacist"

        _currentPatientId.value = normalizedPhone
        _isPharmacistSession.value = isPharmacist

        if (!forceRetry && boundSessionKey == sessionKey && _sessionReady.value && auth.currentUser != null) {
            return
        }

        viewModelScope.launch {
            _isConnectingSession.value = true
            _sessionError.value = null
            val result = repository.ensureAnonymousSession(
                phone = normalizedPhone,
                name = effectiveName
            )
            result.fold(
                onSuccess = {
                    boundSessionKey = sessionKey
                    _sessionReady.value = true
                    _sessionError.value = null
                    flushPendingQueue()
                },
                onFailure = { err ->
                    Log.w(CHAT_VM_TAG, "Silent anonymous chat session failed", err)
                    _sessionReady.value = false
                    _sessionError.value = err.localizedMessage ?: "Connection failed"
                }
            )
            _isConnectingSession.value = false
        }
    }

    /**
     * Binds or clears an active pharmacy staff member's Firebase Email/Password session
     * so staff with `chat_view` / `chat_reply` can observe inbox/messages and tag outgoing
     * replies internally with `repliedBy` + `repliedByName` (while customers still see the pharmacy).
     */
    fun bindStaffChatSession(staff: com.example.data.staff.StaffMember?) {
        if (staff == null) {
            if (_activeStaffActor.value != null) {
                _activeStaffActor.value = null
                boundSessionKey = null
                _isPharmacistSession.value = false
                _sessionReady.value = false
            }
            return
        }
        _activeStaffActor.value = staff.uid to staff.name
        val canViewChats = staff.perms.chatView
        _isPharmacistSession.value = canViewChats
        _sessionReady.value = auth.currentUser != null
        _sessionError.value = null
        boundSessionKey = "staff|${staff.uid}|$canViewChats"
        if (canViewChats && auth.currentUser != null) {
            viewModelScope.launch {
                repository.ensureAnonymousSession(phone = staff.phone, name = staff.name)
                _sessionReady.value = true
                flushPendingQueue()
            }
        }
    }

    fun setPharmacistSession(isPharmacist: Boolean) {
        _isPharmacistSession.value = isPharmacist
    }

    fun openConversation(patientId: String, mergedIds: List<String> = listOf(patientId)) {
        val cleanMerged = (listOf(patientId) + mergedIds).map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (_activeConversationPatientId.value != patientId || _activeConversationMergedIds.value != cleanMerged) {
            _activeConversationPatientId.value = patientId
            _activeConversationMergedIds.value = cleanMerged
            _olderMessages.value = emptyList()
            _hasMoreOlder.value = false
            _threadError.value = null
        }
    }

    fun closeConversation() {
        _activeConversationPatientId.value = null
        _activeConversationMergedIds.value = emptyList()
        _olderMessages.value = emptyList()
        _hasMoreOlder.value = false
        _threadError.value = null
    }

    fun clearNotice() {
        _chatNoticeMessage.value = null
    }

    fun saveInlineContactInfo(
        accountKey: String,
        currentPatientId: String?,
        name: String,
        phone: String
    ) {
        val cleanName = name.trim()
        val cleanPhone = BookingDateTimeUtils.normalizeWesternDigits(phone.trim())
        viewModelScope.launch {
            val pid = currentPatientId?.takeIf { it.isNotBlank() }
            if (pid != null && _sessionReady.value && auth.currentUser != null) {
                repository.updateConversationContactInfo(
                    patientId = pid,
                    patientName = cleanName,
                    patientPhone = cleanPhone
                )
            }
            preferences.saveChatContactOverride(
                accountKey = accountKey,
                name = cleanName,
                phone = cleanPhone
            )
        }
    }

    fun markConversationRead(
        patientId: String,
        viewerRole: String,
        mergedIds: List<String> = listOf(patientId),
        patientPhone: String = patientId
    ) {
        if (patientId.isBlank()) return
        val targets = (listOf(patientId) + mergedIds).map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (viewerRole == ChatSenderRole.PHARMACIST) {
            val phoneKey = ChatPolicyUtils.normalizePhoneKey(patientPhone.ifBlank { patientId })
            _optimisticUnreadOverrideByPhone.update { it + (phoneKey to 0L) }
        }
        if (!_sessionReady.value || auth.currentUser == null) return
        viewModelScope.launch {
            for (targetId in targets) {
                repository.markAsRead(targetId, viewerRole)
            }
        }
    }

    fun markConversationUnreadForPharmacist(
        patientId: String,
        patientPhone: String = patientId
    ) {
        if (patientId.isBlank()) return
        val phoneKey = ChatPolicyUtils.normalizePhoneKey(patientPhone.ifBlank { patientId })
        _optimisticUnreadOverrideByPhone.update { it + (phoneKey to 1L) }
        if (!_sessionReady.value || auth.currentUser == null) return
        viewModelScope.launch {
            repository.markAsUnreadForPharmacist(patientId)
        }
    }

    fun setConversationStatus(
        patientId: String,
        status: String,
        mergedIds: List<String> = listOf(patientId),
        onComplete: (Boolean) -> Unit = {}
    ) {
        val targets = (listOf(patientId) + mergedIds).map { it.trim() }.filter { it.isNotBlank() }.distinct()
        viewModelScope.launch {
            var allOk = true
            for (targetId in targets) {
                val res = repository.setConversationStatus(targetId, status)
                if (res.isFailure) allOk = false
            }
            onComplete(allOk)
        }
    }

    fun loadOlderMessages() {
        val patientId = _activeConversationPatientId.value ?: return
        if (_isLoadingOlder.value || !_sessionReady.value) return
        val currentEarliest = (_olderMessages.value + activeLiveMessages.value)
            .mapNotNull { it.createdAt }
            .minByOrNull { it.seconds * 1000L + it.nanoseconds / 1_000_000L }
            ?: return

        viewModelScope.launch {
            _isLoadingOlder.value = true
            val result = repository.loadOlderMessages(
                patientId = patientId,
                beforeTimestamp = currentEarliest,
                limitCount = ChatLimits.PAGE_SIZE
            )
            result.onSuccess { fetched ->
                val existingIds = (_olderMessages.value + activeLiveMessages.value).map { it.id }.toSet()
                val uniqueNew = fetched.filter { it.id !in existingIds }
                _olderMessages.update { prev -> (uniqueNew + prev).sortedBy { it.createdAt ?: Timestamp(0, 0) } }
                _hasMoreOlder.value = fetched.size >= ChatLimits.PAGE_SIZE
            }.onFailure { err ->
                _threadError.value = err.localizedMessage
            }
            _isLoadingOlder.value = false
        }
    }

    fun sendTextMessage(
        patientId: String,
        patientName: String,
        patientPhone: String,
        senderRole: String,
        rawText: String,
        rateLimitErrorMessage: String,
        replyTo: ChatReplyReference? = null
    ): Boolean {
        val validText = ChatPolicyUtils.validateTextMessage(rawText) ?: return false
        if (!rateLimiter.tryAcquire()) {
            _chatNoticeMessage.value = rateLimitErrorMessage
            return false
        }
        val uid = auth.currentUser?.uid ?: "pending_anon"
        val staffActor = if (senderRole == ChatSenderRole.PHARMACIST) _activeStaffActor.value else null
        val cleanPhone = BookingDateTimeUtils.normalizeWesternDigits(patientPhone.trim())
        val pending = PendingChatMessage(
            clientMessageId = UUID.randomUUID().toString(),
            patientId = patientId,
            patientName = patientName.trim().ifBlank { "Patient" },
            patientPhone = cleanPhone,
            senderId = uid,
            senderRole = senderRole,
            type = ChatMessageType.TEXT,
            text = validText,
            replyToMessageId = replyTo?.messageId,
            replyToSenderRole = replyTo?.senderRole,
            replyToSenderName = replyTo?.senderName,
            replyToText = replyTo?.previewText,
            replyToType = replyTo?.type,
            status = ChatMessageStatus.SENDING,
            createdAtMillis = System.currentTimeMillis(),
            repliedBy = staffActor?.first,
            repliedByName = staffActor?.second
        )
        enqueuePending(pending)
        if (isOnline.value && _sessionReady.value) {
            dispatchPendingItem(pending)
        }
        return true
    }

    fun sendMediaMessage(
        patientId: String,
        patientName: String,
        patientPhone: String,
        senderRole: String,
        type: String,
        localFilePath: String,
        mimeType: String,
        caption: String? = null,
        mediaDurationSec: Int? = null,
        mediaName: String? = null,
        mediaSize: Long? = null,
        waveform: List<Int>? = null,
        previewLabel: String,
        rateLimitErrorMessage: String,
        replyTo: ChatReplyReference? = null,
        thumbnailBase64: String? = null
    ): Boolean {
        val isAttachment = type == ChatMessageType.IMAGE || type == ChatMessageType.FILE
        if (!isAttachment && !rateLimiter.tryAcquire()) {
            _chatNoticeMessage.value = rateLimitErrorMessage
            return false
        } else if (isAttachment) {
            // Allow user-selected attachments through even right after another message, while keeping token state warm
            rateLimiter.tryAcquire()
        }

        if (_activeConversationPatientId.value.isNullOrBlank() && patientId.isNotBlank()) {
            _activeConversationPatientId.value = patientId
            _activeConversationMergedIds.value = listOf(patientId)
        }

        val uid = auth.currentUser?.uid ?: "pending_anon"
        val cleanPhone = BookingDateTimeUtils.normalizeWesternDigits(patientPhone.trim())
        val localFile = runCatching { File(localFilePath) }.getOrNull()
        val localLen = runCatching { localFile?.length() ?: 0L }.getOrDefault(0L)
        val fileMissingOrEmpty = isAttachment && (localFile == null || !localFile.exists() || localLen <= 0L)
        val fileTooLarge = isAttachment && localLen > ChatLimits.MAX_FILE_BYTES
        val startOfflineFailed = isAttachment && !isOnline.value

        val initialFailureReason: String? = when {
            fileTooLarge -> CHAT_ERR_FILE_TOO_LARGE
            fileMissingOrEmpty -> CHAT_ERR_STORAGE_REJECTED
            startOfflineFailed -> CHAT_ERR_NETWORK_TEMPORARY
            else -> null
        }

        val normalizedMime = if (type == ChatMessageType.IMAGE) "image/jpeg" else mimeType
        val staffActor = if (senderRole == ChatSenderRole.PHARMACIST) _activeStaffActor.value else null
        val pending = PendingChatMessage(
            clientMessageId = UUID.randomUUID().toString(),
            patientId = patientId,
            patientName = patientName.trim().ifBlank { "Patient" },
            patientPhone = cleanPhone,
            senderId = uid,
            senderRole = senderRole,
            type = type,
            caption = caption?.trim()?.take(ChatLimits.MAX_MESSAGE_LENGTH)?.takeIf { it.isNotEmpty() },
            localFilePath = localFilePath,
            mimeType = normalizedMime,
            mediaDurationSec = mediaDurationSec,
            mediaName = mediaName ?: localFile?.name,
            mediaSize = (mediaSize?.takeIf { it > 0L } ?: localLen).takeIf { it > 0L },
            waveform = waveform,
            thumbnailBase64 = thumbnailBase64?.takeIf { it.isNotBlank() },
            replyToMessageId = replyTo?.messageId,
            replyToSenderRole = replyTo?.senderRole,
            replyToSenderName = replyTo?.senderName,
            replyToText = replyTo?.previewText,
            replyToType = replyTo?.type,
            status = if (initialFailureReason != null) ChatMessageStatus.FAILED else ChatMessageStatus.SENDING,
            createdAtMillis = System.currentTimeMillis(),
            uploadProgress = if (initialFailureReason != null) 0f else 0.04f,
            errorReason = initialFailureReason,
            repliedBy = staffActor?.first,
            repliedByName = staffActor?.second
        )
        Log.d(
            "ChatPhotoSend",
            "[Step 3.2] Enqueuing pending $type bubble: id=${pending.clientMessageId}, patientId=$patientId, mime=${pending.mimeType}, size=${pending.mediaSize}, thumbLen=${pending.thumbnailBase64?.length ?: 0}, status=${pending.status}"
        )
        enqueuePending(pending)
        if (initialFailureReason != null) {
            Log.e("ChatPhotoSend", "[Step 3.ERR] Pending $type created in FAILED state: reason=$initialFailureReason")
            _chatNoticeMessage.value = initialFailureReason
        } else if (isAttachment || (isOnline.value && _sessionReady.value)) {
            dispatchPendingItem(pending, previewLabel)
        }
        return true
    }

    fun retryMessage(clientMessageId: String, previewLabel: String = "") {
        val item = _pendingQueue.value.firstOrNull { it.clientMessageId == clientMessageId } ?: return
        if (isNonRetryableChatError(item.errorReason)) return
        val activeUid = auth.currentUser?.uid ?: item.senderId
        val updated = item.copy(
            senderId = activeUid,
            status = ChatMessageStatus.SENDING,
            uploadProgress = if (item.type == ChatMessageType.TEXT) 0f else 0.04f,
            errorReason = null
        )
        updatePending(updated)
        dispatchPendingItem(updated, previewLabel)
    }

    fun flushPendingQueue() {
        val currentUid = auth.currentUser?.uid ?: return
        if (!_sessionReady.value) return
        val myPatientId = _currentPatientId.value
        val isPharmacist = _isPharmacistSession.value
        val candidates = _pendingQueue.value.filter { item ->
            val belongsToSession = (isPharmacist && item.senderRole == ChatSenderRole.PHARMACIST) ||
                (!isPharmacist && item.senderRole == ChatSenderRole.PATIENT && item.patientId == myPatientId)
            val isNonRetryableConfigFailure = item.status == ChatMessageStatus.FAILED && (
                isNonRetryableChatError(item.errorReason) ||
                    item.type == ChatMessageType.IMAGE ||
                    item.type == ChatMessageType.FILE
                )
            belongsToSession && !isNonRetryableConfigFailure
        }
        candidates.forEach { item ->
            val refreshed = if (item.senderId != currentUid) item.copy(senderId = currentUid) else item
            if (refreshed != item) updatePending(refreshed)
            dispatchPendingItem(refreshed)
        }
    }

    suspend fun resolveVoicePlaybackSource(
        context: Context,
        patientId: String,
        item: ChatDisplayItem
    ): Result<String> {
        val localPath = item.localFilePath?.takeIf { it.isNotBlank() }
        if (localPath != null && File(localPath).exists()) {
            return Result.success(localPath)
        }
        val chunks = item.chunkCount ?: 0
        if (chunks > 0) {
            return repository.loadVoiceAudioToCacheFile(
                context = context,
                patientId = patientId,
                messageId = item.id,
                expectedChunkCount = chunks,
                mimeType = item.mediaMimeType,
                fallbackPatientIds = _activeConversationMergedIds.value
            ).map { it.absolutePath }
        }
        val url = item.mediaUrl?.takeIf { it.isNotBlank() }
        if (url != null) {
            return Result.success(url)
        }
        return Result.failure(IllegalStateException("No audio source available"))
    }

    fun deleteMessageForEveryone(
        patientId: String,
        messageId: String,
        deletedPreviewLabel: String,
        onResult: (Boolean) -> Unit = {}
    ) {
        if (patientId.isBlank() || messageId.isBlank()) {
            onResult(false)
            return
        }
        val localPending = _pendingQueue.value.firstOrNull { it.clientMessageId == messageId }
        if (localPending != null) {
            removePending(messageId)
            localPending.localFilePath?.let { path ->
                viewModelScope.launch(Dispatchers.IO) {
                    try {
                        val f = File(path)
                        if (f.exists() && path.contains("chat_media")) {
                            f.delete()
                        }
                    } catch (_: Exception) {
                    }
                }
            }
            onResult(true)
            return
        }
        viewModelScope.launch {
            if (auth.currentUser == null || !_sessionReady.value) {
                val sessionPhone = if (_isPharmacistSession.value) {
                    PharmacyConfig.OWNER_PHONE
                } else {
                    _currentPatientId.value ?: patientId
                }
                val sessionRes = repository.ensureAnonymousSession(sessionPhone, "")
                if (sessionRes.isSuccess) {
                    _sessionReady.value = true
                    _sessionError.value = null
                } else {
                    onResult(false)
                    return@launch
                }
            }
            val result = repository.deleteMessageForEveryone(
                patientId = patientId,
                messageId = messageId,
                deletedPreviewLabel = deletedPreviewLabel,
                fallbackPatientIds = _activeConversationMergedIds.value
            )
            if (result.isSuccess) {
                _olderMessages.update { list ->
                    list.map { msg ->
                        if (msg.id == messageId) {
                            msg.copy(
                                deleted = true,
                                deletedAt = Timestamp.now(),
                                text = null,
                                caption = null,
                                mediaUrl = null,
                                mediaName = null,
                                mediaSize = null,
                                mediaMimeType = null,
                                mediaDuration = null,
                                chunkCount = null,
                                waveform = null,
                                thumbnailBase64 = null,
                                prescriptionId = null,
                                prescriptionStatus = null,
                                replyToMessageId = null,
                                replyToSenderRole = null,
                                replyToSenderName = null,
                                replyToText = null,
                                replyToType = null
                            )
                        } else msg
                    }
                }
            }
            onResult(result.isSuccess)
        }
    }

    fun deletePatientConversation(patientId: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            _isDeletingConversation.value = true
            val result = repository.deleteConversationWithMedia(patientId)
            if (result.isSuccess) {
                _pendingQueue.update { list -> list.filterNot { it.patientId == patientId } }
                persistPendingQueue()
                _olderMessages.value = emptyList()
                _hasMoreOlder.value = false
            }
            _isDeletingConversation.value = false
            onResult(result.isSuccess)
        }
    }

    private fun enqueuePending(item: PendingChatMessage) {
        _pendingQueue.update { list ->
            if (list.any { it.clientMessageId == item.clientMessageId }) list else list + item
        }
        persistPendingQueue()
    }

    private fun updatePending(item: PendingChatMessage) {
        _pendingQueue.update { list ->
            list.map { if (it.clientMessageId == item.clientMessageId) item else it }
        }
        persistPendingQueue()
    }

    private fun removePending(clientMessageId: String) {
        _pendingQueue.update { list -> list.filterNot { it.clientMessageId == clientMessageId } }
        persistPendingQueue()
    }

    private fun persistPendingQueue() {
        val snapshot = _pendingQueue.value
        viewModelScope.launch(Dispatchers.IO) {
            preferences.savePendingChatQueueJson(ChatPolicyUtils.encodePendingQueue(snapshot))
        }
    }

    private fun dispatchPendingItem(item: PendingChatMessage, previewLabelOverride: String = "") {
        synchronized(flushingIds) {
            if (!flushingIds.add(item.clientMessageId)) return
        }
        viewModelScope.launch {
            try {
                // Guarantee silent Firebase Anonymous Auth + /chatSessions/{uid} BEFORE writing
                if (auth.currentUser == null || !_sessionReady.value) {
                    val sessionPhone = if (item.senderRole == ChatSenderRole.PHARMACIST) {
                        PharmacyConfig.OWNER_PHONE
                    } else {
                        item.patientId
                    }
                    val sessionName = if (item.senderRole == ChatSenderRole.PHARMACIST) {
                        PharmacyConfig.PHARMACY_NAME_EN
                    } else {
                        item.patientName
                    }
                    val sessionRes = repository.ensureAnonymousSession(sessionPhone, sessionName)
                    if (sessionRes.isSuccess) {
                        _sessionReady.value = true
                        _sessionError.value = null
                    } else {
                        val err = sessionRes.exceptionOrNull()
                        val code = err?.let { extractFirestoreErrorCode(it) } ?: "unauthenticated"
                        Log.e("ChatVoiceSend", "Silent auth before send failed [code=$code]", err)
                        if (ChatMessageType.isVoice(item.type)) {
                            _chatNoticeMessage.value = "$CHAT_ERR_VOICE_PREFIX$code"
                        }
                        updatePending(
                            item.copy(
                                status = ChatMessageStatus.FAILED,
                                errorReason = code
                            )
                        )
                        return@launch
                    }
                }

                val activeUid = auth.currentUser?.uid
                if (activeUid.isNullOrBlank()) {
                    val code = "unauthenticated"
                    if (ChatMessageType.isVoice(item.type)) {
                        _chatNoticeMessage.value = "$CHAT_ERR_VOICE_PREFIX$code"
                    }
                    updatePending(
                        item.copy(
                            status = ChatMessageStatus.FAILED,
                            errorReason = code
                        )
                    )
                    return@launch
                }

                val effectiveItem = if (item.senderId != activeUid) item.copy(senderId = activeUid) else item
                val replyRef = effectiveItem.replyToMessageId
                    ?.takeIf { it.isNotBlank() }
                    ?.let { refId ->
                        ChatReplyReference(
                            messageId = refId,
                            senderRole = effectiveItem.replyToSenderRole.orEmpty().ifBlank { ChatSenderRole.PATIENT },
                            senderName = effectiveItem.replyToSenderName.orEmpty().ifBlank { "Patient" },
                            previewText = effectiveItem.replyToText.orEmpty().ifBlank { "..." },
                            type = effectiveItem.replyToType.orEmpty().ifBlank { ChatMessageType.TEXT }
                        )
                    }
                val result = when {
                    effectiveItem.type == ChatMessageType.TEXT -> {
                        repository.sendTextMessage(
                            patientId = effectiveItem.patientId,
                            patientName = effectiveItem.patientName,
                            patientPhone = effectiveItem.patientPhone,
                            senderId = effectiveItem.senderId,
                            senderRole = effectiveItem.senderRole,
                            text = effectiveItem.text.orEmpty(),
                            clientMessageId = effectiveItem.clientMessageId,
                            replyTo = replyRef,
                            repliedBy = effectiveItem.repliedBy,
                            repliedByName = effectiveItem.repliedByName
                        )
                    }
                    ChatMessageType.isVoice(effectiveItem.type) -> {
                        val file = effectiveItem.localFilePath?.let { File(it) }
                        if (file == null || !file.exists() || file.length() <= 0L) {
                            Result.failure(ChatVoiceSendException("file-missing", "Local voice recording file missing"))
                        } else {
                            val mime = effectiveItem.mimeType?.takeIf { it.isNotBlank() } ?: "audio/mp4"
                            val label = previewLabelOverride.ifBlank { "Voice note" }
                            repository.sendChunkedVoiceMessage(
                                patientId = effectiveItem.patientId,
                                patientName = effectiveItem.patientName,
                                patientPhone = effectiveItem.patientPhone,
                                senderRole = effectiveItem.senderRole,
                                file = file,
                                durationSec = (effectiveItem.mediaDurationSec ?: 1).coerceAtLeast(1),
                                mimeType = mime,
                                previewLabel = label,
                                waveform = effectiveItem.waveform,
                                clientMessageId = effectiveItem.clientMessageId,
                                replyTo = replyRef,
                                repliedBy = effectiveItem.repliedBy,
                                repliedByName = effectiveItem.repliedByName,
                                onProgress = { prog ->
                                    _pendingQueue.update { list ->
                                        list.map {
                                            if (it.clientMessageId == effectiveItem.clientMessageId) {
                                                it.copy(uploadProgress = prog)
                                            } else it
                                        }
                                    }
                                }
                            )
                        }
                    }
                    effectiveItem.type == ChatMessageType.IMAGE || effectiveItem.type == ChatMessageType.FILE -> {
                        val file = effectiveItem.localFilePath?.let { File(it) }
                        if (file == null || !file.exists() || file.length() <= 0L) {
                            Log.e(
                                "ChatPhotoSend",
                                "[Step 4.ERR] Local media file missing or empty: path=${effectiveItem.localFilePath}"
                            )
                            Result.failure(IllegalStateException("Local media file missing or empty"))
                        } else {
                            val mime = if (effectiveItem.type == ChatMessageType.IMAGE) {
                                "image/jpeg"
                            } else {
                                effectiveItem.mimeType ?: "application/octet-stream"
                            }
                            Log.d(
                                "ChatPhotoSend",
                                "[Step 4.1] Starting Supabase upload: type=${effectiveItem.type}, id=${effectiveItem.clientMessageId}, file=${file.name}, size=${file.length()}, mime=$mime"
                            )
                            val uploadRes = repository.uploadMediaFile(
                                patientId = effectiveItem.patientId,
                                file = file,
                                mimeType = mime,
                                mediaType = effectiveItem.type,
                                originalFileName = effectiveItem.mediaName ?: file.name,
                                onProgress = { prog ->
                                    _pendingQueue.update { list ->
                                        list.map {
                                            if (it.clientMessageId == effectiveItem.clientMessageId) {
                                                it.copy(uploadProgress = prog)
                                            } else it
                                        }
                                    }
                                }
                            )
                            uploadRes.fold(
                                onSuccess = { url ->
                                    Log.d(
                                        "ChatPhotoSend",
                                        "[Step 4.2] Supabase upload succeeded for id=${effectiveItem.clientMessageId}: url=$url. Writing Firestore message..."
                                    )
                                    val label = previewLabelOverride.ifBlank {
                                        when (effectiveItem.type) {
                                            ChatMessageType.IMAGE -> "Photo"
                                            else -> effectiveItem.mediaName ?: "File"
                                        }
                                    }
                                    repository.sendMediaMessage(
                                        patientId = effectiveItem.patientId,
                                        patientName = effectiveItem.patientName,
                                        patientPhone = effectiveItem.patientPhone,
                                        senderId = effectiveItem.senderId,
                                        senderRole = effectiveItem.senderRole,
                                        type = effectiveItem.type,
                                        mediaUrl = url,
                                        caption = effectiveItem.caption,
                                        mediaDurationSec = effectiveItem.mediaDurationSec,
                                        mediaName = effectiveItem.mediaName ?: file.name,
                                        mediaSize = effectiveItem.mediaSize ?: file.length(),
                                        mediaMimeType = mime,
                                        thumbnailBase64 = effectiveItem.thumbnailBase64,
                                        previewLabel = label,
                                        clientMessageId = effectiveItem.clientMessageId,
                                        replyTo = replyRef,
                                        repliedBy = effectiveItem.repliedBy,
                                        repliedByName = effectiveItem.repliedByName
                                    )
                                },
                                onFailure = { err ->
                                    Log.e(
                                        "ChatPhotoSend",
                                        "[Step 4.ERR] Supabase upload failed for id=${effectiveItem.clientMessageId}: ${err.message}",
                                        err
                                    )
                                    Result.failure(err)
                                }
                            )
                        }
                    }
                    else -> Result.failure(IllegalArgumentException("Unknown message type"))
                }

                if (result.isSuccess) {
                    Log.d(
                        "ChatPhotoSend",
                        "[Step 4.3] Message send completed for id=${effectiveItem.clientMessageId} (type=${effectiveItem.type})"
                    )
                    updatePending(
                        effectiveItem.copy(
                            status = ChatMessageStatus.SENT,
                            uploadProgress = 1f,
                            errorReason = null
                        )
                    )
                    delay(1200L)
                    removePending(effectiveItem.clientMessageId)
                } else {
                    val failure = result.exceptionOrNull()
                    Log.e(
                        "ChatPhotoSend",
                        "[Step 4.ERR] Message send failed for id=${effectiveItem.clientMessageId} (type=${effectiveItem.type}): ${failure?.message}",
                        failure
                    )
                    val err = when (failure) {
                        is ChatVoiceSendException -> {
                            _chatNoticeMessage.value = "$CHAT_ERR_VOICE_PREFIX${failure.errorCode}"
                            failure.errorCode
                        }
                        is ChatFileTooLargeException -> {
                            _chatNoticeMessage.value = CHAT_ERR_FILE_TOO_LARGE
                            CHAT_ERR_FILE_TOO_LARGE
                        }
                        is ChatStorageNotProvisionedException -> {
                            _chatNoticeMessage.value = CHAT_ERR_STORAGE_NOT_ENABLED
                            CHAT_ERR_STORAGE_NOT_ENABLED
                        }
                        is ChatStoragePermissionDeniedException -> {
                            _chatNoticeMessage.value = CHAT_ERR_STORAGE_PERMISSION
                            CHAT_ERR_STORAGE_PERMISSION
                        }
                        is ChatStorageClientRejectedException -> {
                            _chatNoticeMessage.value = CHAT_ERR_STORAGE_REJECTED
                            CHAT_ERR_STORAGE_REJECTED
                        }
                        is ChatStorageTemporaryException -> {
                            _chatNoticeMessage.value = CHAT_ERR_NETWORK_TEMPORARY
                            CHAT_ERR_NETWORK_TEMPORARY
                        }
                        else -> {
                            val code = failure?.let { extractFirestoreErrorCode(it) } ?: "unknown"
                            if (ChatMessageType.isVoice(effectiveItem.type)) {
                                Log.e("ChatVoiceSend", "Voice send failed [code=$code]", failure)
                                _chatNoticeMessage.value = "$CHAT_ERR_VOICE_PREFIX$code"
                                code
                            } else if (effectiveItem.type == ChatMessageType.IMAGE || effectiveItem.type == ChatMessageType.FILE) {
                                _chatNoticeMessage.value = CHAT_ERR_NETWORK_TEMPORARY
                                CHAT_ERR_NETWORK_TEMPORARY
                            } else {
                                failure?.localizedMessage ?: "Send failed"
                            }
                        }
                    }
                    updatePending(effectiveItem.copy(status = ChatMessageStatus.FAILED, errorReason = err))
                }
            } finally {
                synchronized(flushingIds) {
                    flushingIds.remove(item.clientMessageId)
                }
            }
        }
    }

    fun updateChatWallpaperPreset(accountKey: String, wallpaperId: String) {
        val cleanKey = accountKey.trim().ifBlank { "default" }
        val current = chatAppearanceByUser.value[cleanKey] ?: ChatAppearancePref()
        viewModelScope.launch {
            preferences.saveChatAppearance(
                accountKey = cleanKey,
                appearance = current.copy(wallpaperId = wallpaperId)
            )
        }
    }

    fun updateChatCustomWallpaper(accountKey: String, filePath: String) {
        val cleanKey = accountKey.trim().ifBlank { "default" }
        val current = chatAppearanceByUser.value[cleanKey] ?: ChatAppearancePref()
        viewModelScope.launch {
            preferences.saveChatAppearance(
                accountKey = cleanKey,
                appearance = current.copy(
                    wallpaperId = ChatAppearancePref.CUSTOM_WALLPAPER_ID,
                    customWallpaperPath = filePath
                )
            )
        }
    }

    fun updateChatBubbleTheme(accountKey: String, bubbleThemeId: String) {
        val cleanKey = accountKey.trim().ifBlank { "default" }
        val current = chatAppearanceByUser.value[cleanKey] ?: ChatAppearancePref()
        viewModelScope.launch {
            preferences.saveChatAppearance(
                accountKey = cleanKey,
                appearance = current.copy(bubbleThemeId = bubbleThemeId)
            )
        }
    }

    private data class Penta<A, B, C, D, E>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val fifth: E
    )
}
