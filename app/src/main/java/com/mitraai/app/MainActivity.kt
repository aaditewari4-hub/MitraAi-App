package com.mitraai.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.lifecycle.lifecycleScope
import com.mitraai.app.model.AiMode
import com.mitraai.app.model.ChatMessage
import com.mitraai.app.network.GeminiClient
import com.mitraai.app.ui.ChatScreen
import com.mitraai.app.ui.theme.MitraAITheme
import kotlinx.coroutines.launch
import java.util.Locale

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private val currentModeState = mutableStateOf(AiMode.NORMAL)
    private val messagesByMode = mutableStateMapOf<AiMode, List<ChatMessage>>(
        AiMode.NORMAL to emptyList(),
        AiMode.CREATOR to emptyList(),
        AiMode.FEELINGS to emptyList()
    )
    private val isLoadingState = mutableStateOf(false)
    private val isTtsEnabledState = mutableStateOf(true)
    private val apiKeyState = mutableStateOf("")

    private val speechLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spokenText = matches?.firstOrNull()?.trim()
            if (!spokenText.isNullOrEmpty()) {
                handleSendMessage(spokenText)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this, this)
        val prefs = getSharedPreferences("mitra_ai_prefs", Context.MODE_PRIVATE)
        apiKeyState.value = prefs.getString("gemini_api_key", "") ?: ""

        setContent {
            MitraAITheme {
                val mode = currentModeState.value
                val currentMessages = messagesByMode[mode] ?: emptyList()

                ChatScreen(
                    currentMode = mode,
                    messages = currentMessages,
                    isLoading = isLoadingState.value,
                    isTtsEnabled = isTtsEnabledState.value,
                    apiKey = apiKeyState.value,
                    onModeChange = { newMode ->
                        tts?.stop()
                        currentModeState.value = newMode
                    },
                    onSendMessage = { text ->
                        handleSendMessage(text)
                    },
                    onVoiceInputClick = {
                        startVoiceInput()
                    },
                    onToggleTts = {
                        isTtsEnabledState.value = !isTtsEnabledState.value
                        if (!isTtsEnabledState.value) tts?.stop()
                    },
                    onClearChat = {
                        tts?.stop()
                        messagesByMode[mode] = emptyList()
                    },
                    onSaveApiKey = { newKey ->
                        apiKeyState.value = newKey
                        prefs.edit().putString("gemini_api_key", newKey).apply()
                        Toast.makeText(this, "API Key saved!", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }

    private fun handleSendMessage(userText: String) {
        val activeMode = currentModeState.value
        val existingHistory = messagesByMode[activeMode] ?: emptyList()

        val userMsg = ChatMessage(
            id = System.currentTimeMillis(),
            text = userText,
            isUser = true,
            mode = activeMode
        )
        messagesByMode[activeMode] = existingHistory + userMsg
        isLoadingState.value = true

        lifecycleScope.launch {
            val result = GeminiClient.sendMessage(
                apiKey = apiKeyState.value,
                mode = activeMode,
                history = existingHistory,
                userMessage = userText
            )

            isLoadingState.value = false
            result.onSuccess { reply ->
                val aiMsg = ChatMessage(
                    id = System.currentTimeMillis() + 1,
                    text = reply,
                    isUser = false,
                    mode = activeMode
                )
                val updated = messagesByMode[activeMode] ?: emptyList()
                messagesByMode[activeMode] = updated + aiMsg

                if (isTtsEnabledState.value && ttsReady) {
                    tts?.speak(reply, TextToSpeech.QUEUE_FLUSH, null, "mitra_reply")
                }
            }.onFailure { err ->
                val errMsg = ChatMessage(
                    id = System.currentTimeMillis() + 1,
                    text = "Error: ${err.localizedMessage ?: "Kuch gadbad ho gayi"}",
                    isUser = false,
                    mode = activeMode
                )
                val updated = messagesByMode[activeMode] ?: emptyList()
                messagesByMode[activeMode] = updated + errMsg
            }
        }
    }

    private fun startVoiceInput() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Bolo, main sun raha hoon...")
        }
        try {
            speechLauncher.launch(intent)
        } catch (_: Exception) {
            Toast.makeText(
                this,
                "Voice input is device par available nahi hai.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val res = tts?.setLanguage(Locale("hi", "IN"))
            ttsReady = res != TextToSpeech.LANG_MISSING_DATA &&
                res != TextToSpeech.LANG_NOT_SUPPORTED
            if (!ttsReady) {
                tts?.setLanguage(Locale.US)
                ttsReady = true
            }
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
