package com.aistudy.aistudy.ask

import org.json.JSONArray
import org.json.JSONObject

/**
 * Turns the raw text returned by Gemini into a saved answer, or refuses it (FR-04, TC-13).
 * Kept free of Android classes so the rules can be unit-tested.
 */
object AnswerParser {
    val VALID_SUBJECTS = setOf("math", "science", "code", "history", "language", "other")
    private val VALID_DIFFICULTIES = setOf("easy", "medium", "hard")

    data class ParsedAnswer(
        val subject: String,
        val difficulty: String,
        val steps: JSONArray,
        val finalAnswer: String,
    )

    /** @throws IllegalStateException when the reply is not JSON ("unreadable") or lacks steps / a final answer ("incomplete"). */
    fun parse(raw: String): ParsedAnswer {
        val json = try {
            JSONObject(extractJson(raw))
        } catch (e: Exception) {
            throw IllegalStateException("unreadable AI reply", e)
        }
        val steps = json.optJSONArray("steps")
        val finalAnswer = json.optString("finalAnswer", "").trim()
        if (steps == null || steps.length() == 0 || finalAnswer.isEmpty()) {
            throw IllegalStateException("incomplete AI reply")
        }
        var subject = json.optString("subject", "other").lowercase()
        if (subject !in VALID_SUBJECTS) subject = "other"
        var difficulty = json.optString("difficulty", "medium").lowercase()
        if (difficulty !in VALID_DIFFICULTIES) difficulty = "medium"
        return ParsedAnswer(subject, difficulty, steps, finalAnswer)
    }

    fun extractJson(raw: String): String {
        val text = raw.trim()
        val start = text.indexOf('{')
        val end = text.lastIndexOf('}')
        return if (start >= 0 && end > start) text.substring(start, end + 1) else text
    }
}
