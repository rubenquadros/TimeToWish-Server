package io.github.rubenquadros.timetowish.server.wishes

import com.google.adk.kt.annotations.FrameworkInternalApi
import com.google.adk.kt.events.Event
import com.google.adk.kt.serialization.adkJson
import com.google.adk.kt.sessions.*
import io.github.rubenquadros.timetowish.db.agent.AgentStorage
import org.koin.core.annotation.Single
import kotlin.time.Clock

@Single
@OptIn(FrameworkInternalApi::class)
class FirestoreSessionService(
    private val agentStorage: AgentStorage,
) : SessionService {

    override suspend fun createSession(
        key: SessionKey,
        state: Map<String, Any>?
    ): Session {
        val updatedAt = Clock.System.now()
        agentStorage.createSession(
            userId = key.userId,
            sessionId = key.id.orEmpty(),
            updatedAt = updatedAt
        )

        return Session(key = key, lastUpdateTime = updatedAt)
    }

    override suspend fun getSession(
        key: SessionKey,
        config: GetSessionConfig?
    ): Session? {
        return agentStorage.getSession(userId = key.userId, sessionId = key.id.orEmpty())?.let { session ->

            val events = session.events.map {
                adkJson.decodeFromString<Event>(it)
            }

            Session(
                key = key,
                lastUpdateTime = session.updatedAt,
                events = events.toMutableList()
            )
        }
    }

    override suspend fun listSessions(
        appName: String,
        userId: String
    ): ListSessionsResponse {
        val sessions = agentStorage.getAllSessions(userId = userId)

        return ListSessionsResponse(
            sessions = sessions.map { agentSession ->
                val events = agentSession.events.map {
                    adkJson.decodeFromString<Event>(it)
                }
                Session(
                    key = SessionKey(appName = appName, userId = userId, id = agentSession.sessionId),
                    events = events.toMutableList(),
                    lastUpdateTime = agentSession.updatedAt
                )
            }
        )
    }

    override suspend fun deleteSession(key: SessionKey) {
        agentStorage.deleteSession(userId = key.userId, sessionId = key.id.orEmpty())
    }

    override suspend fun listEvents(key: SessionKey): ListEventsResponse {
        val events = agentStorage.getSessionEvents(
            userId = key.userId, sessionId = key.id.orEmpty(),
        )?.map { adkJson.decodeFromString<Event>(it) }.orEmpty()

        return ListEventsResponse(events = events)
    }

    override suspend fun appendEvent(
        session: Session,
        event: Event
    ): Event {
        val agentEvent = super.appendEvent(session, event)
        val eventRaw = adkJson.encodeToString(Event.serializer(), event)

        agentStorage.addEventToSession(
            userId = session.key.userId, sessionId = session.key.id.orEmpty(),
            event = eventRaw,
            updatedAt = Clock.System.now()
        )
        return agentEvent
    }
}