package com.sfa.aimanager.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sfa.aimanager.model.ChatMessage
import com.sfa.aimanager.model.ChatRequest
import com.sfa.aimanager.model.MessageRole
import com.sfa.aimanager.network.RetrofitClient
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.IOException
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.UUID

class MainViewModel : ViewModel() {

    private val sessionId = UUID.randomUUID().toString()
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    private val _messages = MutableStateFlow<List<ChatMessage>>(emptyList())
    val messages: StateFlow<List<ChatMessage>> = _messages.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    fun sendMessage(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty() || _isLoading.value) return

        val userMessage = ChatMessage(
            role = MessageRole.USER,
            content = trimmed,
            timestamp = LocalTime.now().format(timeFormatter)
        )
        _messages.value = _messages.value + userMessage
        _isLoading.value = true

        viewModelScope.launch {
            try {
                val response = RetrofitClient.apiService.chat(
                    ChatRequest(sessionId = sessionId, message = trimmed)
                )
                val aiMessage = ChatMessage(
                    role = MessageRole.AI,
                    content = response.answer,
                    timestamp = LocalTime.now().format(timeFormatter)
                )
                _messages.value = _messages.value + aiMessage
            } catch (e: IOException) {
                _messages.value = _messages.value + ChatMessage(
                    role = MessageRole.AI,
                    content = "Could not reach the server. Make sure the backend is running.",
                    timestamp = LocalTime.now().format(timeFormatter)
                )
            } catch (e: Exception) {
                _messages.value = _messages.value + ChatMessage(
                    role = MessageRole.AI,
                    content = "Something went wrong. Please try again.",
                    timestamp = LocalTime.now().format(timeFormatter)
                )
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun clearChat() {
        _messages.value = emptyList()
    }
}
