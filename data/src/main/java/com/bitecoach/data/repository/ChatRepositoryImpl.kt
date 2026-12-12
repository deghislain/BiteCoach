package com.bitecoach.data.repository

import com.bitecoach.data.local.dao.ChatMessageDao
import com.bitecoach.data.local.entity.ChatMessageEntity
import com.bitecoach.domain.model.CoachMessage
import com.bitecoach.domain.repository.ChatRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatRepositoryImpl @Inject constructor(
    private val dao: ChatMessageDao,
) : ChatRepository {

    override suspend fun save(message: CoachMessage) {
        dao.insert(message.toEntity())
    }

    override suspend fun getRecentForGroq(userId: String, limit: Int): List<CoachMessage> =
        dao.getRecent(userId, limit).map { it.toDomain() }

    override fun observeAll(userId: String): Flow<List<CoachMessage>> =
        dao.observeAll(userId).map { list -> list.map { it.toDomain() } }

    override suspend fun count(userId: String): Int =
        dao.countForUser(userId)

    override suspend fun trimToHardLimit(userId: String) {
        dao.trimToNewest(userId, ChatRepository.HARD_LIMIT)
    }

    override suspend fun deleteAll(userId: String) {
        dao.deleteAll(userId)
    }

    // ── Mappers ───────────────────────────────────────────────────────────────

    private fun ChatMessageEntity.toDomain() = CoachMessage(
        id        = id,
        userId    = userId,
        role      = role,
        content   = content,
        timestamp = timestamp,
    )

    private fun CoachMessage.toEntity() = ChatMessageEntity(
        id        = id,
        userId    = userId,
        role      = role,
        content   = content,
        timestamp = timestamp,
    )
}
