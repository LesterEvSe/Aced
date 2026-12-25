package app.aced.ui

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.aced.R

/** Statistics comes in step 8 of the plan. */
private enum class Tab(val screen: Screen, val label: Int, val icon: Int) {
    TODAY(Screen.Today, R.string.today, R.drawable.ic_today),
    TOPICS(Screen.Topics, R.string.topics, R.drawable.ic_topics),
    SETTINGS(Screen.Settings, R.string.settings, R.drawable.ic_settings),
}

fun isTab(screen: Screen): Boolean = Tab.entries.any { it.screen == screen }

@Composable
fun BottomBar(current: Screen, onOpen: (Screen) -> Unit) {
    NavigationBar(containerColor = Colors.bar) {
        for (tab in Tab.entries) {
            NavigationBarItem(
                selected = tab.screen == current,
                onClick = { onOpen(tab.screen) },
                icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                label = { Text(stringResource(tab.label), maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Colors.accent,
                    selectedTextColor = Colors.accent,
                    unselectedIconColor = Colors.quietText,
                    unselectedTextColor = Colors.quietText,
                    indicatorColor = Color.Transparent,
                ),
            )
        }
    }
}
