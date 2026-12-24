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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AgisTopBar(title: String, onBack: (() -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().height(56.dp)
            .padding(start = if (onBack == null) AgisSpace.lg else AgisSpace.sm, end = AgisSpace.lg),
        horizontalArrangement = Arrangement.spacedBy(AgisSpace.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        onBack?.let { BackButton(it) }
        Text(title, style = AgisTheme.type.title, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { heading() })
    }
}

@Composable
fun BackButton(onBack: () -> Unit) {
    Box(
        Modifier.size(TouchTarget).clip(CircleShape).handCursor().clickable(role = Role.Button, onClick = onBack).semantics { contentDescription = "Voltar" },
        contentAlignment = Alignment.Center,
    ) { Icon(AgisIcons.Back, null) }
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
    Row(
        Modifier.fillMaxWidth().background(AgisTheme.colors.bgDeep).navigationBarsPadding()
            .padding(top = AgisSpace.sm, bottom = AgisSpace.md).selectableGroup(),
    ) {
        Tab.entries.forEach { tab -> NavItem(tab, tab == selected, onSelect, Modifier.weight(1f)) }
    }
}

/** Material 3 navigation rail, for medium windows. */
@Composable
private fun AgisNavRail(selected: Tab, onSelect: (Tab) -> Unit) {
    Column(
        Modifier.width(80.dp).fillMaxHeight().background(AgisTheme.colors.bgDeep).statusBarsPadding()
            .padding(top = AgisSpace.xl).selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(AgisSpace.md),
    ) {
        Tab.entries.forEach { tab -> NavItem(tab, tab == selected, onSelect, Modifier.fillMaxWidth()) }
    }
}

@Composable
private fun NavItem(tab: Tab, on: Boolean, onSelect: (Tab) -> Unit, modifier: Modifier) {
    val colors = AgisTheme.colors
    Column(
        modifier.handCursor().selectable(selected = on, role = Role.Tab, onClick = { onSelect(tab) }),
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

/** Bottom bar on compact windows, a rail on medium ones, a side bar on expanded ones, as Material 3 lays out navigation. */
@Composable
fun AgisNavFrame(
    selected: Tab,
    onSelect: (Tab) -> Unit,
    account: (@Composable () -> Unit)? = null,
    content: @Composable (bottomBar: @Composable () -> Unit) -> Unit,
) {
    val width = LocalWindowWidth.current
    if (width == WindowWidth.Compact) {
        content { AgisBottomNav(selected, onSelect) }
        return
    }
    Row(Modifier.fillMaxSize().background(AgisTheme.colors.bgCanvas)) {
        if (width == WindowWidth.Medium) {
            AgisNavRail(selected, onSelect)
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                Box(Modifier.widthIn(max = 1200.dp).fillMaxSize()) { content {} }
            }
        } else {
            AgisSideNav(selected, onSelect, account)
            Box(Modifier.weight(1f).fillMaxHeight()) { content {} }
        }
    }
}

enum class PageWidth(val max: Dp, val alignment: Alignment) { Data(1600.dp, Alignment.TopStart), Reading(880.dp, Alignment.TopCenter) }

@Composable
fun PageFrame(width: PageWidth, content: @Composable () -> Unit) {
    if (LocalWindowWidth.current < WindowWidth.Expanded) {
        content()
        return
    }
    Box(Modifier.fillMaxSize().padding(horizontal = AgisSpace.xxl), contentAlignment = width.alignment) {
        Box(Modifier.widthIn(max = width.max).fillMaxSize()) { content() }
    }
}

@Composable
fun AgisPageHeader(title: String, modifier: Modifier = Modifier, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        modifier.fillMaxWidth().padding(top = AgisSpace.xl, bottom = AgisSpace.lg).heightIn(min = TouchTarget),
        horizontalArrangement = Arrangement.spacedBy(AgisSpace.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        onBack?.let { BackButton(it) }
        Text(
            title,
            style = AgisTheme.type.title.copy(fontSize = 28.sp, lineHeight = 36.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        actions()
    }
}

@Composable
fun SideNavAccount(name: String, status: String) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = AgisSpace.sm).semantics(mergeDescendants = true) { },
        horizontalArrangement = Arrangement.spacedBy(AgisSpace.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(name, size = 40.dp)
        Column {
            Text(name.ifEmpty { "Você" }, style = AgisTheme.type.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(status, style = AgisTheme.type.caption, color = AgisTheme.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun AgisSideNav(selected: Tab, onSelect: (Tab) -> Unit, account: (@Composable () -> Unit)?) {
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
                    .handCursor().selectable(selected = on, role = Role.Tab, onClick = { onSelect(tab) })
                    .padding(horizontal = AgisSpace.md),
                horizontalArrangement = Arrangement.spacedBy(AgisSpace.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(tab.icon, null, tint = if (on) colors.accent else colors.textSecondary)
                Text(tab.label, style = AgisTheme.type.body, color = if (on) colors.textPrimary else colors.textSecondary)
            }
        }
        account?.let {
            Box(Modifier.weight(1f))
            it()
        }
    }
}
