package io.github.rubenquadros.timetowish.server.cards.model

internal const val cardInputInstruction =
    """
    Analyze the user's search query to determine if it is related to celebratory events (e.g., birthdays, anniversaries, congratulations, celebrations, parties, or festive occasions).

    Guidelines:

    If the query is clearly celebratory (e.g., "birthday cake," "anniversary flowers," "happy new year"), output "YES".

    If the query is neutral but can be used for celebrations (e.g., "flowers," "balloons," "greeting card"), output "YES".

    If the query is unrelated to celebrations (e.g., "cars," "mountains," "office desk"), output "NO".

    If the query is ambiguous, lean toward "NO" to restrict non-celebratory searches.
    """.trimIndent()