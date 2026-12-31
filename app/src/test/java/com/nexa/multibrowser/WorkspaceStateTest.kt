package com.nexa.multibrowser

import com.nexa.multibrowser.feature.workspace.WorkspaceUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkspaceStateTest {
    @Test fun `swap changes slots but not profile identity`() {
        val initial = WorkspaceUiState()
        val swapped = initial.swap(1, 2)
        assertEquals(listOf(2, 1, 3, 4), swapped.slots)
        assertEquals(listOf(1, 2, 3, 4), initial.slots)
    }

    @Test fun `minimize and restore retain profile slot`() {
        val minimized = WorkspaceUiState().minimize(3)
        assertTrue(3 in minimized.minimized)
        assertEquals(listOf(1, 2, 3, 4), minimized.slots)
        assertEquals(listOf(1, 2, 3, 4), minimized.restore(3).slots)
    }

    @Test fun `maximize shows only selected profile`() {
        assertEquals(listOf(4), WorkspaceUiState().maximize(4).orderedProfiles())
    }
}
