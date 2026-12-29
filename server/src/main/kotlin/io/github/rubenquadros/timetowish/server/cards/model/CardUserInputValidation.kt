package io.github.rubenquadros.timetowish.server.cards.model

import kotlinx.serialization.Serializable

@Serializable
data class CardUserInputValidation(
    val isValid: Boolean,
    val explanation: String
)
