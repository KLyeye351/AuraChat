package com.aurachat.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.aurachat.app.data.model.ProviderConfig
import kotlinx.coroutines.flow.Flow

@Dao
interface ProviderDao {
    @Query("SELECT * FROM providers ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<ProviderConfig>>

    @Query("SELECT * FROM providers ORDER BY createdAt ASC")
    suspend fun getAll(): List<ProviderConfig>

    @Query("SELECT * FROM providers WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ProviderConfig?

    @Query("SELECT COUNT(*) FROM providers")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(provider: ProviderConfig)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(providers: List<ProviderConfig>)

    @Update
    suspend fun update(provider: ProviderConfig)

    @Delete
    suspend fun delete(provider: ProviderConfig)

    @Query("UPDATE providers SET isSelected = 0")
    suspend fun clearSelection()

    @Query("UPDATE providers SET isSelected = 1, selectedModel = :modelId WHERE id = :providerId")
    suspend fun markSelected(providerId: String, modelId: String)

    @Transaction
    suspend fun selectProviderAndModel(providerId: String, modelId: String) {
        clearSelection()
        markSelected(providerId, modelId)
    }
}
