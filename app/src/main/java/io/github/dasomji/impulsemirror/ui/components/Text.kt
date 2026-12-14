package io.github.dasomji.impulsemirror.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import io.github.dasomji.impulsemirror.ui.theme.Im
import io.github.dasomji.impulsemirror.ui.theme.ImType

/** Section label: muted by default, strong for a mirror's own sections. */
@Composable
fun SectionLabel(title: String, modifier: Modifier = Modifier, strong: Boolean = false) {
    Text(
        title,
        style = ImType.label,
        color = if (strong) Im.colors.textPrimary else Im.colors.textSecondary,
        modifier = modifier.fillMaxWidth().semantics { heading() }
    )
}

/** The headline sentence that opens a stats screen, numbers emphasised. */
@Composable
fun StatHeadline(text: String, modifier: Modifier = Modifier) {
    Text(
        emphasizingNumbers(text),
        style = ImType.headline,
        color = Im.colors.textPrimary.copy(alpha = 0.75f),
        modifier = modifier.fillMaxWidth()
    )
}

private val numberPattern = Regex("""\d+(?:am|pm)?""")

/** Bold digits inside a sentence (iOS `emphasizingNumbers`). */
fun emphasizingNumbers(s: String): AnnotatedString = buildAnnotatedString {
    var rest = 0
    for (match in numberPattern.findAll(s)) {
        append(s.substring(rest, match.range.first))
        pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
        append(match.value)
        pop()
        rest = match.range.last + 1
    }
    append(s.substring(rest))
}
