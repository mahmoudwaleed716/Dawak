package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MarkChatRead
import androidx.compose.material.icons.filled.MarkChatUnread
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.chat.ChatConversation
import com.example.data.chat.ChatConversationStatus
import com.example.data.chat.ChatMessageType
import com.example.data.chat.ChatPolicyUtils
import com.example.data.chat.PharmacistChatFilter
import com.example.data.local.AvatarSourceType
import com.example.data.local.UserEntity
import com.example.i18n.Strings
import com.example.ui.components.DawakTextField
import com.example.ui.theme.DawakBrightBlue
import com.example.ui.theme.DawakDarkNavy
import com.example.ui.theme.DawakPrimaryBlue
import com.example.ui.theme.DawakSkyBlue
import com.example.ui.theme.DawakWhite
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.dawakHeadingColor
import com.example.ui.theme.dawakSecondaryTextColor
import java.io.File

/**
 * WhatsApp-style Pharmacist inbox listing strictly ONE grouped row per normalized patient phone,
 * sorted newest-first by lastMessageAt (no jumping for unread rows).
 * GLOBAL CHAT RULE: ZERO call buttons and ZERO tel: links anywhere.
 */
@Composable
fun PharmacistInboxTab(
    isConnectingSession: Boolean = false,
    sessionError: String? = null,
    conversations: List<ChatConversation>,
    usersById: Map<Long, UserEntity> = emptyMap(),
    strings: Strings,
    onRetrySession: () -> Unit = {},
    onOpenConversation: (ChatConversation) -> Unit,
    onToggleResolved: (ChatConversation, String) -> Unit = { _, _ -> },
    onMarkUnread: (ChatConversation) -> Unit = {},
    onMarkRead: (ChatConversation) -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    hasMoreConversations: Boolean = false,
    onLoadMoreConversations: () -> Unit = {}
) {
    val isDark = LocalIsDarkTheme.current
    val surfaceBg = if (isDark) Color(0xFF071C33) else DawakWhite
    val dividerColor = if (isDark) DawakSkyBlue.copy(alpha = 0.12f) else DawakPrimaryBlue.copy(alpha = 0.12f)

    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(PharmacistChatFilter.ALL) }

    // Map normalized phone -> local UserEntity so patient profile photos appear in inbox avatars
    val usersByNormalizedPhone = remember(usersById) {
        buildMap<String, UserEntity> {
            usersById.values.forEach { user ->
                val key = ChatPolicyUtils.normalizePhoneKey(user.identifier)
                if (key.isNotBlank()) put(key, user)
            }
        }
    }

    val filtered = remember(conversations, searchQuery, activeFilter) {
        ChatPolicyUtils.filterAndSortPharmacistConversations(
            conversations = conversations,
            query = searchQuery,
            filter = activeFilter
        )
    }
    val unreadConversationsCount = remember(conversations) {
        conversations.count { it.unreadForPharmacist > 0 }
    }
    val resolvedConversationsCount = remember(conversations) {
        conversations.count { it.status == ChatConversationStatus.RESOLVED }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(surfaceBg)
    ) {
        if (!sessionError.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = StatusError.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, StatusError.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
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
                            imageVector = Icons.Filled.Refresh,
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

        // Search bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 6.dp)
        ) {
            DawakTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = strings.chatSearchPatientsHint,
                leadingIcon = Icons.Filled.Search,
                singleLine = true,
                inputTestTag = "pharmacist_inbox_search_input",
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Single row of filter chips with live counts: All (n) / Unread (n) / Resolved (n)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                InboxFilterChip(
                    selected = activeFilter == PharmacistChatFilter.ALL,
                    label = "${strings.chatFilterAll} (${conversations.size})",
                    isDark = isDark,
                    testTag = "pharmacist_filter_all",
                    onClick = { activeFilter = PharmacistChatFilter.ALL }
                )
            }
            item {
                InboxFilterChip(
                    selected = activeFilter == PharmacistChatFilter.UNREAD,
                    label = "${strings.chatFilterUnread} ($unreadConversationsCount)",
                    isDark = isDark,
                    testTag = "pharmacist_filter_unread",
                    onClick = { activeFilter = PharmacistChatFilter.UNREAD }
                )
            }
            item {
                InboxFilterChip(
                    selected = activeFilter == PharmacistChatFilter.RESOLVED,
                    label = "${strings.chatFilterResolved} ($resolvedConversationsCount)",
                    isDark = isDark,
                    testTag = "pharmacist_filter_resolved",
                    onClick = { activeFilter = PharmacistChatFilter.RESOLVED }
                )
            }
        }

        HorizontalDivider(
            thickness = 0.6.dp,
            color = dividerColor,
            modifier = Modifier.padding(top = 4.dp)
        )

        if (isConnectingSession && conversations.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(color = DawakBrightBlue)
                    Text(
                        text = strings.chatConnectingStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = dawakSecondaryTextColor(isDark)
                    )
                }
            }
        } else if (conversations.isEmpty()) {
            InboxEmptyStateView(
                title = strings.chatNoConversationsYet,
                subtitle = strings.chatNoConversationsSub,
                isDark = isDark,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        } else if (filtered.isEmpty()) {
            InboxEmptyStateView(
                title = strings.chatNoMatchingConversations,
                subtitle = "",
                isDark = isDark,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                itemsIndexed(
                    items = filtered,
                    key = { _, conv ->
                        ChatPolicyUtils.normalizePhoneKey(conv.patientPhone.ifBlank { conv.patientId })
                            .ifBlank { conv.id }
                    }
                ) { index, conv ->
                    val phoneKey = ChatPolicyUtils.normalizePhoneKey(conv.patientPhone.ifBlank { conv.patientId })
                    val matchedUser = usersByNormalizedPhone[phoneKey]
                    PharmacistConversationRow(
                        conversation = conv,
                        patientUser = matchedUser,
                        strings = strings,
                        onClick = { onOpenConversation(conv) },
                        onToggleResolved = { targetStatus ->
                            onToggleResolved(conv, targetStatus)
                            onShowMessage(
                                if (targetStatus == ChatConversationStatus.RESOLVED) {
                                    strings.chatResolvedToast
                                } else {
                                    strings.chatReopenedToast
                                }
                            )
                        },
                        onMarkUnread = {
                            onMarkUnread(conv)
                            onShowMessage(strings.chatMarkedUnreadToast)
                        },
                        onMarkRead = {
                            onMarkRead(conv)
                            onShowMessage(strings.chatMarkedReadToast)
                        }
                    )
                    if (index < filtered.lastIndex) {
                        HorizontalDivider(
                            thickness = 0.6.dp,
                            color = dividerColor,
                            modifier = Modifier.padding(start = 76.dp, end = 16.dp)
                        )
                    }
                }
                if (hasMoreConversations) {
                    item(key = "pharmacist_chats_load_more") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            OutlinedButton(
                                onClick = onLoadMoreConversations,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, DawakBrightBlue.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("owner_chats_load_more_button")
                            ) {
                                Text(
                                    text = strings.loadMoreItemsAction,
                                    color = if (isDark) DawakSkyBlue else DawakPrimaryBlue,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InboxFilterChip(
    selected: Boolean,
    label: String,
    isDark: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = DawakBrightBlue,
            selectedLabelColor = DawakWhite,
            containerColor = if (isDark) DawakDarkNavy else DawakSkyBlue.copy(alpha = 0.45f),
            labelColor = if (isDark) DawakSkyBlue else DawakDarkNavy
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = if (isDark) DawakPrimaryBlue.copy(alpha = 0.4f) else DawakPrimaryBlue.copy(alpha = 0.22f),
            selectedBorderColor = DawakBrightBlue
        ),
        modifier = Modifier
            .defaultMinSize(minHeight = 40.dp)
            .testTag(testTag)
    )
}

@Composable
private fun InboxEmptyStateView(
    title: String,
    subtitle: String,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = if (isDark) DawakDarkNavy else DawakSkyBlue.copy(alpha = 0.7f),
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = null,
                        tint = DawakBrightBlue,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = dawakHeadingColor(isDark),
                textAlign = TextAlign.Center
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = dawakSecondaryTextColor(isDark),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun PatientChatAvatar(
    patientName: String,
    patientUser: UserEntity? = null,
    patientPhone: String = "",
    isHighlighted: Boolean = false,
    size: Dp = 48.dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val teamMember = remember(
        patientUser?.id,
        patientUser?.role,
        patientUser?.identifier,
        patientUser?.name,
        patientPhone,
        patientName
    ) {
        com.example.data.findTeamMemberForUser(patientUser)
            ?: com.example.data.findTeamMemberByPhoneOrId(
                phoneOrId = patientPhone.ifBlank { patientUser?.identifier.orEmpty() },
                name = patientName
            )
    }

    if (teamMember != null) {
        Box(
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            com.example.ui.components.TeamRingTurquoise,
                            com.example.ui.components.TeamRingRoyalBlue
                        )
                    )
                )
                .padding(2.dp)
                .clip(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            com.example.ui.components.TeamMemberPhoto(
                member = teamMember,
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
                contentDescription = patientName.ifBlank { teamMember.fullNameEn }
            )
        }
        return
    }

    val photoFile = remember(patientUser?.profilePhotoPath, patientUser?.activeAvatarType) {
        val path = patientUser?.profilePhotoPath.orEmpty()
        if (path.isNotBlank() && patientUser?.activeAvatarType == AvatarSourceType.PHOTO) {
            File(path).takeIf { it.exists() && it.length() > 0L }
        } else {
            null
        }
    }
    val initials = remember(patientName) {
        patientName
            .trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "P" }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    if (isHighlighted) {
                        listOf(DawakBrightBlue, DawakPrimaryBlue)
                    } else {
                        listOf(DawakPrimaryBlue, DawakDarkNavy)
                    }
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (photoFile != null) {
            val request = remember(photoFile.absolutePath, photoFile.lastModified()) {
                ImageRequest.Builder(context)
                    .data(photoFile)
                    .crossfade(true)
                    .build()
            }
            AsyncImage(
                model = request,
                contentDescription = patientName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
            )
        } else {
            Text(
                text = initials,
                style = if (size >= 44.dp) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = DawakWhite
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PharmacistConversationRow(
    conversation: ChatConversation,
    patientUser: UserEntity?,
    strings: Strings,
    onClick: () -> Unit,
    onToggleResolved: (String) -> Unit,
    onMarkUnread: () -> Unit,
    onMarkRead: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val haptic = LocalHapticFeedback.current
    var showContextMenu by remember { mutableStateOf(false) }

    val hasUnread = conversation.unreadForPharmacist > 0
    val isResolved = conversation.status == ChatConversationStatus.RESOLVED
    val displayName = conversation.patientName.ifBlank { "Patient" }
    val westernPhone = remember(conversation.patientPhone) {
        ChatPolicyUtils.normalizeDigitsToWestern(conversation.patientPhone)
    }
    val timeLabel = remember(conversation.lastMessageAt, strings.chatYesterday) {
        val millis = conversation.lastMessageAt?.toDate()?.time
        if (millis != null) {
            ChatPolicyUtils.formatInboxTimestamp(
                messageMillis = millis,
                yesterdayLabel = strings.chatYesterday
            )
        } else {
            ""
        }
    }
    val previewLine = remember(
        conversation.lastMessageType,
        conversation.lastMessage,
        strings.chatVoicePreviewLabel,
        strings.chatPhotoPreviewLabel,
        strings.chatFilePreviewLabel
    ) {
        when (conversation.lastMessageType) {
            ChatMessageType.AUDIO, ChatMessageType.VOICE -> {
                val raw = conversation.lastMessage.trim()
                val label = if (raw.isNotBlank()) raw else strings.chatVoicePreviewLabel
                "\uD83C\uDFA4 $label"
            }
            ChatMessageType.IMAGE -> {
                val raw = conversation.lastMessage.trim()
                val label = if (raw.isNotBlank()) raw else strings.chatPhotoPreviewLabel
                "\uD83D\uDCF7 $label"
            }
            ChatMessageType.FILE -> {
                val raw = conversation.lastMessage.trim()
                val label = if (raw.isNotBlank()) raw else strings.chatFilePreviewLabel
                "\uD83D\uDCC4 $label"
            }
            else -> conversation.lastMessage.trim()
        }
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 72.dp)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showContextMenu = true
                    }
                )
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .testTag("pharmacist_conv_row_${conversation.patientId}"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Circular avatar (photo or initials) with optional resolved indicator dot
            Box(contentAlignment = Alignment.BottomEnd) {
                PatientChatAvatar(
                    patientName = displayName,
                    patientUser = patientUser,
                    patientPhone = conversation.patientPhone,
                    isHighlighted = hasUnread,
                    size = 48.dp
                )
                if (isResolved) {
                    Surface(
                        shape = CircleShape,
                        color = if (isDark) Color(0xFF071C33) else DawakWhite,
                        modifier = Modifier.size(18.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = strings.chatStatusResolved,
                                tint = StatusSuccess,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // Row 1: Patient Name + Timestamp
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontSize = 15.5.sp,
                        fontWeight = if (hasUnread) FontWeight.ExtraBold else FontWeight.SemiBold,
                        color = dawakHeadingColor(isDark),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (timeLabel.isNotBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = timeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 11.5.sp,
                                color = if (hasUnread) DawakBrightBlue else dawakSecondaryTextColor(isDark),
                                fontWeight = if (hasUnread) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }

                // Row 2: Muted Western-digit LTR phone number (NO call button, NO tel:)
                if (westernPhone.isNotBlank()) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = westernPhone,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.5.sp,
                            color = dawakSecondaryTextColor(isDark).copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Row 3: Single-line ellipsis preview + bright accent blue unread badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = previewLine,
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 13.5.sp,
                        fontWeight = if (hasUnread) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (hasUnread) dawakHeadingColor(isDark) else dawakSecondaryTextColor(isDark),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (hasUnread) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = DawakBrightBlue,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
                                .testTag("pharmacist_conv_unread_${conversation.patientId}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Text(
                                        text = if (conversation.unreadForPharmacist > 99) "99+" else "${conversation.unreadForPharmacist}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DawakWhite
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Long-press menu for Mark resolved / Reopen & Mark unread / Mark read
        DropdownMenu(
            expanded = showContextMenu,
            onDismissRequest = { showContextMenu = false }
        ) {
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
                    showContextMenu = false
                    onToggleResolved(targetStatus)
                },
                modifier = Modifier.testTag("inbox_ctx_resolve_${conversation.patientId}")
            )
            DropdownMenuItem(
                text = {
                    Text(
                        text = if (hasUnread) strings.chatMarkReadAction else strings.chatMarkUnreadAction,
                        fontWeight = FontWeight.SemiBold
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = if (hasUnread) Icons.Filled.MarkChatRead else Icons.Filled.MarkChatUnread,
                        contentDescription = null,
                        tint = DawakBrightBlue
                    )
                },
                onClick = {
                    showContextMenu = false
                    if (hasUnread) onMarkRead() else onMarkUnread()
                },
                modifier = Modifier.testTag("inbox_ctx_unread_${conversation.patientId}")
            )
        }
    }
}
