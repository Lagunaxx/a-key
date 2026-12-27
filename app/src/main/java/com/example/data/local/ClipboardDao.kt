package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ClipboardDao {
    @Query("SELECT * FROM clipboard_items ORDER BY isPinned DESC, timestamp DESC")
    fun observeAll(): Flow<List<ClipboardEntity>>

    @Query("SELECT * FROM clipboard_items WHERE content = :text LIMIT 1")
    suspend fun findByContent(text: String): ClipboardEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ClipboardEntity): Long

    @Query("UPDATE clipboard_items SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("UPDATE clipboard_items SET timestamp = :timestamp WHERE id = :id")
    suspend fun updateTimestamp(id: Long, timestamp: Long)

    @Query("DELETE FROM clipboard_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM clipboard_items WHERE isPinned = 0")
    suspend fun clearUnpinned()

    @Query(
        """
        DELETE FROM clipboard_items 
        WHERE isPinned = 0 AND id NOT IN (
            SELECT id FROM clipboard_items 
            WHERE isPinned = 0 
            ORDER BY timestamp DESC 
            LIMIT :maxUnpinned
        )
        """
    )
    suspend fun trimUnpinned(maxUnpinned: Int)

    @Query("SELECT COUNT(*) FROM clipboard_items WHERE isPinned = 1")
    suspend fun countPinned(): Int

    @Query(
        """
        DELETE FROM clipboard_items 
        WHERE id NOT IN (
            SELECT id FROM clipboard_items 
            ORDER BY isPinned DESC, timestamp DESC 
            LIMIT :limit
        )
        """
    )
    suspend fun enforceTotalLimit(limit: Int)
}
