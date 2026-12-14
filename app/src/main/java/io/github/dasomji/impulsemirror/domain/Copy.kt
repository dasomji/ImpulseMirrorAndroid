package io.github.dasomji.impulsemirror.domain

/** The reflection screen's own words, in one place (iOS `QuickReflectionCopy`). */
object ReflectionCopy {
    fun prompt(app: String) = "What impulse brought you to $app just now?"

    /** Lowercase on purpose: a placeholder that sentence-cases itself reads as an instruction. */
    const val PLACEHOLDER = "type freely, this is just for you"

    fun reachedToday(app: String, n: Int) = "You've reached for $app $n time${if (n == 1) "" else "s"} today."
}

data class GuidedOption(val label: String, val clause: String?)

data class GuidedQuestion(val prompt: String, val options: List<GuidedOption>) {
    fun promptText(appName: String) = prompt.replace(GuidedScript.APP_TOKEN, appName)
}

/** The guided drawer's three questions (iOS `GuidedScript.standard`). */
object GuidedScript {
    const val APP_TOKEN = "￼"

    val standard = listOf(
        GuidedQuestion(
            "Are you opening $APP_TOKEN on purpose?",
            listOf(
                GuidedOption("Yes", "I opened $APP_TOKEN on purpose."),
                GuidedOption("No", "I opened $APP_TOKEN without meaning to.")
            )
        ),
        GuidedQuestion(
            "Where are you up to right now?",
            listOf(
                GuidedOption("Research", "Right now I am looking something up."),
                GuidedOption("A specific task", "Right now I am in the middle of something."),
                GuidedOption("Relaxing", "Right now I am chilling."),
                GuidedOption("Killing time", "Right now I am killing time."),
                GuidedOption("Something else", null)
            )
        ),
        GuidedQuestion(
            "How do you feel about this reach?",
            listOf(
                GuidedOption("Good", "I feel good about this reach."),
                GuidedOption("Bad", "I feel bad about this reach."),
                GuidedOption("Neutral", "I don't feel much either way about it.")
            )
        )
    )
}

/** Progress through the guided questions; immutable so Compose state stays simple. */
data class GuidedAnswers(
    val script: List<GuidedQuestion> = GuidedScript.standard,
    val step: Int = 0,
    val chosen: List<Int?> = List(script.size) { null }
) {
    val isComplete get() = step >= script.size
    val canGoBack get() = step > 0
    val current: GuidedQuestion? get() = script.getOrNull(step)

    fun choose(option: Int): GuidedAnswers {
        val question = current ?: return this
        if (option !in question.options.indices) return this
        return copy(step = step + 1, chosen = chosen.toMutableList().also { it[step] = option })
    }

    fun back(): GuidedAnswers {
        if (!canGoBack) return this
        return copy(step = step - 1, chosen = chosen.toMutableList().also { it[step - 1] = null })
    }

    fun sentence(appName: String): String? {
        val clauses = script.zip(chosen).mapNotNull { (q, i) ->
            if (i == null) null else q.options.getOrNull(i)?.clause?.replace(GuidedScript.APP_TOKEN, appName)
        }
        return clauses.takeIf { it.isNotEmpty() }?.joinToString(" ")
    }
}
