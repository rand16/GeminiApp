package com.example.geminiapp.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.serialization.NavKeySerializer
import androidx.savedstate.compose.serialization.serializers.MutableStateSerializer

/**
 * タブごとの履歴と、選択中のタブを持つ。
 *
 * 画面回転や、システムによるプロセス終了の後も復元される。
 */
class NavigationState(
    private val startRoute: NavKey,
    currentRoute: MutableState<NavKey>,
    private val backStacks: Map<NavKey, NavBackStack<NavKey>>,
) {
    var currentTopLevelRoute: NavKey by currentRoute
        private set

    fun selectTopLevel(route: TopLevelRoute) {
        currentTopLevelRoute = route
    }

    /** タブ内に履歴があれば1つ戻り、なければ開始タブに戻る。 */
    fun goBack() {
        val backStack = backStacks.getValue(currentTopLevelRoute)
        if (backStack.size > 1) {
            backStack.removeLastOrNull()
        } else {
            currentTopLevelRoute = startRoute
        }
    }

    /** 表示対象の画面。開始タブの上に、選択中のタブを重ねる。 */
    @Composable
    fun rememberEntries(entryProvider: (NavKey) -> NavEntry<NavKey>): List<NavEntry<NavKey>> {
        val entries = backStacks.mapValues { (_, backStack) ->
            rememberDecoratedNavEntries(
                backStack = backStack,
                entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator()),
                entryProvider = entryProvider,
            )
        }
        return listOf(startRoute, currentTopLevelRoute).distinct().flatMap(entries::getValue)
    }
}

@Composable
fun rememberNavigationState(
    startRoute: TopLevelRoute,
    topLevelRoutes: List<TopLevelRoute>,
): NavigationState {
    val currentRoute = rememberSerializable(
        serializer = MutableStateSerializer(NavKeySerializer())
    ) {
        mutableStateOf<NavKey>(startRoute)
    }
    val backStacks = topLevelRoutes.associateWith<NavKey, NavBackStack<NavKey>> { rememberNavBackStack(it) }

    return remember(startRoute, topLevelRoutes) {
        NavigationState(startRoute, currentRoute, backStacks)
    }
}
