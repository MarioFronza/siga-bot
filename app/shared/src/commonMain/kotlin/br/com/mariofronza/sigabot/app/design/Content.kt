package br.com.mariofronza.sigabot.app.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow

@Composable
fun Avatar(name: String, modifier: Modifier = Modifier, size: Dp = 48.dp) {
    val large = size > 48.dp
    Box(
        modifier.size(size).background(AgisTheme.colors.bgElevated, CircleShape).clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        val initial = name.trim().firstOrNull()?.uppercase()
        if (initial == null) Icon(AgisIcons.User, null, Modifier.size(if (large) 40.dp else 24.dp))
        else Text(initial, style = if (large) AgisTheme.type.display else AgisTheme.type.heading)
    }
}

@Composable
fun ListGroup(modifier: Modifier = Modifier, selectable: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().then(if (selectable) Modifier.selectableGroup() else Modifier).background(AgisTheme.colors.bgSurface, RoundedCornerShape(AgisRadius.md)).padding(vertical = AgisSpace.xs),
        content = content,
    )
}

@Composable
fun ListDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(AgisTheme.colors.bgSurfaceAlt))
}

@Composable
fun ListRow(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    value: String? = null,
    danger: Boolean = false,
    chevron: Boolean = false,
) {
    val colors = AgisTheme.colors
    val color = if (danger) colors.danger else colors.textPrimary
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).handCursor().clickable(role = Role.Button, onClick = onClick).padding(horizontal = AgisSpace.lg),
        horizontalArrangement = Arrangement.spacedBy(AgisSpace.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = color)
        Text(label, style = AgisTheme.type.body, color = color, modifier = Modifier.weight(1f))
        value?.let { Text(it, style = AgisTheme.type.label, color = colors.textSecondary) }
        if (chevron) Icon(AgisIcons.ChevronRight, null, tint = colors.textSecondary)
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, body: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Column(
        modifier.padding(horizontal = AgisSpace.xl, vertical = AgisSpace.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AgisSpace.lg),
    ) {
        Box(Modifier.size(72.dp).background(AgisTheme.colors.bgElevated, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, null, Modifier.size(32.dp), tint = AgisTheme.colors.textSecondary)
        }
        Text(title, style = AgisTheme.type.heading, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
        Text(body, style = AgisTheme.type.body, color = AgisTheme.colors.textSecondary, textAlign = TextAlign.Center)
        action?.invoke()
    }
}

@Composable
fun NotificationItem(message: String, announcement: Boolean, time: String, modifier: Modifier = Modifier, term: String? = null, onClick: (() -> Unit)? = null) {
    val colors = AgisTheme.colors
    val caption = listOfNotNull(term, time).joinToString(" · ")
    Row(
        modifier.fillMaxWidth().background(colors.bgSurface, RoundedCornerShape(AgisRadius.md))
            .then(if (onClick != null) Modifier.handCursor().clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(AgisSpace.lg).semantics(mergeDescendants = true) { },
        horizontalArrangement = Arrangement.spacedBy(AgisSpace.md),
    ) {
        NotificationIcon(announcement, 40.dp)
        Column(verticalArrangement = Arrangement.spacedBy(AgisSpace.xs)) {
            Text(message, style = AgisTheme.type.body)
            Text(caption, style = AgisTheme.type.caption, color = colors.textSecondary)
        }
    }
}

@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier, caption: String? = null, valueColor: Color = Color.Unspecified) {
    val colors = AgisTheme.colors
    Column(
        modifier.background(colors.bgSurface, RoundedCornerShape(AgisRadius.md)).semantics(mergeDescendants = true) { }.padding(AgisSpace.lg),
        verticalArrangement = Arrangement.spacedBy(AgisSpace.xs),
    ) {
        Text(label, style = AgisTheme.type.label, color = colors.textSecondary, maxLines = 1)
        Text(value, style = AgisTheme.type.display.copy(fontSize = 32.sp, lineHeight = 40.sp), color = valueColor, maxLines = 1)
        caption?.let { Text(it, style = AgisTheme.type.caption, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis) }
    }
}

@Composable
fun NotificationIcon(announcement: Boolean, size: Dp) {
    val colors = AgisTheme.colors
    Box(
        Modifier.size(size).background(if (announcement) colors.accentContainer else colors.infoContainer, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(if (announcement) AgisIcons.Megaphone else AgisIcons.Bell, null, Modifier.size(size / 2), tint = if (announcement) colors.accent else colors.info)
    }
}

enum class BadgeTone { Success, Danger, Warning, Info }

@Composable
fun StatusBadge(text: String, tone: BadgeTone, modifier: Modifier = Modifier) {
    val colors = AgisTheme.colors
    val (container, content) = when (tone) {
        BadgeTone.Success -> colors.successContainer to colors.success
        BadgeTone.Danger -> colors.dangerContainer to colors.danger
        BadgeTone.Warning -> colors.warningContainer to colors.warning
        BadgeTone.Info -> colors.infoContainer to colors.info
    }
    Text(
        text,
        style = AgisTheme.type.caption.copy(fontWeight = FontWeight.Medium),
        color = content,
        modifier = modifier.background(container, CircleShape).padding(horizontal = AgisSpace.md, vertical = AgisSpace.xs),
    )
}

@Composable
fun AgisBanner(title: String, body: String, actionLabel: String, onAction: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AgisTheme.colors
    Row(
        modifier.fillMaxWidth().background(colors.dangerContainer, RoundedCornerShape(AgisRadius.md))
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(horizontal = AgisSpace.lg, vertical = AgisSpace.md),
        horizontalArrangement = Arrangement.spacedBy(AgisSpace.md),
    ) {
        Icon(AgisIcons.Alert, null, Modifier.padding(top = 2.dp), tint = colors.danger)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = AgisTheme.type.label, color = colors.danger)
            Text(body, style = AgisTheme.type.label.copy(fontWeight = FontWeight.Normal))
            Text(
                actionLabel,
                style = AgisTheme.type.label,
                color = colors.textOnStatus,
                modifier = Modifier.padding(top = 6.dp).clip(RoundedCornerShape(AgisRadius.sm)).background(colors.danger)
                    .handCursor().clickable(role = Role.Button, onClick = onAction).heightIn(min = 32.dp)
                    .padding(horizontal = AgisSpace.md, vertical = 6.dp),
            )
        }
    }
}

@Composable
fun RadioRow(label: String, selected: Boolean, onClick: () -> Unit, description: String? = null) {
    val colors = AgisTheme.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = TouchTarget).handCursor().selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = AgisSpace.lg, vertical = AgisSpace.md),
        horizontalArrangement = Arrangement.spacedBy(AgisSpace.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = AgisTheme.type.body)
            description?.let { Text(it, style = AgisTheme.type.caption, color = colors.textSecondary) }
        }
        Box(
            Modifier.size(20.dp).border(2.dp, if (selected) colors.accent else colors.borderControl, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) Box(Modifier.size(10.dp).background(colors.accent, CircleShape))
        }
    }
}
