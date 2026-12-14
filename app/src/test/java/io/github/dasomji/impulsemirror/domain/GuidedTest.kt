package io.github.dasomji.impulsemirror.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Ported from upstream GuidedReflectionTests.swift. */
class GuidedTest {
    @Test
    fun composesASentenceFromChosenClauses() {
        val answers = GuidedAnswers().choose(1).choose(3).choose(1)
        assertTrue(answers.isComplete)
        assertEquals(
            "I opened Reddit without meaning to. Right now I am killing time. I feel bad about this reach.",
            answers.sentence("Reddit")
        )
    }

    @Test
    fun somethingElseContributesNoClause() {
        assertEquals("I opened Reddit on purpose.", GuidedAnswers().choose(0).choose(4).sentence("Reddit"))
    }

    @Test
    fun backClearsTheLastAnswer() {
        val answers = GuidedAnswers().choose(0).back()
        assertEquals(0, answers.step)
        assertNull(answers.sentence("Reddit"))
    }

    @Test
    fun inputMethodTruthTable() {
        assertEquals(InputMethod.Buttons, InputMethod.resolve(voice = false, keyboard = false, guided = true))
        assertEquals(InputMethod.Spoken, InputMethod.resolve(voice = true, keyboard = false, guided = false))
        assertEquals(InputMethod.Typed, InputMethod.resolve(voice = false, keyboard = true, guided = false))
        assertEquals(InputMethod.Typed, InputMethod.resolve(voice = false, keyboard = false, guided = false))
        assertEquals(InputMethod.Mixed, InputMethod.resolve(voice = true, keyboard = true, guided = false))
        assertEquals(InputMethod.Mixed, InputMethod.resolve(voice = false, keyboard = true, guided = true))
    }

    @Test
    fun promptCopyMatchesUpstream() {
        assertEquals("What impulse brought you to Reddit just now?", ReflectionCopy.prompt("Reddit"))
        assertEquals("You've reached for Reddit 1 time today.", ReflectionCopy.reachedToday("Reddit", 1))
        assertEquals("Are you opening Reddit on purpose?", GuidedScript.standard[0].promptText("Reddit"))
    }
}
