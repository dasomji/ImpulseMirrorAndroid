package io.github.dasomji.impulsemirror.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material3.Icon
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.dasomji.impulsemirror.domain.MirrorStyle
import io.github.dasomji.impulsemirror.ui.theme.Im
import io.github.dasomji.impulsemirror.ui.theme.ImType
import io.github.dasomji.impulsemirror.ui.theme.Space

/** A small phone showing what a mirror style looks like when the app opens (iOS `MirrorStyleArt`). */
@Composable
fun MirrorStyleArt(style: MirrorStyle, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier
            .size(width = 120.dp, height = 240.dp)
            .clearAndSetSemantics {}
            .background(Im.colors.surface, shape)
            .border(1.5.dp, Im.colors.textPrimary, shape)
            .padding(horizontal = 10.dp, vertical = 12.dp)
    ) {
        Column(
            Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(Modifier.padding(bottom = 6.dp).size(width = 26.dp, height = 3.dp).background(Im.colors.textTertiary, CircleShape))
            when (style) {
                MirrorStyle.Screen -> {
                    Line(0.88f)
                    Line(0.72f)
                    Line(0.42f)
                    Spacer(Modifier.weight(2f))
                    Box(Modifier.size(46.dp).background(Im.colors.chip, CircleShape))
                    Spacer(Modifier.weight(1f))
                }
                MirrorStyle.Smart -> {
                    // The screen once a day, faded; a notification after the screen was off.
                    Banner()
                    Spacer(Modifier.height(10.dp))
                    Line(0.88f, Im.colors.textTertiary)
                    Line(0.72f, Im.colors.textTertiary)
                    Line(0.42f, Im.colors.textTertiary)
                    Spacer(Modifier.weight(1f))
                    Text("1× a day", style = ImType.caption, color = Im.colors.textSecondary)
                    Spacer(Modifier.height(6.dp))
                }
                MirrorStyle.Notification -> {
                    Banner()
                    Spacer(Modifier.weight(1f))
                }
                MirrorStyle.Count -> {
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Outlined.Block, contentDescription = null, tint = Im.colors.textTertiary, modifier = Modifier.size(38.dp))
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun Line(fraction: Float, color: androidx.compose.ui.graphics.Color = Im.colors.textPrimary) {
    Box(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth(fraction).height(6.dp).background(color, CircleShape))
    }
}

@Composable
private fun Banner() {
    val shape = RoundedCornerShape(10.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .background(Im.colors.surfaceRaised, shape)
            .border(1.5.dp, Im.colors.textPrimary, shape)
            .padding(7.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(Modifier.size(14.dp).background(Im.colors.textPrimary, RoundedCornerShape(4.dp)))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Bar(34.dp, Im.colors.textPrimary)
            Box(Modifier.fillMaxWidth().height(4.dp).background(Im.colors.textTertiary, CircleShape))
        }
    }
}

@Composable
private fun Bar(width: Dp, color: androidx.compose.ui.graphics.Color) {
    Box(Modifier.width(width).height(4.dp).background(color, CircleShape))
}

/**
 * Preview, choice and explanation of a mirror style (iOS `StylePickerView` body): the art shows [picked],
 * a Smart switch sits above the segmented buttons for the other three, and the blurb says what it does for [app].
 * While Smart is on the three are disabled; switching it off returns to the one chosen last, or Standard.
 */
@Composable
fun MirrorStylePicker(app: String, picked: MirrorStyle, onPick: (MirrorStyle) -> Unit, modifier: Modifier = Modifier) {
    val smart = picked == MirrorStyle.Smart
    var fallback by rememberSaveable { mutableStateOf(if (smart) MirrorStyle.Default else picked) }
    val choices = MirrorStyle.entries - MirrorStyle.Smart
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Crossfade(picked, label = "style art") { MirrorStyleArt(it) }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = Space.l)
                .toggleable(value = smart, role = Role.Switch) { onPick(if (it) MirrorStyle.Smart else fallback) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m)
        ) {
            Column(Modifier.weight(1f)) {
                Text(MirrorStyle.Smart.label, style = ImType.label, color = Im.colors.textPrimary)
                Text("The screen once a day, then a notification", style = ImType.caption, color = Im.colors.textSecondary)
            }
            Switch(
                checked = smart,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(checkedTrackColor = Im.colors.textPrimary, checkedThumbColor = Im.colors.onInk)
            )
        }
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(top = Space.m)) {
            choices.forEachIndexed { i, style ->
                SegmentedButton(
                    selected = style == picked,
                    onClick = {
                        fallback = style
                        onPick(style)
                    },
                    enabled = !smart,
                    // No checkmark: the fill marks the choice, and the labels keep room for large text.
                    icon = {},
                    shape = SegmentedButtonDefaults.itemShape(i, choices.size),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = Im.colors.chip,
                        activeContentColor = Im.colors.onChip,
                        activeBorderColor = Im.colors.outline,
                        inactiveContainerColor = Im.colors.surface,
                        inactiveContentColor = Im.colors.textPrimary,
                        inactiveBorderColor = Im.colors.outline,
                        disabledInactiveContainerColor = Im.colors.surface,
                        disabledInactiveContentColor = Im.colors.textTertiary,
                        disabledInactiveBorderColor = Im.colors.outline
                    )
                ) {
                    // Shrinks rather than breaking a word when the text is large and the screen narrow.
                    Text(
                        style.label,
                        style = ImType.label,
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(minFontSize = 10.sp, maxFontSize = ImType.label.fontSize)
                    )
                }
            }
        }
        Crossfade(picked, label = "style blurb", modifier = Modifier.fillMaxWidth().padding(top = Space.l)) {
            Text(it.blurb(app), style = ImType.body, color = Im.colors.textSecondary, modifier = Modifier.fillMaxWidth())
        }
    }
}
