package com.example.geminiapp.navigation

import androidx.compose.runtime.mutableStateOf
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertEquals
import org.junit.Test

class NavigationStateTest {
    private data object DetailRoute : NavKey

    private val backStacks = TOP_LEVEL_ROUTES.associateWith<NavKey, NavBackStack<NavKey>> { NavBackStack(it) }
    private val state = NavigationState(
        startRoute = OnDeviceAiRoute,
        currentRoute = mutableStateOf(OnDeviceAiRoute),
        backStacks = backStacks,
    )

    @Test
    fun `selects a tab`() {
        state.selectTopLevel(CloudAiRoute)

        assertEquals(CloudAiRoute, state.currentTopLevelRoute)
    }

    @Test
    fun `goes back to the start tab, not the previously visited tab`() {
        state.selectTopLevel(CloudAiRoute)
        state.selectTopLevel(AppFunctionsRoute)

        state.goBack()

        assertEquals(OnDeviceAiRoute, state.currentTopLevelRoute)
    }

    @Test
    fun `goes back within the tab first`() {
        state.selectTopLevel(CloudAiRoute)
        backStacks.getValue(CloudAiRoute).add(DetailRoute)

        state.goBack()

        assertEquals(CloudAiRoute, state.currentTopLevelRoute)
        assertEquals(listOf<NavKey>(CloudAiRoute), backStacks.getValue(CloudAiRoute).toList())
    }
}
