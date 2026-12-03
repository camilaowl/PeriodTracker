package com.ca.periodtracker.navigation.bottombar

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.ca.periodtracker.core.navigation.LocalNavigator
import com.ca.periodtracker.navigation.MainRoute
import com.ca.periodtracker.navigation.NavKey
import com.ca.periodtracker.ui.designsystem.theme.Theme

@Composable
internal fun BottomBar(currentDestination: NavDestination?) {
    val navigator = LocalNavigator.current

    Surface(
        color = Theme.colors.surfaceContainer,
        contentColor = Theme.colors.onSurface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .height(64.dp),
        ) {
            bottomBarItems.forEach { item ->
                BottomBarItem(
                    item = item,
                    currentDestination = currentDestination,
                    onClick = {
                        navigator.navigate(item.route)
                    },
                )
            }
        }
    }
}

@Composable
private fun RowScope.BottomBarItem(
    item: BottomBarRoute,
    currentDestination: ?,
    onClick: () -> Unit
) {
    NavigationBarItem(
        colors = NavigationBarItemDefaults.colors(
            selectedIconColor = Theme.colors.primary,
            unselectedIconColor = Theme.colors.onSurfaceVariant,
            indicatorColor = Theme.colors.primaryContainer,
        ),
        icon = { Icon(painterResource(item.icon), contentDescription = null) },
        selected = currentDestination?.hierarchy?.any { destination ->
            destination.hasRoute(item.route::class)
        } == true,
        onClick = onClick
    )
}