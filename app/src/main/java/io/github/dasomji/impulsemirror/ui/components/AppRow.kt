package io.github.dasomji.impulsemirror.ui.components

import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import io.github.dasomji.impulsemirror.ui.theme.Dimens
import io.github.dasomji.impulsemirror.ui.theme.Im
import io.github.dasomji.impulsemirror.ui.theme.ImType
import io.github.dasomji.impulsemirror.ui.theme.Space

/**
 * The app's real launcher icon when Android gives us one (iOS cannot, so it draws a sand monogram),
 * falling back to the monogram chip.
 */
@Composable
fun AppAvatar(name: String, icon: Drawable?, size: androidx.compose.ui.unit.Dp = Dimens.chipSize) {
    val bitmap = remember(icon) { icon?.toBitmap(width = 144, height = 144)?.asImageBitmap() }
    if (bitmap != null) {
        Image(bitmap, contentDescription = null, modifier = Modifier.size(size).clip(RoundedCornerShape(12.dp)))
    } else {
        Box(
            Modifier.size(size).clip(RoundedCornerShape(12.dp)).background(Im.colors.chip),
            contentAlignment = Alignment.Center
        ) {
            Text(name.take(1).uppercase(), style = ImType.label, color = Im.colors.onChip)
        }
    }
}

enum class RowAccessory { Chevron, None }

/** A card row: avatar, name, detail, chevron (iOS `AppRow`). */
@Composable
fun AppRow(
    name: String,
    icon: Drawable?,
    modifier: Modifier = Modifier,
    detail: String? = null,
    subtitle: String? = null,
    accessory: RowAccessory = RowAccessory.Chevron,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = Dimens.rowHeight)
            .padding(horizontal = Space.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.m)
    ) {
        AppAvatar(name, icon)
        Column(Modifier.weight(1f).padding(vertical = Space.s)) {
            Text(name, style = ImType.body, color = Im.colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Text(subtitle, style = ImType.caption, color = Im.colors.textSecondary, maxLines = 2)
            }
        }
        if (detail != null) {
            Text(detail, style = ImType.body, color = Im.colors.textSecondary, maxLines = 1)
        }
        trailing?.invoke()
        if (accessory == RowAccessory.Chevron) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = Im.colors.textTertiary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun AddMirrorRow(onClick: () -> Unit) =
    AddRow("Add a mirror", onClickLabel = "Choose an app or website to reflect on before opening", onClick = onClick)

/** A row that adds something: an icon on a chip, aligned with the avatars around it. */
@Composable
fun AddRow(
    label: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Filled.Add,
    onClickLabel: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier
            .fillMaxWidth()
            .clickable(onClickLabel = onClickLabel, onClick = onClick)
            .heightIn(min = Dimens.rowHeight)
            .padding(horizontal = Space.m),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(Dimens.chipSize).clip(RoundedCornerShape(12.dp)).background(Im.colors.chip),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Im.colors.onChip)
        }
        Spacer(Modifier.width(Space.m))
        Text(label, style = ImType.body, color = Im.colors.textSecondary)
    }
}
