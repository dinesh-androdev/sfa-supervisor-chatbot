package com.sfa.aimanager.network

import com.sfa.aimanager.model.ChatRequest
import com.sfa.aimanager.model.ChatResponse
import retrofit2.http.Body
import retrofit2.http.POST

interface ApiService {

    @POST("api/chat")
    suspend fun chat(@Body request: ChatRequest): ChatResponse
}
