package me.weishu.kernelsu.ui.component.bottombar

import androidx.compose.foundation.pager.PagerState
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.NavigationBarItem
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import me.weishu.kernelsu.ui.util.shouldShowSplitPane

class MainPagerState(
    val pagerState: PagerState,
    private val coroutineScope: CoroutineScope,
    private val animatePageChanges: Boolean,
) {
    var selectedPage by mutableIntStateOf(pagerState.currentPage)
        private set

    var isNavigating by mutableStateOf(false)
        private set

    private var navJob: Job? = null

    fun animateToPage(targetIndex: Int) {
        if (targetIndex == selectedPage) return

        navJob?.cancel()

        selectedPage = targetIndex
        isNavigating = true

        navJob = coroutineScope.launch {
            val myJob = coroutineContext.job
            try {
                if (animatePageChanges) {
                    pagerState.animateScrollToPage(targetIndex)
                } else {
                    pagerState.scrollToPage(targetIndex)
                }
            } finally {
                if (navJob == myJob) {
                    isNavigating = false
                    if (pagerState.currentPage != targetIndex) {
                        selectedPage = pagerState.currentPage
                    }
                }
            }
        }
    }

    fun syncPage() {
        if (!isNavigating && selectedPage != pagerState.currentPage) {
            selectedPage = pagerState.currentPage
        }
    }
}

@Composable
fun rememberMainPagerState(
    pagerState: PagerState,
    coroutineScope: CoroutineScope = rememberCoroutineScope(),
    animatePageChanges: Boolean = true,
): MainPagerState {
    return remember(pagerState, coroutineScope, animatePageChanges) {
        MainPagerState(pagerState, coroutineScope, animatePageChanges)
    }
}

@Immutable
data class NavigationBadgeState(
    val superuserCount: Int = 0,
    val moduleEnabledCount: Int = 0,
    val moduleUpdatableCount: Int = 0,
)

enum class BottomBarDestination {
    Home,
    SuperUser,
    Module,
    Settings,
}

internal enum class BadgeTone { Alert, Accent }

@Immutable
internal data class NavBadge(val count: Int, val tone: BadgeTone)

internal fun badgeFor(index: Int, state: NavigationBadgeState): NavBadge? = when (index) {
    BottomBarDestination.SuperUser.ordinal ->
        state.superuserCount.takeIf { it > 0 }?.let { NavBadge(it, BadgeTone.Accent) }

    BottomBarDestination.Module.ordinal -> when {
        state.moduleUpdatableCount > 0 -> NavBadge(state.moduleUpdatableCount, BadgeTone.Alert)
        state.moduleEnabledCount > 0 -> NavBadge(state.moduleEnabledCount, BadgeTone.Accent)
        else -> null
    }

    else -> null
}

@Composable
fun useNavigationRail(): Boolean {
    return shouldShowSplitPane()
}

@Composable
fun BottomBar(
    navigationBadge: NavigationBadgeState,
) {
    val mainPagerState = me.weishu.kernelsu.ui.LocalMainPagerState.current
    val destinations = listOf(
        Triple(BottomBarDestination.Home, me.weishu.kernelsu.R.string.home, androidx.compose.material.icons.Icons.Filled.Home),
        Triple(BottomBarDestination.SuperUser, me.weishu.kernelsu.R.string.superuser, androidx.compose.material.icons.Icons.Filled.Security),
        Triple(BottomBarDestination.Module, me.weishu.kernelsu.R.string.module, androidx.compose.material.icons.Icons.Filled.Extension),
        Triple(BottomBarDestination.Settings, me.weishu.kernelsu.R.string.settings, androidx.compose.material.icons.Icons.Filled.Settings),
    )
    androidx.compose.material3.NavigationBar(
        containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        destinations.forEachIndexed { index, (_, labelRes, icon) ->
            val selected = mainPagerState.selectedPage == index
            val badge = badgeFor(index, navigationBadge)
            NavigationBarItem(
                selected = selected,
                onClick = { mainPagerState.animateToPage(index) },
                icon = {
                    if (badge != null) {
                        androidx.compose.material3.BadgedBox(
                            badge = {
                                androidx.compose.material3.Badge {
                                    androidx.compose.material3.Text(badge.count.toString())
                                }
                            }
                        ) {
                            androidx.compose.material3.Icon(icon, contentDescription = androidx.compose.ui.res.stringResource(labelRes))
                        }
                    } else {
                        androidx.compose.material3.Icon(icon, contentDescription = androidx.compose.ui.res.stringResource(labelRes))
                    }
                },
                label = { androidx.compose.material3.Text(androidx.compose.ui.res.stringResource(labelRes)) },
            )
        }
    }
}

@Composable
fun SideRail(
    navigationBadge: NavigationBadgeState,
    modifier: Modifier = Modifier,
) {
    val mainPagerState = me.weishu.kernelsu.ui.LocalMainPagerState.current
    val destinations = listOf(
        Triple(BottomBarDestination.Home, me.weishu.kernelsu.R.string.home, androidx.compose.material.icons.Icons.Filled.Home),
        Triple(BottomBarDestination.SuperUser, me.weishu.kernelsu.R.string.superuser, androidx.compose.material.icons.Icons.Filled.Security),
        Triple(BottomBarDestination.Module, me.weishu.kernelsu.R.string.module, androidx.compose.material.icons.Icons.Filled.Extension),
        Triple(BottomBarDestination.Settings, me.weishu.kernelsu.R.string.settings, androidx.compose.material.icons.Icons.Filled.Settings),
    )
    androidx.compose.material3.NavigationRail(
        modifier = modifier,
        containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        destinations.forEachIndexed { index, (_, labelRes, icon) ->
            val selected = mainPagerState.selectedPage == index
            androidx.compose.material3.NavigationRailItem(
                selected = selected,
                onClick = { mainPagerState.animateToPage(index) },
                icon = {
                    androidx.compose.material3.Icon(icon, contentDescription = androidx.compose.ui.res.stringResource(labelRes))
                },
                label = { androidx.compose.material3.Text(androidx.compose.ui.res.stringResource(labelRes)) },
            )
        }
    }
}
