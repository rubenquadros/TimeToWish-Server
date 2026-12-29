package io.github.rubenquadros.timetowish.db.internal.mappers

import com.google.cloud.Timestamp
import io.github.rubenquadros.timetowish.db.model.AgentSession
import kotlin.time.Clock
import kotlin.time.Instant

internal fun Instant.toFirestoreTimestamp(): Timestamp =
    Timestamp.ofTimeSecondsAndNanos(epochSeconds, nanosecondsOfSecond)

internal fun Timestamp.toKotlinInstant(): Instant =
    Instant.fromEpochSeconds(seconds, nanos)

internal fun Map<String, Any>.toAgentSession(sessionId: String): AgentSession {
    return AgentSession(
        updatedAt = (this["lastUpdatedAt"] as? Timestamp)?.toKotlinInstant() ?: Clock.System.now(),
        events = (this["events"] as? List<String>).orEmpty(),
        sessionId = sessionId
    )
}