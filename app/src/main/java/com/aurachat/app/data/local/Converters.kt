package com.aurachat.app.data.local

import androidx.room.TypeConverter
import com.aurachat.app.data.model.ApiProtocol
import com.aurachat.app.data.model.MessageRole
import com.aurachat.app.data.model.ModelBrand
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class Converters {
    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromStringList(value: List<String>): String = json.encodeToString(value)

    @TypeConverter
    fun toStringList(value: String): List<String> =
        if (value.isBlank()) {
            emptyList()
        } else {
            runCatching { json.decodeFromString<List<String>>(value) }.getOrDefault(emptyList())
        }

    @TypeConverter
    fun fromModelBrand(value: ModelBrand): String = value.name

    @TypeConverter
    fun toModelBrand(value: String): ModelBrand = ModelBrand.fromNameSafe(value)

    @TypeConverter
    fun fromApiProtocol(value: ApiProtocol): String = value.name

    @TypeConverter
    fun toApiProtocol(value: String): ApiProtocol = ApiProtocol.fromNameSafe(value)

    @TypeConverter
    fun fromMessageRole(value: MessageRole): String = value.name

    @TypeConverter
    fun toMessageRole(value: String): MessageRole = MessageRole.fromNameSafe(value)
}
