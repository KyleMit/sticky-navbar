package io.github.kylemit.navbar

internal object VisibilityPolicy {
    data class State(
        val generation: Long = 0,
        val targetInFront: Boolean = false,
        val observedAt: Long = 0,
    ) {
        fun allows(generation: Long): Boolean =
            targetInFront && this.generation == generation
    }

    enum class Window { TARGET, OTHER, UNKNOWN, OVERLAY }

    sealed interface Observation {
        data class WindowChanged(
            val window: Window,
            val at: Long,
            val eligible: Boolean,
            val paneChange: Boolean = false,
        ) : Observation

        data class Invalidate(val at: Long) : Observation
    }

    fun reduce(state: State, observation: Observation): State = when (observation) {
        is Observation.Invalidate -> clear(state, maxOf(state.observedAt, observation.at))
        is Observation.WindowChanged -> when {
            observation.at < state.observedAt || observation.window == Window.OVERLAY -> state
            !observation.eligible || observation.window != Window.TARGET ->
                clear(state, observation.at)
            observation.paneChange && !state.targetInFront ->
                clear(state, observation.at)
            state.targetInFront -> state.copy(observedAt = observation.at)
            else -> State(state.generation + 1, targetInFront = true, observedAt = observation.at)
        }
    }

    private fun clear(state: State, at: Long) = State(state.generation + 1, observedAt = at)
}
