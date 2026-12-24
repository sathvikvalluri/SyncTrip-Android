/*
 Bottom menu bar (Figma: tab bar on 01 Trips / 02 Day plan)
 Floating white capsule with Trips, Plan, Map, Votes, and Settings.
 Map and Settings have no screens yet, so they are shown but inactive.
 */
package app.synctrip.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Luggage
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.synctrip.model.Page
import app.synctrip.ui.components.cardShadow
import app.synctrip.ui.theme.St

private val Page.icon: ImageVector
    get() = when (this) {
        Page.TRIPS -> Icons.Outlined.Luggage
        Page.PLAN -> Icons.Outlined.CalendarMonth
        Page.MAP -> Icons.Outlined.Map
        Page.VOTES -> Icons.Outlined.CheckBox
        Page.SETTINGS -> Icons.Outlined.Settings
    }

@Composable
fun MenuBar(page: Page, votesBadge: Int, onSelect: (Page) -> Unit) {
    Row(
        Modifier
            .padding(horizontal = 16.dp)
            .padding(bottom = 4.dp)
            .fillMaxWidth()
            .cardShadow(CircleShape)
            .clip(CircleShape)
            .background(St.surface)
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Page.entries.forEach { item ->
            MenuBarItem(
                page = item,
                selected = page == item,
                badge = if (item == Page.VOTES) votesBadge else 0,
                modifier = Modifier.weight(1f),
            ) { onSelect(page.select(item)) }
        }
    }
}

// One item: icon over label, with a light green pill when selected
@Composable
private fun MenuBarItem(page: Page, selected: Boolean, badge: Int, modifier: Modifier, onTap: () -> Unit) {
    val label = if (badge > 0) "${page.label}, $badge waiting for approval" else page.label
    Column(
        modifier
            .heightIn(min = 56.dp)
            .clip(CircleShape)
            .background(if (selected) St.tint else Color.Transparent)
            .clickable(enabled = page.isAvailable, role = Role.Tab, onClick = onTap)
            .semantics(mergeDescendants = true) {
                contentDescription = if (page.isAvailable) label else "$label, coming soon"
                this.selected = selected
            }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
    ) {
        Box {
            Icon(page.icon, null, tint = if (selected) St.ink else St.muted, modifier = Modifier.size(22.dp))
            if (badge > 0) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 12.dp, y = (-8).dp)
                        .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
                        .clip(CircleShape)
                        .background(St.amberText)
                        .padding(horizontal = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("$badge", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
        Text(
            page.label,
            color = if (selected) St.ink else St.muted,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
        )
    }
}
