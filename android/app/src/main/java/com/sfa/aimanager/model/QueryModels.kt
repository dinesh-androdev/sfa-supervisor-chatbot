package com.sfa.aimanager.model

import com.google.gson.annotations.SerializedName

enum class MessageRole { USER, AI }

data class ChatMessage(
    val role: MessageRole,
    val content: String,
    val timestamp: String = ""
)

data class ChatRequest(
    @SerializedName("session_id") val sessionId: String,
    @SerializedName("message") val message: String
)

data class ChatResponse(
    @SerializedName("answer") val answer: String,
    @SerializedName("generated_sql") val generatedSql: String?,
    @SerializedName("session_id") val sessionId: String
)
