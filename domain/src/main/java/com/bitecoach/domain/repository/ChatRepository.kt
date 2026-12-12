package com.bitecoach.domain.repository

import com.bitecoach.domain.model.CoachMessage
import kotlinx.coroutines.flow.Flow

/**
 * Persistent storage for the coach's conversation history.
 *
 * Memory design:
 *  - Every user turn and assistant reply is saved here.
 *  - [getRecentForGroq] returns the last [limit] messages in chronological
 *    order, ready to be inserted into Groq's `messages` array.
 *  - [observeAll] streams the full history to the UI.
 *  - When the total count exceeds [HARD_LIMIT], [trimToHardLimit] is called
 *    to keep the table bounded.
 */
interface ChatRepository {

    companion object {
        /** Max turns sent to Groq in a single request (sliding context window). */
        const val CONTEXT_WINDOW = 20
        /** After this many stored messages, oldest ones are pruned. */
        const val HARD_LIMIT = 200
    }

    /** Persist a single message turn. */
    suspend fun save(message: CoachMessage)

    /**
     * Returns the [limit] most recent messages in ascending (chronological)
     * order — suitable for direct insertion into the Groq messages list.
     */
    suspend fun getRecentForGroq(userId: String, limit: Int = CONTEXT_WINDOW): List<CoachMessage>

    /** Full history as a reactive stream — drives the UI chat transcript. */
    fun observeAll(userId: String): Flow<List<CoachMessage>>

    /** Total stored message count for [userId]. */
    suspend fun count(userId: String): Int

    /** Prune messages beyond [HARD_LIMIT] keeping the newest ones. */
    suspend fun trimToHardLimit(userId: String)

    /** Delete all messages for a user (logout / account deletion). */
    suspend fun deleteAll(userId: String)
}
