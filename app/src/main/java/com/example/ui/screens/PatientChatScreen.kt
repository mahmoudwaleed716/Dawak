package com.example.ui.screens

import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.chat.ChatDisplayItem
import com.example.data.chat.ChatMessageType
import com.example.data.chat.ChatPolicyUtils
import com.example.data.chat.ChatReplyReference
import com.example.data.chat.ChatSenderRole
import com.example.data.local.UserEntity
import com.example.data.preferences.ChatAppearancePref
import com.example.i18n.Strings
import com.example.ui.chat.ChatThreadUiState
import com.example.ui.components.ChatBubbleTheme
import com.example.ui.components.ChatComposerBar
import com.example.ui.components.ChatDateSeparator
import com.example.ui.components.ChatDeleteMessageConfirmDialog
import com.example.ui.components.ChatMessageActionSheet
import com.example.ui.components.ChatMessageBubble
import com.example.ui.components.ChatPersonalizationBottomSheet
import com.example.ui.components.ChatScrollToBottomFab
import com.example.ui.components.ChatWallpaperBackground
import com.example.ui.components.DawakIconLogo
import com.example.ui.components.Icon3DBadge
import com.example.ui.components.LocalChatBubbleTheme
import com.example.ui.components.RoyalGlassCard
import com.example.ui.components.RoyalGradientButton
import com.example.ui.components.rememberChatMediaSession
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.Healthcare3DPalette
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Patient chat with the pharmacist.
 * Shares the exact same slim 56dp solid header, calm chat background, grouped message bubbles,
 * real Canvas voice waveform, scroll-to-bottom FAB, and floating pill composer as the pharmacist side.
 * GLOBAL CHAT RULE: ZERO call buttons and ZERO tel: links anywhere in this screen.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PatientChatScreen(
    currentUser: UserEntity?,
    patientId: String?,
    contactNameOverride: String = "",
    contactPhoneOverride: String = "",
    isSessionReady: Boolean,
    isConnectingSession: Boolean,
    sessionError: String?,
    threadState: ChatThreadUiState,
    isOnline: Boolean,
    isDeleting: Boolean,
    strings: Strings,
    onBack: () -> Unit,
    onOpenLogin: () -> Unit,
    onOpenEmergency: () -> Unit,
    onRetrySession: () -> Unit,
    onSaveInlineContactInfo: (name: String, phone: String) -> Unit = { _, _ -> },
    onOpenThread: (String) -> Unit,
    onCloseThread: () -> Unit,
    onMarkRead: (String) -> Unit,
    onLoadOlder: () -> Unit,
    onSendText: (
        patientId: String,
        patientName: String,
        patientPhone: String,
        text: String,
        replyTo: ChatReplyReference?
    ) -> Boolean,
    onSendMedia: (
        patientId: String,
        patientName: String,
        patientPhone: String,
        type: String,
        localFilePath: String,
        mimeType: String,
        caption: String?,
        mediaDurationSec: Int?,
        mediaName: String?,
        mediaSize: Long?,
        waveform: List<Int>?,
        previewLabel: String,
        replyTo: ChatReplyReference?,
        thumbnailBase64: String?
    ) -> Boolean = { _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> false },
    onRetryMessage: (String) -> Unit,
    onDeleteMessage: (
        patientId: String,
        messageId: String,
        deletedLabel: String,
        onResult: (Boolean) -> Unit
    ) -> Unit = { _, _, _, cb -> cb(false) },
    onDeleteConversation: (String) -> Unit,
    onResolveVoiceSource: suspend (patientId: String, item: ChatDisplayItem) -> Result<String> = { _, item ->
        val fallback = item.localFilePath?.takeIf { it.isNotBlank() } ?: item.mediaUrl?.takeIf { it.isNotBlank() }
        if (fallback != null) Result.success(fallback) else Result.failure(IllegalStateException("No audio source"))
    },
    chatAppearance: ChatAppearancePref = ChatAppearancePref(),
    appearanceAccountKey: String = "default",
    onSelectWallpaperPreset: (String) -> Unit = {},
    onSelectCustomWallpaper: (String) -> Unit = {},
    onSelectBubbleTheme: (String) -> Unit = {},
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val isDark = LocalIsDarkTheme.current
    val scope = rememberCoroutineScope()

    var inputText by remember { mutableStateOf("") }
    var showEmergencyBanner by remember { mutableStateOf(true) }
    var dismissedContactBanner by remember(currentUser?.id) { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }
    var showPersonalizeSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var replyTarget by remember(patientId) { mutableStateOf<ChatReplyReference?>(null) }
    var actionSheetMessage by remember { mutableStateOf<ChatDisplayItem?>(null) }
    var pendingDeleteMessage by remember { mutableStateOf<ChatDisplayItem?>(null) }
    var highlightedMessageId by remember { mutableStateOf<String?>(null) }
    var highlightJob by remember { mutableStateOf<Job?>(null) }

    val listState = rememberLazyListState()
    val resolvedPatientName = remember(currentUser?.name, contactNameOverride) {
        contactNameOverride.trim().ifBlank { currentUser?.name?.trim().orEmpty() }
    }
    val resolvedPatientPhone = remember(currentUser?.identifier, contactPhoneOverride) {
        val candidate = contactPhoneOverride.trim().ifBlank { currentUser?.identifier?.trim().orEmpty() }
        ChatPolicyUtils.normalizeDigitsToWestern(candidate)
    }
    val effectivePatientId = remember(patientId, resolvedPatientPhone, currentUser?.id) {
        patientId?.takeIf { it.isNotBlank() }
            ?: resolvedPatientPhone.takeIf { ChatPolicyUtils.hasValidPhone(it) }?.let {
                ChatPolicyUtils.patientConversationId(it)
            }
            ?: currentUser?.id?.takeIf { it > 0L }?.let { "user_$it" }
    }
    val isMissingName = currentUser != null && resolvedPatientName.isBlank()
    val isMissingPhone = currentUser != null && !ChatPolicyUtils.hasValidPhone(resolvedPatientPhone)
    val showMissingContactBanner = currentUser != null && (isMissingName || isMissingPhone) && !dismissedContactBanner

    var inlineNameInput by remember(currentUser?.id, resolvedPatientName) {
        mutableStateOf(resolvedPatientName)
    }
    var inlinePhoneInput by remember(currentUser?.id, resolvedPatientPhone) {
        mutableStateOf(if (ChatPolicyUtils.hasValidPhone(resolvedPatientPhone)) resolvedPatientPhone else "")
    }

    // Clear reply bar if the target message was just deleted
    LaunchedEffect(threadState.messages, replyTarget?.messageId) {
        val targetId = replyTarget?.messageId ?: return@LaunchedEffect
        val targetMsg = threadState.messages.firstOrNull { it.id == targetId }
        if (targetMsg?.isDeleted == true) {
            replyTarget = null
        }
    }

    fun selectReplyTarget(item: ChatDisplayItem) {
        if (item.isDeleted) return
        val storedSenderName = if (item.senderRole == ChatSenderRole.PATIENT) {
            resolvedPatientName.ifBlank { "Patient" }
        } else {
            strings.pharmacyName
        }
        replyTarget = ChatPolicyUtils.buildReplyReference(
            item = item,
            senderName = storedSenderName,
            voiceLabel = strings.chatVoicePreviewLabel,
            photoLabel = strings.chatPhotoPreviewLabel,
            fileLabel = strings.chatFilePreviewLabel,
            prescriptionLabel = strings.rxCardTitle
        )
    }

    fun scrollToAndHighlightMessage(targetMessageId: String) {
        val idx = threadState.messages.indexOfFirst { it.id == targetMessageId }
        if (idx < 0) {
            onShowMessage(strings.chatOriginalMessageNotFoundToast)
            return
        }
        val lazyIndex = idx + if (threadState.hasMoreOlder) 1 else 0
        highlightJob?.cancel()
        highlightJob = scope.launch {
            listState.animateScrollToItem(lazyIndex)
            highlightedMessageId = null
            delay(40)
            highlightedMessageId = targetMessageId
            delay(1500)
            if (highlightedMessageId == targetMessageId) {
                highlightedMessageId = null
            }
        }
    }

    val mediaSession = rememberChatMediaSession(
        strings = strings,
        enabled = currentUser != null && effectivePatientId != null && !isDeleting,
        unavailableReason = strings.chatAttachUnavailableMessage,
        onSendImage = { photo, caption ->
            val pid = effectivePatientId
            Log.d(
                "ChatPhotoSend",
                "[Step 3.1] PatientChatScreen.onSendImage: pid=$pid, currentUser=${currentUser != null}, file=${photo.file.name}, size=${photo.sizeBytes}"
            )
            if (currentUser != null && pid != null) {
                val sent = onSendMedia(
                    pid,
                    resolvedPatientName.ifBlank { "Patient" },
                    resolvedPatientPhone,
                    ChatMessageType.IMAGE,
                    photo.file.absolutePath,
                    "image/jpeg",
                    caption,
                    null,
                    photo.file.name,
                    photo.sizeBytes,
                    null,
                    strings.chatPhotoPreviewLabel,
                    replyTarget,
                    photo.thumbnailBase64.takeIf { it.isNotBlank() }
                )
                if (sent) {
                    replyTarget = null
                } else {
                    Log.e("ChatPhotoSend", "[Step 3.ERR] PatientChatScreen.onSendMedia returned false")
                }
            } else {
                Log.e("ChatPhotoSend", "[Step 3.ERR] Cannot send photo: currentUser=${currentUser != null}, effectivePatientId=$pid")
                onShowMessage(strings.chatAttachUnavailableMessage)
            }
        },
        onSendVoice = { file, durationSec, mimeType, waveform ->
            val pid = effectivePatientId
            if (currentUser != null && pid != null) {
                val sent = onSendMedia(
                    pid,
                    resolvedPatientName.ifBlank { "Patient" },
                    resolvedPatientPhone,
                    ChatMessageType.VOICE,
                    file.absolutePath,
                    mimeType,
                    null,
                    durationSec,
                    file.name,
                    file.length(),
                    waveform,
                    strings.chatVoicePreviewLabel,
                    replyTarget,
                    null
                )
                if (sent) replyTarget = null
            }
        },
        onSendFile = { picked ->
            val pid = effectivePatientId
            if (currentUser != null && pid != null) {
                val sent = onSendMedia(
                    pid,
                    resolvedPatientName.ifBlank { "Patient" },
                    resolvedPatientPhone,
                    ChatMessageType.FILE,
                    picked.file.absolutePath,
                    picked.mimeType,
                    null,
                    null,
                    picked.displayName,
                    picked.sizeBytes,
                    null,
                    picked.displayName,
                    replyTarget,
                    null
                )
                if (sent) replyTarget = null
            }
        },
        onResolveVoiceSource = { item ->
            val pid = effectivePatientId
            if (pid != null) {
                onResolveVoiceSource(pid, item)
            } else {
                Result.failure(IllegalStateException("Missing conversation ID"))
            }
        },
        onShowMessage = onShowMessage
    )

    // Open thread immediately and mark pharmacist messages read once logged in
    LaunchedEffect(effectivePatientId, isSessionReady) {
        if (effectivePatientId != null) {
            onOpenThread(effectivePatientId)
            if (isSessionReady) {
                onMarkRead(effectivePatientId)
            }
        }
    }

    // Keep pharmacist replies marked read while patient has the screen open
    LaunchedEffect(effectivePatientId, isSessionReady, threadState.messages.size) {
        if (effectivePatientId != null && isSessionReady && threadState.messages.isNotEmpty()) {
            onMarkRead(effectivePatientId)
        }
    }

    DisposableEffect(Unit) {
        onDispose { onCloseThread() }
    }

    // Smart auto-scroll + floating scroll-to-bottom button with unread counter
    val isAtBottom by remember {
        derivedStateOf {
            val total = listState.layoutInfo.totalItemsCount
            if (total == 0) true
            else {
                val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
                lastVisible >= total - 2
            }
        }
    }
    var unseenBelowCount by remember { mutableIntStateOf(0) }
    var lastSeenMessageCount by remember(effectivePatientId) { mutableIntStateOf(0) }
    var didInitialScroll by remember(effectivePatientId) { mutableStateOf(false) }

    LaunchedEffect(isAtBottom) {
        if (isAtBottom) unseenBelowCount = 0
    }

    val lastMsgId = threadState.messages.lastOrNull()?.id
    val lastMsgRole = threadState.messages.lastOrNull()?.senderRole
    LaunchedEffect(lastMsgId, threadState.messages.size) {
        val count = threadState.messages.size
        if (count == 0) {
            lastSeenMessageCount = 0
            return@LaunchedEffect
        }
        val delta = (count - lastSeenMessageCount).coerceAtLeast(0)
        if (!didInitialScroll) {
            didInitialScroll = true
            listState.scrollToItem(count - 1)
            unseenBelowCount = 0
        } else if (isAtBottom || lastMsgRole == ChatSenderRole.PATIENT) {
            listState.animateScrollToItem(count - 1)
            unseenBelowCount = 0
        } else if (delta > 0) {
            unseenBelowCount += delta
        }
        lastSeenMessageCount = count
    }

    val headerBg = if (isDark) DawakDarkNavy else DawakWhite
    val headerDivider = if (isDark) DawakPrimaryBlue.copy(alpha = 0.28f) else DawakPrimaryBlue.copy(alpha = 0.12f)
    val iconTint = if (isDark) DawakWhite else DawakDarkNavy

    val activeBubbleTheme = remember(chatAppearance.bubbleThemeId) {
        ChatBubbleTheme.fromId(chatAppearance.bubbleThemeId)
    }

    CompositionLocalProvider(LocalChatBubbleTheme provides activeBubbleTheme) {
    Box(modifier = Modifier.fillMaxSize()) {
        ChatWallpaperBackground(appearance = chatAppearance)

        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                Surface(
                    color = headerBg,
                    shadowElevation = if (isDark) 0.dp else 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.statusBarsPadding()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("patient_chat_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = strings.searchBack,
                                    tint = iconTint
                                )
                            }

                            DawakIconLogo(
                                size = 36.dp,
                                cornerRadius = 11.dp
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 6.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = strings.pharmacyName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = dawakHeadingColor(isDark),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isConnectingSession && !isSessionReady) {
                                        strings.chatConnectingStatus
                                    } else {
                                        strings.chatPharmacistStatus
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 11.5.sp,
                                    color = if (isDark) DawakSkyBlue.copy(alpha = 0.85f) else dawakSecondaryTextColor(false),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (currentUser != null) {
                                Box {
                                    IconButton(
                                        onClick = { showMenu = true },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("patient_chat_menu_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.MoreVert,
                                            contentDescription = strings.chatMoreOptions,
                                            tint = iconTint
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showMenu,
                                        onDismissRequest = { showMenu = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = strings.chatWallpaperMenuAction,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Filled.Wallpaper,
                                                    contentDescription = null,
                                                    tint = activeBubbleTheme.resolve(isDark).accent
                                                )
                                            },
                                            onClick = {
                                                showMenu = false
                                                showPersonalizeSheet = true
                                            },
                                            modifier = Modifier.testTag("patient_chat_wallpaper_menu_item")
                                        )
                                        if (effectivePatientId != null) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = strings.chatDeleteConversationAction,
                                                        color = StatusError,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        Icons.Filled.DeleteOutline,
                                                        contentDescription = null,
                                                        tint = StatusError
                                                    )
                                                },
                                                onClick = {
                                                    showMenu = false
                                                    showDeleteConfirm = true
                                                },
                                                modifier = Modifier.testTag("patient_chat_delete_menu_item")
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        HorizontalDivider(thickness = 0.6.dp, color = headerDivider)
                    }
                }
            },
            bottomBar = {
                if (currentUser != null && effectivePatientId != null) {
                    val replyBarDisplay = replyTarget?.let { ref ->
                        val displaySender = if (ref.senderRole == ChatSenderRole.PATIENT) {
                            strings.chatYouLabel
                        } else {
                            strings.pharmacyName
                        }
                        ref.copy(senderName = displaySender)
                    }
                    ChatComposerBar(
                        text = inputText,
                        onTextChange = { inputText = it },
                        onSendText = {
                            val sent = onSendText(
                                effectivePatientId,
                                resolvedPatientName.ifBlank { "Patient" },
                                resolvedPatientPhone,
                                inputText,
                                replyTarget
                            )
                            if (sent) {
                                inputText = ""
                                replyTarget = null
                            }
                        },
                        onAttachClick = mediaSession.openAttachSheet,
                        strings = strings,
                        enabled = !isDeleting,
                        replyTo = replyBarDisplay,
                        onCancelReply = { replyTarget = null },
                        isRecordingVoice = mediaSession.isRecordingVoice,
                        isHoldRecording = mediaSession.isHoldRecording,
                        holdRecordingElapsedSec = mediaSession.holdRecordingElapsedSec,
                        holdWillCancel = mediaSession.holdWillCancel,
                        activeRecorderBarSlot = mediaSession.activeRecorderBarSlot,
                        voiceActionSlot = mediaSession.voiceActionSlot,
                        onMicClickFallback = {}
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when {
                    // 1. Login required (Dawak phone account — never Google)
                    currentUser == null || effectivePatientId == null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            RoyalGlassCard(
                                cornerRadius = 24.dp,
                                isHighlighted = true,
                                elevatedSurface = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chat_login_gate_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Icon3DBadge(
                                        icon = Icons.Filled.Lock,
                                        topColor = Healthcare3DPalette.MedicineTop,
                                        bottomColor = Healthcare3DPalette.MedicineBottom,
                                        size = 64.dp,
                                        iconSize = 30.dp,
                                        cornerRadius = 20.dp
                                    )
                                    Text(
                                        text = strings.chatLoginRequiredTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = dawakHeadingColor(isDark),
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = strings.chatLoginRequiredBody,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = dawakSecondaryTextColor(isDark),
                                        textAlign = TextAlign.Center
                                    )
                                    RoyalGradientButton(
                                        onClick = onOpenLogin,
                                        cornerRadius = 16.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("chat_login_gate_button")
                                    ) {
                                        Text(
                                            text = strings.login,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = DawakWhite
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 2. Main active chat thread (opens immediately with no consent dialog)
                    else -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Non-blocking one-time inline banner only if the account is missing a name or phone number
                            if (showMissingContactBanner) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isDark) DawakDarkNavy.copy(alpha = 0.96f) else DawakSkyBlue.copy(alpha = 0.55f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isDark) DawakBrightBlue.copy(alpha = 0.42f) else DawakPrimaryBlue.copy(alpha = 0.28f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                        .testTag("chat_missing_contact_banner")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PersonOutline,
                                                contentDescription = null,
                                                tint = DawakBrightBlue,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = strings.chatMissingInfoBannerTitle,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = dawakHeadingColor(isDark),
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = { dismissedContactBanner = true },
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .testTag("chat_missing_contact_dismiss_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Close,
                                                    contentDescription = strings.chatDismissNotice,
                                                    tint = dawakSecondaryTextColor(isDark),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }

                                        val fieldColors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = DawakBrightBlue,
                                            unfocusedBorderColor = if (isDark) DawakPrimaryBlue.copy(alpha = 0.5f) else DawakPrimaryBlue.copy(alpha = 0.35f),
                                            focusedContainerColor = if (isDark) DawakDarkNavy else DawakWhite,
                                            unfocusedContainerColor = if (isDark) DawakDarkNavy else DawakWhite,
                                            focusedTextColor = dawakHeadingColor(isDark),
                                            unfocusedTextColor = dawakHeadingColor(isDark)
                                        )

                                        if (isMissingName) {
                                            OutlinedTextField(
                                                value = inlineNameInput,
                                                onValueChange = { inlineNameInput = it },
                                                placeholder = { Text(strings.chatMissingInfoNamePlaceholder) },
                                                singleLine = true,
                                                shape = RoundedCornerShape(12.dp),
                                                colors = fieldColors,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("chat_missing_contact_name_input")
                                            )
                                        }

                                        if (isMissingPhone) {
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                OutlinedTextField(
                                                    value = inlinePhoneInput,
                                                    onValueChange = { inlinePhoneInput = ChatPolicyUtils.normalizeDigitsToWestern(it) },
                                                    placeholder = { Text(strings.chatMissingInfoPhonePlaceholder) },
                                                    singleLine = true,
                                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                                    shape = RoundedCornerShape(12.dp),
                                                    colors = fieldColors,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .testTag("chat_missing_contact_phone_input")
                                                )
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            Button(
                                                onClick = {
                                                    val finalName = if (isMissingName) inlineNameInput.trim() else resolvedPatientName
                                                    val finalPhone = if (isMissingPhone) {
                                                        ChatPolicyUtils.normalizeDigitsToWestern(inlinePhoneInput.trim())
                                                    } else {
                                                        resolvedPatientPhone
                                                    }
                                                    val nameOk = !isMissingName || finalName.isNotBlank()
                                                    val phoneOk = !isMissingPhone || ChatPolicyUtils.hasValidPhone(finalPhone)
                                                    if (!nameOk || !phoneOk) {
                                                        onShowMessage(strings.chatMissingInfoInvalidError)
                                                    } else {
                                                        onSaveInlineContactInfo(finalName, finalPhone)
                                                        dismissedContactBanner = true
                                                    }
                                                },
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = DawakBrightBlue,
                                                    contentColor = DawakWhite
                                                ),
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("chat_missing_contact_save_button")
                                            ) {
                                                Text(
                                                    text = strings.chatMissingInfoSaveAction,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            if (!isOnline) {
                                Surface(
                                    color = StatusWarning.copy(alpha = 0.18f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Filled.WifiOff,
                                            contentDescription = null,
                                            tint = StatusWarning,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = strings.chatOfflineQueuedNote,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = dawakHeadingColor(isDark)
                                        )
                                    }
                                }
                            } else if (!isSessionReady && !sessionError.isNullOrBlank()) {
                                Surface(
                                    color = StatusError.copy(alpha = 0.16f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = strings.chatSessionErrorNote,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = dawakHeadingColor(isDark),
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(
                                            onClick = onRetrySession,
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.Refresh,
                                                contentDescription = strings.retryAction,
                                                tint = DawakBrightBlue,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = strings.retryAction,
                                                color = DawakBrightBlue,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            // Dismissible top emergency + medical disclaimer notice
                            if (showEmergencyBanner) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isDark) DawakDarkNavy.copy(alpha = 0.94f) else DawakWhite.copy(alpha = 0.95f),
                                    shadowElevation = if (isDark) 0.dp else 1.dp,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isDark) DawakBrightBlue.copy(alpha = 0.30f) else DawakPrimaryBlue.copy(alpha = 0.18f)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                        .testTag("chat_emergency_notice_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.WarningAmber,
                                                contentDescription = null,
                                                tint = StatusWarning,
                                                modifier = Modifier
                                                    .padding(top = 2.dp)
                                                    .size(18.dp)
                                            )
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = strings.chatEmergencyNotice,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = dawakHeadingColor(isDark)
                                                )
                                                Text(
                                                    text = strings.chatMedicalDisclaimer,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = dawakSecondaryTextColor(isDark)
                                                )
                                            }
                                            IconButton(
                                                onClick = { showEmergencyBanner = false },
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .testTag("chat_dismiss_notice_button")
                                            ) {
                                                Icon(
                                                    Icons.Filled.Close,
                                                    contentDescription = strings.chatDismissNotice,
                                                    tint = dawakSecondaryTextColor(isDark),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = onOpenEmergency,
                                            border = BorderStroke(1.dp, StatusError.copy(alpha = 0.65f)),
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 40.dp)
                                                .testTag("chat_open_emergency_button")
                                        ) {
                                            Icon(
                                                Icons.Filled.LocalHospital,
                                                contentDescription = null,
                                                tint = StatusError,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = strings.chatOpenEmergencyAction,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = StatusError
                                            )
                                        }
                                    }
                                }
                            }

                            if (threadState.messages.isEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .padding(horizontal = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon3DBadge(
                                        icon = Icons.AutoMirrored.Filled.Chat,
                                        topColor = Healthcare3DPalette.MedicineTop,
                                        bottomColor = Healthcare3DPalette.MedicineBottom,
                                        size = 68.dp,
                                        iconSize = 32.dp,
                                        cornerRadius = 22.dp
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = strings.chatEmptyTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = dawakHeadingColor(isDark),
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = strings.chatEmptyBody,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = dawakSecondaryTextColor(isDark),
                                        textAlign = TextAlign.Center
                                    )
                                    Spacer(modifier = Modifier.height(18.dp))
                                    val suggestions = listOf(
                                        strings.chatSuggestionMedicine,
                                        strings.chatSuggestionSideEffects,
                                        strings.chatSuggestionAlternative
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        suggestions.forEachIndexed { idx, chipText ->
                                            SuggestionChip(
                                                onClick = { inputText = chipText },
                                                label = {
                                                    Text(
                                                        text = chipText,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                },
                                                colors = SuggestionChipDefaults.suggestionChipColors(
                                                    containerColor = if (isDark) DawakDarkNavy else DawakWhite,
                                                    labelColor = if (isDark) DawakSkyBlue else DawakPrimaryBlue
                                                ),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (isDark) DawakBrightBlue.copy(alpha = 0.45f) else DawakPrimaryBlue.copy(alpha = 0.3f)
                                                ),
                                                modifier = Modifier
                                                    .defaultMinSize(minHeight = 48.dp)
                                                    .testTag("chat_suggestion_chip_$idx")
                                            )
                                        }
                                    }
                                }
                            } else {
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    contentPadding = PaddingValues(top = 8.dp, bottom = 12.dp)
                                ) {
                                    if (threadState.hasMoreOlder) {
                                        item(key = "load_older_header") {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 6.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                if (threadState.isLoadingOlder) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(24.dp),
                                                        color = DawakBrightBlue,
                                                        strokeWidth = 2.dp
                                                    )
                                                } else {
                                                    TextButton(
                                                        onClick = onLoadOlder,
                                                        modifier = Modifier
                                                            .defaultMinSize(minHeight = 48.dp)
                                                            .testTag("chat_load_older_button")
                                                    ) {
                                                        Text(
                                                            text = strings.chatLoadOlder,
                                                            color = DawakBrightBlue,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    itemsIndexed(
                                        items = threadState.messages,
                                        key = { _, msg -> msg.id }
                                    ) { index, item ->
                                        val prev = threadState.messages.getOrNull(index - 1)
                                        val next = threadState.messages.getOrNull(index + 1)
                                        val itemDay = ChatPolicyUtils.dayBucketKey(item.createdAtMillis)
                                        val prevSameDay = prev != null && ChatPolicyUtils.dayBucketKey(prev.createdAtMillis) == itemDay
                                        val nextSameDay = next != null && ChatPolicyUtils.dayBucketKey(next.createdAtMillis) == itemDay
                                        val showDateSep = !prevSameDay
                                        val isFirstInGroup = !prevSameDay || prev?.senderRole != item.senderRole
                                        val isLastInGroup = !nextSameDay || next?.senderRole != item.senderRole

                                        if (showDateSep) {
                                            ChatDateSeparator(
                                                label = ChatPolicyUtils.formatDateSeparator(
                                                    messageMillis = item.createdAtMillis,
                                                    todayLabel = strings.chatToday,
                                                    yesterdayLabel = strings.chatYesterday
                                                )
                                            )
                                        }
                                        val bubbleItem = if (!item.replyToMessageId.isNullOrBlank()) {
                                            val displayReplySender = when (item.replyToSenderRole) {
                                                ChatSenderRole.PATIENT -> strings.chatYouLabel
                                                ChatSenderRole.PHARMACIST -> strings.pharmacyName
                                                else -> item.replyToSenderName
                                            }
                                            item.copy(replyToSenderName = displayReplySender)
                                        } else {
                                            item
                                        }
                                        ChatMessageBubble(
                                            item = bubbleItem,
                                            isOwnMessage = item.senderRole == ChatSenderRole.PATIENT,
                                            strings = strings,
                                            onRetry = onRetryMessage,
                                            isFirstInGroup = isFirstInGroup,
                                            isLastInGroup = isLastInGroup,
                                            isHighlighted = highlightedMessageId == item.id,
                                            onImageClick = mediaSession.openFullScreenImage,
                                            onReply = { selectReplyTarget(item) },
                                            onLongPress = { actionSheetMessage = item },
                                            onQuoteClick = { targetId -> scrollToAndHighlightMessage(targetId) },
                                            voicePlayerSlot = mediaSession.voicePlayerSlot,
                                            fileBubbleSlot = mediaSession.fileBubbleSlot
                                        )
                                    }
                                }
                            }
                        }

                        // Floating scroll-to-bottom button with unread counter
                        ChatScrollToBottomFab(
                            visible = !isAtBottom && threadState.messages.isNotEmpty(),
                            unreadCount = unseenBelowCount,
                            contentDescription = strings.chatScrollToBottomDesc,
                            onClick = {
                                unseenBelowCount = 0
                                if (threadState.messages.isNotEmpty()) {
                                    scope.launch {
                                        listState.animateScrollToItem(threadState.messages.lastIndex)
                                    }
                                }
                            },
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }

                if (isDeleting) {
                    Surface(
                        color = DawakDarkNavy.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = DawakWhite)
                        }
                    }
                }
            }
        }
    }
    }

    mediaSession.overlaysSlot()

    if (showPersonalizeSheet) {
        ChatPersonalizationBottomSheet(
            appearance = chatAppearance,
            accountKey = appearanceAccountKey,
            strings = strings,
            onSelectWallpaperPreset = onSelectWallpaperPreset,
            onSelectCustomWallpaper = onSelectCustomWallpaper,
            onSelectBubbleTheme = onSelectBubbleTheme,
            onDismiss = { showPersonalizeSheet = false }
        )
    }

    if (showDeleteConfirm && effectivePatientId != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(strings.chatDeleteConfirmTitle, fontWeight = FontWeight.Bold) },
            text = { Text(strings.chatDeleteConfirmBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteConversation(effectivePatientId)
                    },
                    modifier = Modifier.testTag("chat_confirm_delete_button")
                ) {
                    Text(strings.delete, color = StatusError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    actionSheetMessage?.let { selectedMsg ->
        val previewSnippet = ChatPolicyUtils.buildReplyReference(
            item = selectedMsg,
            senderName = "",
            voiceLabel = strings.chatVoicePreviewLabel,
            photoLabel = strings.chatPhotoPreviewLabel,
            fileLabel = strings.chatFilePreviewLabel,
            prescriptionLabel = strings.rxCardTitle
        ).previewText
        ChatMessageActionSheet(
            item = selectedMsg,
            isOwnMessage = selectedMsg.senderRole == ChatSenderRole.PATIENT,
            previewSnippet = previewSnippet,
            strings = strings,
            onReply = { selectReplyTarget(selectedMsg) },
            onDeleteForEveryone = { pendingDeleteMessage = selectedMsg },
            onDismiss = { actionSheetMessage = null }
        )
    }

    pendingDeleteMessage?.let { targetMsg ->
        if (effectivePatientId != null) {
            ChatDeleteMessageConfirmDialog(
                strings = strings,
                onConfirm = {
                    val msgId = targetMsg.id
                    pendingDeleteMessage = null
                    if (replyTarget?.messageId == msgId) {
                        replyTarget = null
                    }
                    onDeleteMessage(
                        effectivePatientId,
                        msgId,
                        strings.chatMessageDeletedPlaceholder
                    ) { success ->
                        onShowMessage(
                            if (success) strings.chatMessageDeletedToast else strings.chatDeleteMessageFailedToast
                        )
                    }
                },
                onDismiss = { pendingDeleteMessage = null }
            )
        }
    }
}
