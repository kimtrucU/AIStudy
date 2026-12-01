package com.aistudy.aistudy.ask

import com.aistudy.aistudy.database.ProfileDefaults
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AskPromptTest {
    @Test
    fun levelAndStyleChangeThePrompt() {
        val junior = AskPrompt.build(ProfileDefaults.LEVEL_JUNIOR, ProfileDefaults.STYLE_SHORT, "2+2?", "")
        val uni = AskPrompt.build(ProfileDefaults.LEVEL_UNI, ProfileDefaults.STYLE_DETAILED, "2+2?", "")
        assertTrue(junior.contains("middle school student"))
        assertTrue(junior.contains("concise"))
        assertTrue(uni.contains("university student"))
        assertTrue(uni.contains("detailed explanations"))
        assertFalse(junior.contains("university student"))
    }

    @Test
    fun questionIsAtTheEnd() {
        assertTrue(AskPrompt.build("", "", "Solve 3x - 7 = 11", "").endsWith("Question: Solve 3x - 7 = 11"))
    }
}
