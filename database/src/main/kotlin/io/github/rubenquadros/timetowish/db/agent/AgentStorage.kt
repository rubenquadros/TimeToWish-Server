package io.github.rubenquadros.timetowish.db.agent

import io.github.rubenquadros.timetowish.db.model.AgentSession
import io.github.rubenquadros.timetowish.db.model.WriteResponse
import kotlin.time.Instant

interface AgentStorage {
    suspend fun createSession(
        userId: String, sessionId: String, updatedAt: Instant
    ): WriteResponse

    suspend fun getSession(userId: String, sessionId: String): AgentSession?

    suspend fun deleteSession(userId: String, sessionId: String): WriteResponse

    suspend fun getAllSessions(userId: String): List<AgentSession>

    suspend fun getSessionEvents(userId: String, sessionId: String): List<String>?

    suspend fun addEventToSession(
        userId: String,
        sessionId: String,
        updatedAt: Instant,
        event: String
    ): WriteResponse
}