package io.github.rubenquadros.timetowish.server.wishes

import io.github.rubenquadros.timetowish.server.ai.Content
import io.github.rubenquadros.timetowish.server.utils.getUserId
import io.ktor.server.request.receive
import io.ktor.server.resources.post
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import kotlinx.serialization.Serializable
import org.koin.ktor.ext.inject

internal fun Route.wishesRoute() {

    val wishesService by inject<WishesService>()

    post<GenerateWish> {
        val body = call.receive<WishesRequest>()
        val response = wishesService.generateContent(
            userId = call.getUserId(),
            sessionId = body.sessionId,
            query = body.query
        )

        call.respond(status = response.status, message = response.data)
    }
}

@Serializable
data class WishesRequest(
    val query: String,
    val sessionId: String
)