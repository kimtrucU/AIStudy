package com.aistudy.aistudy.ask

import com.aistudy.aistudy.database.ProfileDefaults

/** Builds the tutor prompt from the learner's saved level and style (FR-02, TC-05). */
object AskPrompt {
    fun levelText(level: String): String = when (level) {
        ProfileDefaults.LEVEL_JUNIOR -> "middle school student"
        ProfileDefaults.LEVEL_UNI -> "university student"
        else -> "high school student"
    }

    fun styleText(style: String): String = when (style) {
        ProfileDefaults.STYLE_SHORT -> "Keep explanations concise and to the point."
        ProfileDefaults.STYLE_DETAILED -> "Provide detailed explanations with extra context and examples."
        else -> "Explain step by step with clear reasoning for each step."
    }

    fun build(level: String, style: String, question: String, historyContext: String): String =
        "You are AI Study Mentor, a study tutor in English for a ${levelText(level)}.\n" +
            styleText(style) + "\n" +
            "Always answer in English. Put math formulas in the \"expr\" field of the matching step.\n" +
            "Classify the subject correctly (math/science/code/history/language/other).\n" +
            "Also rate difficulty as easy, medium, or hard for this student.\n" +
            "If an image is attached, read the problem from the image carefully.\n\n" +
            "Return ONLY valid JSON (no markdown) with this structure:\n" +
            "{\n" +
            "  \"subject\": \"math|science|code|history|language|other\",\n" +
            "  \"difficulty\": \"easy|medium|hard\",\n" +
            "  \"steps\": [{\"title\": \"optional\", \"body\": \"required\", \"expr\": \"optional\"}],\n" +
            "  \"finalAnswer\": \"string\"\n" +
            "}\n\n" +
            historyContext +
            "Question: " + question
}
