package io.github.rubenquadros.timetowish.db.agent

import com.google.cloud.firestore.DocumentSnapshot
import com.google.cloud.firestore.Firestore
import io.github.rubenquadros.timetowish.db.await
import io.github.rubenquadros.timetowish.db.internal.AgentConstants.SESSIONS
import io.github.rubenquadros.timetowish.db.internal.AgentConstants.WISHES
import io.github.rubenquadros.timetowish.db.internal.mappers.toAgentSession
import io.github.rubenquadros.timetowish.db.internal.mappers.toFirestoreTimestamp
import io.github.rubenquadros.timetowish.db.model.AgentSession
import io.github.rubenquadros.timetowish.db.model.WriteResponse
import org.koin.core.annotation.Single
import kotlin.time.Instant

@Single
class AgentStorageImpl(private val firestore: Firestore) : AgentStorage {

    override suspend fun createSession(userId: String, sessionId: String, updatedAt: Instant): WriteResponse {
        val data = mapOf(
            "events" to "",
            "lastUpdatedAt" to updatedAt.toFirestoreTimestamp()
        )
        firestore.collection(WISHES).document(userId)
            .collection(SESSIONS).document(sessionId).set(data).await()

        return WriteResponse
    }

    override suspend fun getSession(
        userId: String,
        sessionId: String
    ): AgentSession? {
        val snapshot = firestore.collection(WISHES).document(userId)
            .collection(SESSIONS).document(sessionId).get()

        return snapshot.await().data?.toAgentSession(sessionId)
    }

    override suspend fun deleteSession(
        userId: String,
        sessionId: String
    ): WriteResponse {
        firestore.collection(WISHES).document(userId)
            .collection(SESSIONS).document(sessionId).delete().await()

        return WriteResponse
    }

    override suspend fun getAllSessions(userId: String): List<AgentSession> {
        return firestore.collection(WISHES).document(userId)
            .collection(SESSIONS).listDocuments().mapNotNull { document ->
                val documentSnapshot: DocumentSnapshot = document.get().await()
                documentSnapshot.data?.toAgentSession(document.id)
            }
    }

    override suspend fun getSessionEvents(
        userId: String,
        sessionId: String
    ): List<String>? {
        val snapshot = firestore.collection(WISHES).document(userId)
            .collection(SESSIONS).document(sessionId).get().await()

        return snapshot.data?.get("events") as? List<String>
    }

    override suspend fun addEventToSession(
        userId: String,
        sessionId: String,
        updatedAt: Instant,
        event: String
    ): WriteResponse {
        val currentList = getSessionEvents(userId, sessionId)

        val data = mapOf(
            "events" to (currentList?.plus(event).orEmpty()),
            "lastUpdatedAt" to updatedAt.toFirestoreTimestamp()
        )

        println("data:: $data")

        firestore.collection(WISHES).document(userId)
            .collection(SESSIONS).document(sessionId).set(data).await()

        return WriteResponse
    }
}