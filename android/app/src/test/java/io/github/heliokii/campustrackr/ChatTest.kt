package io.github.heliokii.campustrackr

import io.github.heliokii.campustrackr.data.ChatMessage
import io.github.heliokii.campustrackr.data.ChatRepository
import io.github.heliokii.campustrackr.data.Conversation
import io.github.heliokii.campustrackr.data.ConversationRow
import io.github.heliokii.campustrackr.data.MessageRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class ChatTest {
    @Test
    fun validateMessageAndMeetingSuggestions() {
        assertTrue(ChatRepository.validateMessage("   ") != null)
        assertTrue(ChatRepository.validateMessage("x".repeat(2001)) != null)
        assertNull(ChatRepository.validateMessage("Meet at CICS lobby?"))
        assertEquals("Can we meet at the Library guard desk?", ChatRepository.meetingText("Library guard desk"))
    }

    @Test
    fun mergeMessageDeduplicatesAndSortsNewestFirst() {
        val t1 = Instant.parse("2026-11-25T01:00:00Z")
        val t2 = Instant.parse("2026-11-25T02:00:00Z")
        val m1 = ChatMessage(id = "m-1", body = "First", mine = true, createdAt = t1)
        val m2 = ChatMessage(id = "m-2", body = "Second", mine = false, createdAt = t2)

        val merged = ChatRepository.mergeMessage(listOf(m1), m2)
        assertEquals(listOf("m-2", "m-1"), merged.map { it.id })

        val deduped = ChatRepository.mergeMessage(merged, m2)
        assertEquals(2, deduped.size)
    }

    @Test
    fun conversationRowIdentifiesOtherRoleAndLastMessage() {
        val conv = Conversation.fromRow(
            ConversationRow(
                claimId = "c-1",
                finderId = "user-a",
                createdAt = "2026-11-25T00:00:00Z",
                messages = listOf(
                    MessageRow("m-1", "Hi", "user-b", "2026-11-25T00:05:00Z"),
                ),
            ),
            me = "user-a",
        )
        assertTrue(conv.finder)
        assertEquals("The owner", conv.other)
        assertEquals("m-1", conv.last?.id)
    }

    /** [me] is the finder ("user-a") or the owner; the last message is at 00:05. */
    private fun hiddenFor(me: String, finderHiddenAt: String? = null, ownerHiddenAt: String? = null) = Conversation.fromRow(
        ConversationRow(
            claimId = "c-1",
            finderId = "user-a",
            createdAt = "2026-11-25T00:00:00Z",
            finderHiddenAt = finderHiddenAt,
            ownerHiddenAt = ownerHiddenAt,
            messages = listOf(MessageRow("m-1", "Hi", "user-b", "2026-11-25T00:05:00Z")),
        ),
        me = me,
    ).hidden

    @Test
    fun aChatIsHiddenOnlyFromTheSideThatHidIt() {
        assertTrue(hiddenFor("user-a", finderHiddenAt = "2026-11-25T00:10:00Z"))
        assertFalse(hiddenFor("user-b", finderHiddenAt = "2026-11-25T00:10:00Z"))
        assertTrue(hiddenFor("user-b", ownerHiddenAt = "2026-11-25T00:10:00Z"))
        assertFalse(hiddenFor("user-a", ownerHiddenAt = "2026-11-25T00:10:00Z"))
    }

    @Test
    fun aMessageAfterTheHideTimeBringsTheChatBack() {
        assertFalse(hiddenFor("user-a", finderHiddenAt = "2026-11-25T00:01:00Z"))
    }
}
