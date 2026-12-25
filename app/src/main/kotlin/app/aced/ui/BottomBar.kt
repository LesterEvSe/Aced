package app.aced.ui

import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import app.aced.R

/** Larger text would not fit under four icons. */
private const val MOST_LABEL_SCALE = 1.3f

private enum class Tab(val screen: Screen, val label: Int, val icon: Int) {
    TODAY(Screen.Today, R.string.today, R.drawable.ic_today),
    TOPICS(Screen.Topics, R.string.topics, R.drawable.ic_topics),
    STATISTICS(Screen.Statistics, R.string.statistics, R.drawable.ic_statistics),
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
                label = { TabLabel(stringResource(tab.label)) },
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

@Composable
private fun TabLabel(text: String) {
    val density = LocalDensity.current
    val limited = Density(density.density, density.fontScale.coerceAtMost(MOST_LABEL_SCALE))

    CompositionLocalProvider(LocalDensity provides limited) {
        Text(text, maxLines = 1)
    }
}
