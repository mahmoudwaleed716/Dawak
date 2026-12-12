package com.example

import com.example.data.chat.ChatConversation
import com.example.data.chat.ChatPolicyUtils
import org.junit.Assert.assertEquals
import org.junit.Test

class ChatPhase7BadgesTest {
    @Test
    fun servicesBottomTabBadge_combinesPatientBookingAndChatUnread_andExcludesChatForOwner() {
        // Patient with 1 unread booking and 2 unread pharmacist replies => 3
        assertEquals(
            3,
            ChatPolicyUtils.computeServicesTabBadgeCount(
                isOwner = false,
                pendingOwnerBookingCount = 9,
                unreadCustomerBookingCount = 1,
                unreadPatientChatCount = 2
            )
        )
        // Patient after reading chat (0 unread chat) => 1
        assertEquals(
            1,
            ChatPolicyUtils.computeServicesTabBadgeCount(
                isOwner = false,
                pendingOwnerBookingCount = 9,
                unreadCustomerBookingCount = 1,
                unreadPatientChatCount = 0
            )
        )
        // Owner sees pending owner bookings on Services tab (pharmacist chats live in Drawer + Owner Dashboard)
        assertEquals(
            4,
            ChatPolicyUtils.computeServicesTabBadgeCount(
                isOwner = true,
                pendingOwnerBookingCount = 4,
                unreadCustomerBookingCount = 2,
                unreadPatientChatCount = 5
            )
        )
    }

    @Test
    fun pharmacistTotalUnreadBadge_sumsAcrossAllConversationsAndClampsNegatives() {
        val conversations = listOf(
            ChatConversation(id = "a", patientId = "a", unreadForPharmacist = 2),
            ChatConversation(id = "b", patientId = "b", unreadForPharmacist = 0),
            ChatConversation(id = "c", patientId = "c", unreadForPharmacist = 5),
            ChatConversation(id = "d", patientId = "d", unreadForPharmacist = -1)
        )
        assertEquals(7, ChatPolicyUtils.computeTotalUnreadForPharmacist(conversations))
    }
}
