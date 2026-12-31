package com.nexa.multibrowser.feature.workspace

data class WorkspaceUiState(
    /** Grid slot -> stable profile ID. Swapping slots never swaps profile data. */
    val slots: List<Int> = listOf(1, 2, 3, 4),
    val activeProfile: Int = 1,
    val minimized: Set<Int> = emptySet(),
    val maximized: Int? = null
) {
    fun orderedProfiles(): List<Int> = if (maximized != null) listOf(maximized!!) else slots

    fun select(profileId: Int) = copy(activeProfile = profileId)

    fun minimize(profileId: Int) = copy(
        minimized = minimized + profileId,
        maximized = null,
        activeProfile = profileId
    )

    fun maximize(profileId: Int) = copy(maximized = profileId, activeProfile = profileId)

    fun restore(profileId: Int? = null) = copy(
        minimized = if (profileId == null) emptySet() else minimized - profileId,
        maximized = null
    )

    fun swap(first: Int, second: Int): WorkspaceUiState {
        val firstIndex = slots.indexOf(first)
        val secondIndex = slots.indexOf(second)
        if (firstIndex < 0 || secondIndex < 0) return this
        val updated = slots.toMutableList()
        updated[firstIndex] = second
        updated[secondIndex] = first
        return copy(slots = updated)
    }
}
