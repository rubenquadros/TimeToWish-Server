package io.github.rubenquadros.timetowish.server.cards

import com.google.adk.kt.agents.BaseAgent
import com.google.adk.kt.agents.Instruction
import com.google.adk.kt.agents.LlmAgent
import com.google.adk.kt.models.Gemini
import com.google.adk.kt.runners.InMemoryRunner
import com.google.adk.kt.sessions.InMemorySessionService
import com.google.adk.kt.types.Schema
import com.google.adk.kt.types.Type
import io.github.rubenquadros.timetowish.server.ai.getGeminiConfig
import io.github.rubenquadros.timetowish.server.cards.model.CardUserInputValidation
import io.github.rubenquadros.timetowish.server.cards.model.CardsResponse
import io.github.rubenquadros.timetowish.server.cards.model.ImageResponse
import io.github.rubenquadros.timetowish.server.cards.model.cardInputInstruction
import io.github.rubenquadros.timetowish.server.core.Response
import io.github.rubenquadros.timetowish.server.core.json
import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.http.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onEach
import kotlinx.serialization.json.Json
import org.koin.core.annotation.Named
import org.koin.core.annotation.Single
import kotlin.uuid.Uuid

internal interface CardsService {
    suspend fun getCards(query: String?, page: Int?, limit: Int?): Response
}

@Single
internal class CardsServiceImpl(
    @Named("unsplash") private val unsplashClient: HttpClient,
    private val globalJson: Json = json
) : CardsService {

    private val agent by lazy { getCardValidationAgent() }

    override suspend fun getCards(
        query: String?,
        page: Int?,
        limit: Int?
    ): Response {
        //check user query | TODO::evaluate if this should be called on every page
        if (query != null && (page == null || page == 1)) {
            val sessionService = InMemorySessionService()
            val runner = InMemoryRunner(agent = agent, sessionService = sessionService)
            val newMessage = com.google.adk.kt.types.Content(parts = listOf(com.google.adk.kt.types.Part(text = query)))
            val agentResponse = runner.runAsync(
                userId = Uuid.random().toString(), sessionId = Uuid.random().toString(), newMessage = newMessage
            ).onEach { event ->
                //log event
                println("card query event:: $event")
            }.first { it.isFinalResponse }

            val rawJson = agentResponse.contentText(" ").trim()
            println("card query response:: $rawJson")
            val userInputValidation = globalJson.decodeFromString<CardUserInputValidation>(rawJson)

            if (!userInputValidation.isValid) {
                return Response(
                    status = HttpStatusCode.OK,
                    data = CardsResponse(
                        queryRejected = true,
                        results = null
                    )
                )
            }
        }

        //call unsplash api to get the cards
        val unsplashResponse = unsplashClient.get {
            url {
                appendPathSegments("/photos")
                parameters.apply {
                    append("query", query ?: "happy birthday")
                    append("page", page?.toString() ?: "1")
                    append("per_page", limit?.toString() ?: "20")
                }
            }
        }.body<List<ImageResponse>>()

        return Response(
            status = HttpStatusCode.OK,
            data = CardsResponse(
                queryRejected = false,
                results = unsplashResponse
            )
        )
    }

    private fun getCardValidationAgent(): BaseAgent {
        val config = getGeminiConfig()

        return LlmAgent(
            name = "card_input_validation",
            model = Gemini(
                name = config.model,
                apiKey = config.apiKey
            ),
            instruction = Instruction(text = cardInputInstruction),
            outputSchema = Schema(
                type = Type.OBJECT,
                properties = mapOf(IS_VALID_PARAM to Schema(type = Type.BOOLEAN), EXPLANATION_PARAM to Schema(type = Type.STRING)),
                required = listOf(IS_VALID_PARAM, EXPLANATION_PARAM)
            ),
            includeContents = LlmAgent.IncludeContents.NONE,
        )
    }
}

private const val IS_VALID_PARAM = "isValid"
private const val EXPLANATION_PARAM = "explanation"