package com.aurachat.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "providers")
data class ProviderConfig(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val brand: ModelBrand,
    val protocol: ApiProtocol,
    val baseUrl: String,
    val apiKey: String = "",
    val models: List<String> = emptyList(),
    val selectedModel: String = "",
    val isSelected: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
) {
    val isConfigured: Boolean
        get() = baseUrl.isNotBlank() && (apiKey.isNotBlank() || isLocalEndpoint())

    val activeModel: String
        get() = selectedModel.ifBlank { models.firstOrNull().orEmpty() }

    private fun isLocalEndpoint(): Boolean {
        val lower = baseUrl.lowercase()
        return lower.contains("localhost") ||
            lower.contains("127.0.0.1") ||
            lower.contains("10.0.2.2") ||
            lower.contains("192.168.") ||
            lower.contains("11434")
    }
}
