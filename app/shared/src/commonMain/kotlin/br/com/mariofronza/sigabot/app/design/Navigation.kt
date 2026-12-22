package br.com.mariofronza.sigabot.app.design

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
fun AgisTopBar(title: String, onBack: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().height(56.dp)
            .padding(start = if (onBack == null) AgisSpace.lg else AgisSpace.sm, end = AgisSpace.lg),
        horizontalArrangement = Arrangement.spacedBy(AgisSpace.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        onBack?.let {
            Box(
                Modifier.size(TouchTarget).clickable(role = Role.Button, onClick = it).semantics { contentDescription = "Voltar" },
                contentAlignment = Alignment.Center,
            ) { Icon(AgisIcons.Back, null) }
        }
        Text(title, style = AgisTheme.type.title, modifier = Modifier.semantics { heading() })
    }
}

enum class Tab(val label: String) { Grades("Notas"), Inbox("Notificações"), Profile("Perfil") }

private val Tab.icon: ImageVector
    get() = when (this) {
        Tab.Grades -> AgisIcons.Grades
        Tab.Inbox -> AgisIcons.Bell
        Tab.Profile -> AgisIcons.User
    }

@Composable
fun AgisBottomNav(selected: Tab, onSelect: (Tab) -> Unit) {
    val colors = AgisTheme.colors
    Row(
        Modifier.fillMaxWidth().background(colors.bgDeep).navigationBarsPadding()
            .padding(top = AgisSpace.sm, bottom = AgisSpace.md).selectableGroup(),
    ) {
        Tab.entries.forEach { tab ->
            val on = tab == selected
            Column(
                Modifier.weight(1f).selectable(selected = on, role = Role.Tab, onClick = { onSelect(tab) }),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AgisSpace.xs),
            ) {
                Box(
                    Modifier.size(width = 56.dp, height = 32.dp).background(if (on) colors.accentContainer else Color.Transparent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(tab.icon, null, tint = if (on) colors.accent else colors.textSecondary)
                }
                Text(tab.label, style = AgisTheme.type.caption, color = if (on) colors.textPrimary else colors.textSecondary)
            }
        }
    }
}

private val Wide = 840.dp

/** Bottom bar on phones; on wide windows a side bar and the content centered up to a readable width. */
@Composable
fun AgisNavFrame(selected: Tab, onSelect: (Tab) -> Unit, content: @Composable (bottomBar: @Composable () -> Unit) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().background(AgisTheme.colors.bgCanvas)) {
        if (maxWidth < Wide) {
            content { AgisBottomNav(selected, onSelect) }
            return@BoxWithConstraints
        }
        Row(Modifier.fillMaxSize()) {
            AgisSideNav(selected, onSelect)
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                Box(Modifier.widthIn(max = 1200.dp).fillMaxSize()) { content {} }
            }
        }
    }
}

@Composable
private fun AgisSideNav(selected: Tab, onSelect: (Tab) -> Unit) {
    val colors = AgisTheme.colors
    Column(
        Modifier.width(240.dp).fillMaxHeight().background(colors.bgDeep).padding(AgisSpace.lg).selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(AgisSpace.xs),
    ) {
        Brand(Modifier.padding(start = AgisSpace.md, top = AgisSpace.sm, bottom = AgisSpace.xl))
        Tab.entries.forEach { tab ->
            val on = tab == selected
            Row(
                Modifier.fillMaxWidth().height(TouchTarget)
                    .background(if (on) colors.accentContainer else Color.Transparent, RoundedCornerShape(AgisRadius.md))
                    .selectable(selected = on, role = Role.Tab, onClick = { onSelect(tab) })
                    .padding(horizontal = AgisSpace.md),
                horizontalArrangement = Arrangement.spacedBy(AgisSpace.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(tab.icon, null, tint = if (on) colors.accent else colors.textSecondary)
                Text(tab.label, style = AgisTheme.type.body, color = if (on) colors.textPrimary else colors.textSecondary)
            }
        }
    }
}
