package com.aistudy.aistudy.ask

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class AnswerParserTest {
    private fun expectRefused(raw: String, reason: String) {
        try {
            AnswerParser.parse(raw)
            fail("reply should have been refused: $raw")
        } catch (e: IllegalStateException) {
            assertTrue(e.message!!.contains(reason))
        }
    }

    @Test
    fun completeReplyIsAccepted() {
        val p = AnswerParser.parse(
            """{"subject":"math","difficulty":"easy","steps":[{"body":"3x = 18"},{"body":"x = 6"}],"finalAnswer":"x = 6"}"""
        )
        assertEquals("math", p.subject)
        assertEquals("easy", p.difficulty)
        assertEquals(2, p.steps.length())
        assertEquals("x = 6", p.finalAnswer)
    }

    @Test
    fun markdownFenceIsStripped() {
        val p = AnswerParser.parse("```json\n{\"steps\":[{\"body\":\"a\"}],\"finalAnswer\":\"b\"}\n```")
        assertEquals("b", p.finalAnswer)
    }

    @Test
    fun unknownSubjectAndDifficultyFallBackToDefaults() {
        val p = AnswerParser.parse("""{"subject":"art","difficulty":"extreme","steps":[{"body":"a"}],"finalAnswer":"b"}""")
        assertEquals("other", p.subject)
        assertEquals("medium", p.difficulty)
    }

    @Test
    fun emptyStepsAreRefusedAsIncomplete() = expectRefused("""{"steps":[],"finalAnswer":"x = 6"}""", "incomplete")

    @Test
    fun missingFinalAnswerIsRefusedAsIncomplete() = expectRefused("""{"steps":[{"body":"a"}],"finalAnswer":"  "}""", "incomplete")

    @Test
    fun truncatedReplyIsRefused() = expectRefused("""{"steps":[{"body":"3x = 18"}""", "unreadable")

    @Test
    fun plainTextIsRefused() = expectRefused("Sorry, I cannot help with that.", "unreadable")
}
