 package com.mitraai.app.network

import com.mitraai.app.model.AiMode
import com.mitraai.app.model.ChatMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

object GeminiClient {

    private val MODELS = listOf(
        "gemini-2.0-flash-lite",
        "gemini-4-hydrogen",
        "gemini-2.5-flash-lite",
        "gemini-2.5-pro",
        "gemini-3.8-flash"
    )

    suspend fun sendMessage(
        apiKey: String,
        mode: AiMode,
        history: List<ChatMessage>,
        userMessage: String
    ): Result<String> = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("API Key missing. Top-right ⚙️ Settings mein apni Gemini API key daalein.")
            )
        }

        var lastError: Exception = RuntimeException("AI se koi jawab nahi aaya.")

        for (modelName in MODELS) {
            try {
                val endpoint =
                    "https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent?key=${apiKey.trim()}"
                val url = URL(endpoint)
                val connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    connectTimeout = 20_000
                    readTimeout = 30_000
                    doOutput = true
                }

                val contentsArray = JSONArray()
                history.takeLast(12).forEach { msg ->
                    val role = if (msg.isUser) "user" else "model"
                    val partObj = JSONObject().put("text", msg.text)
                    val contentObj = JSONObject()
                        .put("role", role)
                        .put("parts", JSONArray().put(partObj))
                    contentsArray.put(contentObj)
                }

                val currentUserObj = JSONObject()
                    .put("role", "user")
                    .put("parts", JSONArray().put(JSONObject().put("text", userMessage)))
                contentsArray.put(currentUserObj)

                val systemInstructionObj = JSONObject().put(
                    "parts",
                    JSONArray().put(JSONObject().put("text", mode.systemPrompt))
                )

                val requestBody = JSONObject()
                    .put("system_instruction", systemInstructionObj)
                    .put("contents", contentsArray)

                OutputStreamWriter(connection.outputStream, "UTF-8").use { writer ->
                    writer.write(requestBody.toString())
                    writer.flush()
                }

                val responseCode = connection.responseCode
                val stream = if (responseCode in 200..299) {
                    connection.inputStream
                } else {
                    connection.errorStream
                }

                val responseText = BufferedReader(InputStreamReader(stream, "UTF-8")).use { reader ->
                    reader.readText()
                }

                if (responseCode !in 200..299) {
                    val errMsg = try {
                        JSONObject(responseText).getJSONObject("error").getString("message")
                    } catch (_: Exception) {
                        "HTTP $responseCode error"
                    }
                    lastError = RuntimeException(errMsg)
                    continue
                }

                val json = JSONObject(responseText)
                val candidates = json.optJSONArray("candidates")
                if (candidates == null || candidates.length() == 0) {
                    lastError = RuntimeException("AI se koi jawab nahi aaya.")
                    continue
                }

                val replyText = candidates
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")
                    .trim()

                return@withContext Result.success(replyText)
            } catch (e: Exception) {
                lastError = e
            }
        }

        Result.failure(lastError)
    }
}
