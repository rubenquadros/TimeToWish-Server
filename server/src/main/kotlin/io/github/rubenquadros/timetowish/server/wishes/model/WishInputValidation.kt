package io.github.rubenquadros.timetowish.server.wishes.model

import kotlinx.serialization.Serializable

@Serializable
data class WishInputValidation(
    val isValid: Boolean,
    val explanation: String,
    val rejectionOrGreetingResponse: String? = null,
)

fun LinkedHashMap<String, Any?>.toWishInputValidation(): WishInputValidation = WishInputValidation(
    isValid = this["isValid"] as? Boolean ?: false,
    explanation = this["explanation"] as? String ?: "",
    rejectionOrGreetingResponse = if (this["rejectionOrGreetingResponse"] is String) this["rejectionOrGreetingResponse"] as? String else null,
)