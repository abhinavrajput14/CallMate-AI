package com.example.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CallMateAiAssistantHistoryTest {

    @Test
    fun leadingModelTurnsAreMovedToOpeningContext() {
        val raw = listOf(
            ConversationTurn(isUser = false, text = "Hello! Abhi time ho gaya hai."),
            ConversationTurn(isUser = false, text = "Kya aapne task complete kiya?")
        )

        val result = CallMateAiAssistant.sanitizeChatHistory(raw)

        assertTrue(result.turns.isEmpty())
        assertEquals(
            "Hello! Abhi time ho gaya hai.\nKya aapne task complete kiya?",
            result.openingContext
        )
    }

    @Test
    fun consecutiveSameRoleTurnsAreMergedAndTrailingUserIsDropped() {
        val raw = listOf(
            ConversationTurn(isUser = false, text = "Reminder greeting"),
            ConversationTurn(isUser = true, text = "Failed attempt 1"),
            ConversationTurn(isUser = true, text = "Retry message"),
            ConversationTurn(isUser = false, text = "Great progress!"),
            ConversationTurn(isUser = false, text = "Follow-up scheduled for 15 min."),
            ConversationTurn(isUser = true, text = "Unanswered trailing turn")
        )

        val result = CallMateAiAssistant.sanitizeChatHistory(raw)

        assertEquals("Reminder greeting", result.openingContext)
        assertEquals(2, result.turns.size)
        assertEquals("user", result.turns[0].role)
        assertEquals("Failed attempt 1\nRetry message", result.turns[0].text)
        assertEquals("model", result.turns[1].role)
        assertEquals("Great progress!\nFollow-up scheduled for 15 min.", result.turns[1].text)
    }

    @Test
    fun blankTurnsAreIgnoredAndRolesStrictlyAlternate() {
        val raw = listOf(
            ConversationTurn(isUser = false, text = "   "),
            ConversationTurn(isUser = true, text = "Haan, complete kar liya"),
            ConversationTurn(isUser = false, text = ""),
            ConversationTurn(isUser = false, text = "Shaabaash! Good job.")
        )

        val result = CallMateAiAssistant.sanitizeChatHistory(raw)

        assertEquals("", result.openingContext)
        assertEquals(2, result.turns.size)
        assertEquals("user", result.turns[0].role)
        assertEquals("model", result.turns[1].role)
    }
}
