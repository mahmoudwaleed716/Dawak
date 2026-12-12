package com.example

import com.example.data.chat.ChatConversation
import com.example.data.chat.ChatConversationStatus
import com.example.data.chat.ChatPolicyUtils
import com.example.data.chat.PharmacistChatFilter
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Date

class ChatPhase6PharmacistTest {
    private val sampleConversations = listOf(
        ChatConversation(
            id = "p1",
            patientId = "p1",
            patientName = "Ahmed Hassan",
            patientPhone = "01011112222",
            lastMessage = "Old message",
            lastMessageAt = Timestamp(Date(1_700_000_001_000L)),
            unreadForPharmacist = 0,
            status = ChatConversationStatus.RESOLVED
        ),
        ChatConversation(
            id = "p2",
            patientId = "p2",
            patientName = "سارة محمود",
            patientPhone = "01299998888",
            lastMessage = "Newest unread",
            lastMessageAt = Timestamp(Date(1_700_000_009_000L)),
            unreadForPharmacist = 3,
            status = ChatConversationStatus.OPEN
        ),
        ChatConversation(
            id = "p3",
            patientId = "p3",
            patientName = "Mona Ali",
            patientPhone = "01155556666",
            lastMessage = "Middle open",
            lastMessageAt = Timestamp(Date(1_700_000_005_000L)),
            unreadForPharmacist = 1,
            status = ChatConversationStatus.OPEN
        )
    )

    @Test
    fun inbox_sortsNewestFirst_andFiltersByAllUnreadResolved() {
        val all = ChatPolicyUtils.filterAndSortPharmacistConversations(
            sampleConversations,
            query = "",
            filter = PharmacistChatFilter.ALL
        )
        assertEquals(listOf("p2", "p3", "p1"), all.map { it.patientId })

        val unread = ChatPolicyUtils.filterAndSortPharmacistConversations(
            sampleConversations,
            query = "",
            filter = PharmacistChatFilter.UNREAD
        )
        assertEquals(listOf("p2", "p3"), unread.map { it.patientId })

        val resolved = ChatPolicyUtils.filterAndSortPharmacistConversations(
            sampleConversations,
            query = "",
            filter = PharmacistChatFilter.RESOLVED
        )
        assertEquals(listOf("p1"), resolved.map { it.patientId })
    }

    @Test
    fun inbox_searchMatchesNameAndPhoneIncludingArabicIndicDigits() {
        val byArabicName = ChatPolicyUtils.filterAndSortPharmacistConversations(
            sampleConversations,
            query = "سارة",
            filter = PharmacistChatFilter.ALL
        )
        assertEquals(listOf("p2"), byArabicName.map { it.patientId })

        val byWesternPhone = ChatPolicyUtils.filterAndSortPharmacistConversations(
            sampleConversations,
            query = "0115555",
            filter = PharmacistChatFilter.ALL
        )
        assertEquals(listOf("p3"), byWesternPhone.map { it.patientId })

        // Searching with Arabic-Indic digits normalizes to Western digits
        val byArabicDigits = ChatPolicyUtils.filterAndSortPharmacistConversations(
            sampleConversations,
            query = "٠١٠١١١١",
            filter = PharmacistChatFilter.ALL
        )
        assertEquals(listOf("p1"), byArabicDigits.map { it.patientId })
    }
}
