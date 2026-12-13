package com.aurachat.app

import android.app.Application
import com.aurachat.app.data.local.AppDatabase
import com.aurachat.app.data.local.AppPreferences
import com.aurachat.app.data.network.AiApiClient
import com.aurachat.app.data.repository.ChatRepository

class AuraChatApplication : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val preferences: AppPreferences by lazy { AppPreferences(this) }
    val apiClient: AiApiClient by lazy { AiApiClient() }
    val repository: ChatRepository by lazy {
        ChatRepository(
            providerDao = database.providerDao(),
            chatDao = database.chatDao(),
            preferences = preferences,
            apiClient = apiClient
        )
    }
}
