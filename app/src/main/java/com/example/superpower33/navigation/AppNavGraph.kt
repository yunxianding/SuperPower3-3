package com.example.superpower33.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.superpower33.ui.screens.detail.PowerSessionScreen
import com.example.superpower33.ui.screens.home.TodayPowersScreen
import com.example.superpower33.ui.screens.stats.SummaryStatsScreen
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute : NavKey {
    @Serializable
    data object TodayPowers : AppRoute

    @Serializable
    data class PowerSession(val powerId: String) : AppRoute

    @Serializable
    data object SummaryStats : AppRoute
}

@Composable
fun AppNavGraph() {
    val backStack = remember { mutableStateListOf<AppRoute>(AppRoute.TodayPowers) }

    NavDisplay(
        backStack = backStack,
        onBack = {
            if (backStack.size > 1) {
                backStack.removeAt(backStack.lastIndex)
            }
        },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        entryProvider = entryProvider {
            entry<AppRoute.TodayPowers> {
                TodayPowersScreen(
                    onOpenSession = { powerId ->
                        backStack.add(AppRoute.PowerSession(powerId))
                    },
                    onOpenStats = {
                        backStack.add(AppRoute.SummaryStats)
                    }
                )
            }
            entry<AppRoute.PowerSession> { route ->
                PowerSessionScreen(
                    powerId = route.powerId,
                    onNavigateBack = {
                        if (backStack.size > 1) {
                            backStack.removeAt(backStack.lastIndex)
                        }
                    }
                )
            }
            entry<AppRoute.SummaryStats> {
                SummaryStatsScreen(
                    onNavigateBack = {
                        if (backStack.size > 1) {
                            backStack.removeAt(backStack.lastIndex)
                        }
                    }
                )
            }
        }
    )
}