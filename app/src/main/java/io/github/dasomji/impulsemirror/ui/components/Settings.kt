package io.github.dasomji.impulsemirror.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import io.github.dasomji.impulsemirror.ui.theme.Dimens
import io.github.dasomji.impulsemirror.ui.theme.Im
import io.github.dasomji.impulsemirror.ui.theme.ImType
import io.github.dasomji.impulsemirror.ui.theme.Space

/** A labelled group of rows on a raised card (the iOS grouped Form, on the paper ground). */
@Composable
fun SettingsSection(title: String?, modifier: Modifier = Modifier, footer: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().padding(top = Space.l)) {
        if (title != null) SectionLabel(title, modifier = Modifier.padding(start = Space.xs, bottom = Space.s))
        ImCard(content = content)
        if (footer != null) {
            Text(
                footer,
                style = ImType.caption,
                color = Im.colors.textSecondary,
                modifier = Modifier.padding(start = Space.xs, end = Space.xs, top = Space.s)
            )
        }
    }
}

@Composable
fun SettingsRow(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    subtitle: String? = null,
    tint: Color = Im.colors.textPrimary,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 56.dp)
            .padding(horizontal = Space.m, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m)
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = ImType.body, color = tint)
            if (subtitle !=
                null
            ) {
                Text(subtitle, style = ImType.caption.copy(fontSize = ImType.caption.fontSize * 1.08f), color = Im.colors.textSecondary)
            }
        }
        trailing?.invoke()
    }
}

/** Divider for settings rows with a leading icon. */
@Composable
fun SettingsDivider() = CardDivider(inset = Dimens.gutter + 22.dp + Space.m)
