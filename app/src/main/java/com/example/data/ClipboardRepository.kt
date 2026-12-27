package com.example.data

import com.example.data.local.ClipboardDao
import com.example.data.local.ClipboardEntity
import kotlinx.coroutines.flow.Flow

class ClipboardRepository(private val dao: ClipboardDao) {
    val items: Flow<List<ClipboardEntity>> = dao.observeAll()

    suspend fun addClip(rawText: String) {
        val text = rawText.trim('\u0000')
        if (text.isBlank()) return
        val existing = dao.findByContent(text)
        if (existing != null) {
            dao.updateTimestamp(existing.id, System.currentTimeMillis())
        } else {
            dao.upsert(ClipboardEntity(content = text, isPinned = false))
        }
        val pinnedCount = dao.countPinned()
        val maxUnpinned = (MAX_ITEMS - pinnedCount).coerceAtLeast(0)
        dao.trimUnpinned(maxUnpinned)
    }

    suspend fun togglePin(item: ClipboardEntity) {
        dao.setPinned(item.id, !item.isPinned)
    }

    suspend fun deleteById(id: Long) {
        dao.deleteById(id)
    }

    suspend fun clearUnpinned() {
        dao.clearUnpinned()
    }

    companion object {
        const val MAX_ITEMS = 40
    }
}
