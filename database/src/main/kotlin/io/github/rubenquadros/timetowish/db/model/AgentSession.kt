package io.github.rubenquadros.timetowish.db.model

import kotlin.time.Instant

data class AgentSession(
    val sessionId: String,
    val updatedAt: Instant,
    val events: List<String>
)
