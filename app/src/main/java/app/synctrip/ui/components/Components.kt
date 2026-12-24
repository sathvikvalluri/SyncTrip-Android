/*
 Shared pieces used by every screen: cards, pill and text buttons, caps
 labels, avatars, detail rows and row groups, dashed borders, empty states.
 */
package app.synctrip.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.synctrip.model.ActivityType
import app.synctrip.ui.theme.St

// Outline glyphs, as in the Figma type tiles
val ActivityType.icon: ImageVector
    get() = when (this) {
        ActivityType.FLIGHT -> Icons.Outlined.Flight
        ActivityType.FOOD -> Icons.Outlined.Restaurant
        ActivityType.TRANSPORT -> Icons.Outlined.DirectionsBus
        ActivityType.HOTEL -> Icons.Outlined.Hotel
        ActivityType.CUSTOM -> Icons.Outlined.StarOutline
    }

// Soft card shadow on its own, for shapes that set their own fill
fun Modifier.cardShadow(shape: Shape): Modifier =
    shadow(elevation = 3.dp, shape = shape, ambientColor = St.shadow, spotColor = St.shadow)

// White rounded card with the soft shadow used across the design
fun Modifier.stCard(radius: Dp = 16.dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return cardShadow(shape).clip(shape).background(St.surface)
}

// Dashed outline, e.g. free slots and activities waiting for approval
fun Modifier.dashedBorder(color: Color, radius: Dp, width: Dp = 1.5.dp): Modifier = drawBehind {
    val stroke = width.toPx()
    drawRoundRect(
        color = color,
        topLeft = androidx.compose.ui.geometry.Offset(stroke / 2, stroke / 2),
        size = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
        cornerRadius = CornerRadius(radius.toPx()),
        style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()))),
    )
}

// Full-width 52 dp pill button. Filled = dark green, otherwise white with green text.
@Composable
fun PillButton(text: String, filled: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .then(if (filled) Modifier else Modifier.cardShadow(CircleShape))
            .clip(CircleShape)
            .background(if (filled) St.forest else St.surface)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (filled) St.onAccent else St.forest, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    }
}

// 44 dp text-only button, e.g. "Delete activity" in danger red
@Composable
fun StTextButton(text: String, modifier: Modifier = Modifier, color: Color = St.forest, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = modifier.fillMaxWidth().heightIn(min = 44.dp)) {
        Text(text, color = color, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
    }
}

// Small all-caps section label, e.g. "NOTES"
@Composable
fun CapsLabel(text: String, modifier: Modifier = Modifier, color: Color = St.muted) {
    Text(
        text.uppercase(), modifier = modifier, color = color,
        fontSize = 12.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.72.sp,
    )
}

// Round initial badge for a trip member
@Composable
fun Avatar(initial: String, color: Color, size: Dp = 28.dp, border: Color = St.surface) {
    Box(
        Modifier.size(size).clip(CircleShape).background(color).border(2.dp, border, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(initial, color = St.ink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

// 44 dp white circle holding an icon (back / more buttons)
@Composable
fun CircleIcon(icon: ImageVector, contentDescription: String, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).cardShadow(CircleShape).clip(CircleShape).background(St.surface)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, tint = St.ink, modifier = Modifier.size(20.dp))
    }
}

// Thin divider inside a card, inset from the left
@Composable
fun Hairline(start: Dp = 16.dp) {
    Box(Modifier.padding(start = start).fillMaxWidth().height(1.dp).background(St.line))
}

// One row inside a RowGroup: muted label on the left, value on the right
@Composable
fun DetailRow(
    label: String,
    showsChevron: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(start = 16.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(label, color = St.muted, fontSize = 16.sp, maxLines = 1)
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { trailing() }
        if (showsChevron) {
            Icon(Icons.Outlined.ChevronRight, null, tint = St.muted, modifier = Modifier.size(18.dp))
        }
    }
}

// Row with a plain text value
@Composable
fun DetailRow(
    label: String,
    value: String,
    valueColor: Color = St.ink,
    emphasized: Boolean = false,
    showsChevron: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    DetailRow(label, showsChevron, onClick) {
        Text(
            value, color = valueColor, fontSize = 16.sp,
            fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End,
        )
    }
}

// White card that stacks rows with a hairline divider between them
@Composable
fun RowGroup(rows: List<@Composable () -> Unit>, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().stCard()) {
        rows.forEachIndexed { index, row ->
            if (index > 0) Hairline()
            row()
        }
    }
}

// Icon, title, message and an optional action, for empty and error states
@Composable
fun EmptyState(icon: ImageVector, title: String, message: String, actionLabel: String? = null, onAction: () -> Unit = {}) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(icon, null, tint = St.muted, modifier = Modifier.size(36.dp))
        Text(title, color = St.ink, fontSize = 18.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Text(message, color = St.muted, fontSize = 14.sp, textAlign = TextAlign.Center)
        if (actionLabel != null) {
            Spacer(Modifier.height(4.dp))
            TextButton(onClick = onAction) {
                Text(actionLabel, color = St.forest, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// Screen title row used by the form screens: centred title, text button on the left
@Composable
fun FormHeader(title: String, leading: String, enabled: Boolean = true, onLeading: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 12.dp)) {
        Text(
            title, color = St.ink, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.align(Alignment.Center),
        )
        TextButton(onClick = onLeading, enabled = enabled, modifier = Modifier.align(Alignment.CenterStart)) {
            Text(leading, color = St.forest, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        }
    }
}

// Small spacer helper for rows
@Composable
fun HGap(width: Dp) = Spacer(Modifier.width(width))
