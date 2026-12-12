package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.util.Log
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.MarkChatUnread
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.chat.ChatConversation
import com.example.data.chat.ChatConversationStatus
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
import com.example.ui.components.LocalChatBubbleTheme
import com.example.ui.components.rememberChatMediaSession
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Pharmacist-side conversation screen for replying to a specific patient.
 *
 * GLOBAL CHAT RULE:
 * - NO call button and NO tel: link anywhere in this screen.
 * - Slim 56dp header shows patient avatar, name, plain Western-digit LTR phone under name,
 *   and a single Copy number icon button (no large phone card below the header).
 */
@Composable
fun PharmacistChatScreen(
    patientId: String,
    mergedPatientIds: List<String> = listOf(patientId),
    initialConversation: ChatConversation?,
    patientUser: UserEntity? = null,
    threadState: ChatThreadUiState,
    isOnline: Boolean,
    strings: Strings,
    onBack: () -> Unit,
    onOpenThread: (patientId: String, mergedIds: List<String>) -> Unit,
    onCloseThread: () -> Unit,
    onMarkRead: (patientId: String, mergedIds: List<String>, patientPhone: String) -> Unit,
    onMarkUnread: (patientId: String, patientPhone: String) -> Unit = { _, _ -> },
    onLoadOlder: () -> Unit,
    onToggleResolved: (patientId: String, targetStatus: String, mergedIds: List<String>) -> Unit,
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
    ) -> Boolean,
    onRetryMessage: (String) -> Unit,
    onDeleteMessage: (
        patientId: String,
        messageId: String,
        deletedLabel: String,
        onResult: (Boolean) -> Unit
    ) -> Unit = { _, _, _, cb -> cb(false) },
    onResolveVoiceSource: suspend (patientId: String, item: ChatDisplayItem) -> Result<String> = { _, item ->
        val fallback = item.localFilePath?.takeIf { it.isNotBlank() } ?: item.mediaUrl?.takeIf { it.isNotBlank() }
        if (fallback != null) Result.success(fallback) else Result.failure(IllegalStateException("No audio source"))
    },
    chatAppearance: ChatAppearancePref = ChatAppearancePref(),
    appearanceAccountKey: String = "default",
    onSelectWallpaperPreset: (String) -> Unit = {},
    onSelectCustomWallpaper: (String) -> Unit = {},
    onSelectBubbleTheme: (String) -> Unit = {},
    onShowMessage: (String) -> Unit,
    canReply: Boolean = true
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var inputText by remember { mutableStateOf("") }
    var showMenu by remember { mutableStateOf(false) }
    var showPersonalizeSheet by remember { mutableStateOf(false) }
    var replyTarget by remember(patientId) { mutableStateOf<ChatReplyReference?>(null) }
    var actionSheetMessage by remember { mutableStateOf<ChatDisplayItem?>(null) }
    var pendingDeleteMessage by remember { mutableStateOf<ChatDisplayItem?>(null) }
    var highlightedMessageId by remember { mutableStateOf<String?>(null) }
    var highlightJob by remember { mutableStateOf<Job?>(null) }

    val activeConversation = threadState.conversation ?: initialConversation
    val patientName = initialConversation?.patientName?.takeIf { it.isNotBlank() }
        ?: activeConversation?.patientName?.ifBlank { "Patient" }
        ?: "Patient"
    val patientPhone = remember(initialConversation?.patientPhone, activeConversation?.patientPhone) {
        val raw = initialConversation?.patientPhone?.takeIf { it.isNotBlank() }
            ?: activeConversation?.patientPhone.orEmpty()
        ChatPolicyUtils.normalizeDigitsToWestern(raw)
    }
    val isResolved = (threadState.conversation?.status ?: initialConversation?.status) == ChatConversationStatus.RESOLVED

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
        val storedSenderName = if (item.senderRole == ChatSenderRole.PHARMACIST) {
            strings.pharmacyName
        } else {
            patientName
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
        enabled = true,
        unavailableReason = strings.chatAttachUnavailableMessage,
        onSendImage = { photo, caption ->
            Log.d(
                "ChatPhotoSend",
                "[Step 3.1] PharmacistChatScreen.onSendImage: patientId=$patientId, file=${photo.file.name}, size=${photo.sizeBytes}"
            )
            val sent = onSendMedia(
                patientId,
                patientName,
                patientPhone,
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
                Log.e("ChatPhotoSend", "[Step 3.ERR] PharmacistChatScreen.onSendMedia returned false")
            }
        },
        onSendVoice = { file, durationSec, mimeType, waveform ->
            val sent = onSendMedia(
                patientId,
                patientName,
                patientPhone,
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
        },
        onSendFile = { picked ->
            val sent = onSendMedia(
                patientId,
                patientName,
                patientPhone,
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
        },
        onResolveVoiceSource = { item ->
            onResolveVoiceSource(patientId, item)
        },
        onShowMessage = onShowMessage
    )

    LaunchedEffect(patientId, mergedPatientIds) {
        onOpenThread(patientId, mergedPatientIds)
        onMarkRead(patientId, mergedPatientIds, patientPhone)
    }

    LaunchedEffect(patientId, threadState.messages.size) {
        if (threadState.messages.isNotEmpty()) {
            onMarkRead(patientId, mergedPatientIds, patientPhone)
        }
    }

    DisposableEffect(Unit) {
        onDispose { onCloseThread() }
    }

    // Track scroll position for smart auto-scroll & floating scroll-to-bottom button with unread counter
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
    var lastSeenMessageCount by remember(patientId) { mutableIntStateOf(0) }
    var didInitialScroll by remember(patientId) { mutableStateOf(false) }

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
        } else if (isAtBottom || lastMsgRole == ChatSenderRole.PHARMACIST) {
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
                                    .testTag("pharmacist_chat_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = strings.searchBack,
                                    tint = iconTint
                                )
                            }

                            PatientChatAvatar(
                                patientName = patientName,
                                patientUser = patientUser,
                                patientPhone = patientPhone,
                                isHighlighted = !isResolved,
                                size = 38.dp
                            )

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 6.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = patientName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = dawakHeadingColor(isDark),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (patientPhone.isNotBlank()) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        SelectionContainer {
                                            Text(
                                                text = patientPhone,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 12.sp,
                                                color = if (isDark) DawakSkyBlue.copy(alpha = 0.85f) else dawakSecondaryTextColor(false),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.testTag("pharmacist_patient_phone_text")
                                            )
                                        }
                                    }
                                }
                            }

                            // Single Copy number icon button (NO call button, NO tel:)
                            if (patientPhone.isNotBlank()) {
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(
                                            ClipData.newPlainText(strings.chatPatientPhoneLabel, patientPhone)
                                        )
                                        onShowMessage(strings.chatNumberCopiedToast)
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("pharmacist_copy_phone_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = strings.chatCopyNumberAction,
                                        tint = if (isDark) DawakSkyBlue else DawakPrimaryBlue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Box {
                                IconButton(
                                    onClick = { showMenu = true },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("pharmacist_chat_menu_button")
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
                                                imageVector = Icons.Filled.Wallpaper,
                                                contentDescription = null,
                                                tint = activeBubbleTheme.resolve(isDark).accent
                                            )
                                        },
                                        onClick = {
                                            showMenu = false
                                            showPersonalizeSheet = true
                                        },
                                        modifier = Modifier.testTag("pharmacist_chat_wallpaper_menu_item")
                                    )
                                    if (canReply) {
                                        val targetStatus = if (isResolved) {
                                            ChatConversationStatus.OPEN
                                        } else {
                                            ChatConversationStatus.RESOLVED
                                        }
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = if (isResolved) strings.chatReopenAction else strings.chatMarkResolvedAction,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = if (isResolved) Icons.Filled.Replay else Icons.Filled.CheckCircle,
                                                    contentDescription = null,
                                                    tint = if (isResolved) DawakBrightBlue else StatusSuccess
                                                )
                                            },
                                            onClick = {
                                                showMenu = false
                                                onToggleResolved(patientId, targetStatus, mergedPatientIds)
                                                onShowMessage(
                                                    if (isResolved) strings.chatReopenedToast else strings.chatResolvedToast
                                                )
                                            },
                                            modifier = Modifier.testTag("pharmacist_toggle_resolved_menu_item")
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = strings.chatMarkUnreadAction,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Filled.MarkChatUnread,
                                                    contentDescription = null,
                                                    tint = DawakBrightBlue
                                                )
                                            },
                                            onClick = {
                                                showMenu = false
                                                onMarkUnread(patientId, patientPhone)
                                                onShowMessage(strings.chatMarkedUnreadToast)
                                                onBack()
                                            },
                                            modifier = Modifier.testTag("pharmacist_mark_unread_menu_item")
                                        )
                                    }
                                }
                            }
                        }
                        HorizontalDivider(thickness = 0.6.dp, color = headerDivider)
                    }
                }
            },
            bottomBar = {
                if (canReply) {
                    val replyBarDisplay = replyTarget?.let { ref ->
                        val displaySender = if (ref.senderRole == ChatSenderRole.PHARMACIST) {
                            strings.chatYouLabel
                        } else {
                            patientName
                        }
                        ref.copy(senderName = displaySender)
                    }
                    ChatComposerBar(
                        text = inputText,
                        onTextChange = { inputText = it },
                        onSendText = {
                            val sent = onSendText(patientId, patientName, patientPhone, inputText, replyTarget)
                            if (sent) {
                                inputText = ""
                                replyTarget = null
                            }
                        },
                        onAttachClick = mediaSession.openAttachSheet,
                        strings = strings,
                        enabled = true,
                        replyTo = replyBarDisplay,
                        onCancelReply = { replyTarget = null },
                        isRecordingVoice = mediaSession.isRecordingVoice,
                        isHoldRecording = mediaSession.isHoldRecording,
                        holdRecordingElapsedSec = mediaSession.holdRecordingElapsedSec,
                        holdWillCancel = mediaSession.holdWillCancel,
                        activeRecorderBarSlot = mediaSession.activeRecorderBarSlot,
                        voiceActionSlot = mediaSession.voiceActionSlot
                    )
                } else {
                    Surface(
                        color = if (isDark) DawakDarkNavy.copy(alpha = 0.92f) else DawakWhite.copy(alpha = 0.95f),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pharmacist_chat_view_only_banner")
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(thickness = 0.7.dp, color = DawakBrightBlue.copy(alpha = 0.25f))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = strings.chatViewOnlyNote,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDark) DawakSkyBlue else DawakPrimaryBlue
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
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
                                    imageVector = Icons.Filled.WifiOff,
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
                    }

                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(top = 8.dp, bottom = 12.dp)
                    ) {
                        if (threadState.hasMoreOlder) {
                            item(key = "pharmacist_load_older") {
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
                                                .testTag("pharmacist_load_older_button")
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
                                    ChatSenderRole.PHARMACIST -> strings.chatYouLabel
                                    ChatSenderRole.PATIENT -> patientName
                                    else -> item.replyToSenderName
                                }
                                item.copy(replyToSenderName = displayReplySender)
                            } else {
                                item
                            }
                            ChatMessageBubble(
                                item = bubbleItem,
                                isOwnMessage = item.senderRole == ChatSenderRole.PHARMACIST,
                                strings = strings,
                                onRetry = if (canReply) onRetryMessage else ({}),
                                isFirstInGroup = isFirstInGroup,
                                isLastInGroup = isLastInGroup,
                                isHighlighted = highlightedMessageId == item.id,
                                onImageClick = mediaSession.openFullScreenImage,
                                onReply = if (canReply) ({ selectReplyTarget(item) }) else ({}),
                                onLongPress = if (canReply) ({ actionSheetMessage = item }) else ({}),
                                onQuoteClick = { targetId -> scrollToAndHighlightMessage(targetId) },
                                voicePlayerSlot = mediaSession.voicePlayerSlot,
                                fileBubbleSlot = mediaSession.fileBubbleSlot
                            )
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
            isOwnMessage = selectedMsg.senderRole == ChatSenderRole.PHARMACIST,
            previewSnippet = previewSnippet,
            strings = strings,
            onReply = { selectReplyTarget(selectedMsg) },
            onDeleteForEveryone = { pendingDeleteMessage = selectedMsg },
            onDismiss = { actionSheetMessage = null }
        )
    }

    pendingDeleteMessage?.let { targetMsg ->
        ChatDeleteMessageConfirmDialog(
            strings = strings,
            onConfirm = {
                val msgId = targetMsg.id
                pendingDeleteMessage = null
                if (replyTarget?.messageId == msgId) {
                    replyTarget = null
                }
                onDeleteMessage(
                    patientId,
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
