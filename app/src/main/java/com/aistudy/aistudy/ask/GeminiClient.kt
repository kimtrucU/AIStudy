package com.aistudy.aistudy.ask

import android.util.Log
import com.aistudy.aistudy.BuildConfig
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

class AiUnavailableException(message: String) : Exception(message)

object GeminiClient {

    private const val TAG = "GeminiClient"
    private const val MODEL = "gemini-3.8-flash"
    private val FALLBACK_MODELS = listOf(
        "gemini-flash-latest",
        "gemini-flash-lite-latest",
        "gemini-2.5-pro",
        "gemini-pro-latest"
    )

    fun isConfigured(): Boolean {
        return BuildConfig.AI_PROXY_URL.trim().isNotEmpty()
    }

    fun ask(prompt: String): String {
        return ask(prompt, null, null)
    }

    fun ask(prompt: String, imageBase64: String?, mimeType: String?): String {
        if (!isConfigured()) {
            throw AiUnavailableException("AI proxy is not configured")
        }

        val modelsToTry = listOf(MODEL) + FALLBACK_MODELS
        var lastException: Exception? = null
        for (modelName in modelsToTry) {
            try {
                return requestModel(modelName, prompt, imageBase64, mimeType)
            } catch (e: Exception) {
                lastException = e
                val msg = e.message ?: ""
                Log.w(TAG, "Model $modelName failed: ${truncate(msg, 120)}, trying fallback...")
            }
        }
        Log.e(TAG, "All live Gemini models failed (${lastException?.message})")
        throw AiUnavailableException(
            lastException?.message ?: "The AI service is not available right now."
        )
    }

    private fun requestModel(
        modelName: String,
        prompt: String,
        imageBase64: String?,
        mimeType: String?
    ): String {
        val hasImage = !imageBase64.isNullOrEmpty()
        Log.d(TAG, "request start model=$modelName promptLength=${prompt.length} hasImage=$hasImage")
        val endpoint = BuildConfig.AI_PROXY_URL.trim().trimEnd('/') + "/generate"
        val url = URL(endpoint)
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("Content-Type", "application/json")
        conn.doOutput = true
        conn.connectTimeout = 30000
        conn.readTimeout = 90000

        val parts = JSONArray()

        val textPart = JSONObject()
        textPart.put("text", prompt)
        parts.put(textPart)

        if (hasImage) {
            val mime = if (mimeType.isNullOrEmpty()) "image/jpeg" else mimeType
            val inlineData = JSONObject()
            inlineData.put("mime_type", mime)
            inlineData.put("data", imageBase64)
            val imagePart = JSONObject()
            imagePart.put("inline_data", inlineData)
            parts.put(imagePart)
        }

        val content = JSONObject()
        content.put("parts", parts)

        val body = JSONObject()
        body.put("model", modelName)
        body.put("contents", JSONArray().put(content))

        try {
            val bytes = body.toString().toByteArray(StandardCharsets.UTF_8)
            Log.d(TAG, "request body bytes=${bytes.size}")
            conn.outputStream.use { os ->
                os.write(bytes)
            }

            val code = conn.responseCode
            Log.d(TAG, "response httpCode=$code")
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseBody = if (stream != null) {
                BufferedReader(InputStreamReader(stream, StandardCharsets.UTF_8)).use { it.readText() }
            } else {
                ""
            }

            if (code < 200 || code >= 300) {
                Log.e(TAG, "request failed httpCode=$code body=${truncate(responseBody, 500)}")
                throw Exception("HTTP $code: $responseBody")
            }

            Log.d(TAG, "response body length=${responseBody.length}")
            val json = JSONObject(responseBody)
            val responseParts = json.getJSONArray("candidates")
                .getJSONObject(0)
                .getJSONObject("content")
                .getJSONArray("parts")
            val sb = java.lang.StringBuilder()
            for (i in 0 until responseParts.length()) {
                val part = responseParts.getJSONObject(i)
                if (part.has("text")) {
                    sb.append(part.getString("text"))
                }
            }
            val text = sb.toString()
            Log.d(TAG, "parsed text length=${text.length} preview=${truncate(text, 200)}")
            return text
        } finally {
            conn.disconnect()
        }
    }

    private fun truncate(s: String?, max: Int): String {
        if (s == null) return "null"
        if (s.length <= max) return s
        return s.substring(0, max) + "..."
    }
}
