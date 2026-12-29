package io.github.rubenquadros.timetowish.server.wishes

import com.google.adk.kt.agents.Instruction
import com.google.adk.kt.agents.LlmAgent
import com.google.adk.kt.agents.ResumabilityConfig
import com.google.adk.kt.apps.App
import com.google.adk.kt.events.Event
import com.google.adk.kt.models.Gemini
import com.google.adk.kt.runners.InMemoryRunner
import com.google.adk.kt.sessions.SessionKey
import com.google.adk.kt.sessions.SessionService
import com.google.adk.kt.types.Content
import com.google.adk.kt.types.Part
import com.google.adk.kt.types.Schema
import com.google.adk.kt.types.Type
import com.google.adk.kt.workflow.*
import io.github.rubenquadros.timetowish.server.ai.getGeminiConfig
import io.github.rubenquadros.timetowish.server.core.Response
import io.github.rubenquadros.timetowish.server.wishes.model.defaultRejectionResponse
import io.github.rubenquadros.timetowish.server.wishes.model.toWishInputValidation
import io.github.rubenquadros.timetowish.server.wishes.model.wishInputInstruction
import io.github.rubenquadros.timetowish.server.wishes.model.wishInstruction
import kotlinx.coroutines.flow.onEach
import org.koin.core.annotation.Single
import java.util.LinkedHashMap

internal interface WishesService {
    suspend fun generateContent(query: String, userId: String, sessionId: String): Response
}

@Single
internal class WishServiceImpl(
    private val sessionService: SessionService
) : WishesService {

    override suspend fun generateContent(query: String, userId: String, sessionId: String): Response {

        var latestFinalEvent: Event? = null

        val sessionEvents = sessionService.listEvents(
            key = SessionKey(appName = WISH_APP, userId = userId, id = sessionId)
        )

        val previousEvents = sessionEvents.events

        val workflow = getWishWorkflow(previousEvents = previousEvents, userMessage = query)

        val isResumable = previousEvents.isNotEmpty()
        println("isResumable: $isResumable")
        val runner = InMemoryRunner(
            app = App(
                appName = WISH_APP,
                rootNode = workflow,
                resumabilityConfig = ResumabilityConfig(isResumable = isResumable)
            ),
            sessionService = sessionService
        )
        val newMessage = Content(parts = listOf(Part(text = query)))

        runner.runAsync(userId = userId, sessionId = sessionId, newMessage = newMessage)
            .onEach { event ->
                //log event
                println("wishes event:: $event")
            }.collect { event ->
                if (event.isFinalResponse && !(event.output as? String).isNullOrBlank()) {
                    latestFinalEvent = event
                }
            }

        val agentResponse = (latestFinalEvent?.output as? String).orEmpty()
        println("agent response: $agentResponse")

        return Response(data = agentResponse)
    }

    private fun getWishWorkflow(previousEvents: List<Event>, userMessage: String): Workflow {
        val config = getGeminiConfig()

        val wishInputInstruction = wishInputInstruction.replace(
            PREVIOUS_MESSAGES, previousEvents.ifEmpty { "None" }.toString()
        ).replace(CURRENT_QUERY, userMessage)

        val wishInstruction = wishInstruction.replace(
            PREVIOUS_MESSAGES, previousEvents.ifEmpty { "None" }.toString()
        ).replace(CURRENT_QUERY, userMessage)

        val inputCheckAgent = LlmAgent(
            name = "wish_input_validation",
            model = Gemini(name = config.model, apiKey = config.apiKey),
            instruction = Instruction(text = wishInputInstruction),
            outputSchema = Schema(
                type = Type.OBJECT,
                properties = mapOf(
                    IS_VALID_PARAM to Schema(
                        type = Type.BOOLEAN,
                        description = "True if the latest query should be routed to the wish generator."
                    ),
                    EXPLANATION_PARAM to Schema(
                        type = Type.STRING,
                        description = "Brief reason for the decision referencing the applicable guideline."
                    ),
                    REJECTION_RESPONSE_PARAM to Schema(
                        type = Type.STRING,
                        description = "Required fallback message when isValid is false (greeting, rejection, or ambiguity guidance); null when isValid is true.",
                        nullable = true
                    )
                ),
                required = listOf(IS_VALID_PARAM, EXPLANATION_PARAM),
            ),
        )

        val wishResponseAgent = LlmAgent(
            name = "wish",
            model = Gemini(name = config.model, apiKey = config.apiKey),
            instruction = Instruction(text = wishInstruction),
        )

        val wishGenerationWorkflow = node<String, String>(
            name = "wish_generation_workflow",
            rerunOnResume = true
        ) { context, query ->
            val inputValidation = (context.runNode(
                node = inputCheckAgent, nodeInput = query
            ) as LinkedHashMap<String, Any?>).toWishInputValidation()

            if (!inputValidation.isValid) {
                inputValidation.rejectionOrGreetingResponse ?: defaultRejectionResponse
            } else {
                context.runNode(
                    node = wishResponseAgent, nodeInput = query
                ) as String
            }
        }

        return workflow("root_wish_generation") {
            Start then wishGenerationWorkflow
        }
    }
}

private const val WISH_APP = "wish_app"
private const val PREVIOUS_MESSAGES = "{previous_messages}"
private const val CURRENT_QUERY = "{current_query}"
private const val IS_VALID_PARAM = "isValid"
private const val EXPLANATION_PARAM = "explanation"
private const val REJECTION_RESPONSE_PARAM = "rejectionOrGreetingResponse"