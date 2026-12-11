package erajvm.gameflow

/**
 * Emuera's game state machine: tracks the current state, enforces valid
 * transitions, and calls [StateHandler.onEnter]/[StateHandler.onExit] on
 * each transition.
 *
 * Mirrors Emuera's `Process.SystemProc.cs` / `Process.State.cs`: the
 * engine drives `BEGIN <state>` and moves between TITLE, SHOP, TRAIN,
 * SAVE, LOAD, etc.
 *
 * The transition table maps each state to the set of states it may
 * transition to directly. Transitions not in the table are rejected,
 * matching Emuera's `__CAN_BEGIN__` gating.
 */
class StateMachine {

    /** The current state; [NORMAL] by default. */
    var current: GameState = GameState.NORMAL
        private set

    /** The state before the most recent transition, or null. */
    var previous: GameState? = null
        private set

    /** Valid transitions: from-state -> set of allowed to-states. */
    val transitionTable: MutableMap<GameState, Set<GameState>> = mutableMapOf()

    /** Handlers called on enter/exit per state. */
    private val handlers = mutableMapOf<GameState, StateHandler>()

    /** Registers a [handler] for [state]'s enter/exit hooks. */
    fun registerHandler(state: GameState, handler: StateHandler) {
        handlers[state] = handler
    }

    /**
     * Transitions to [to]. Returns true on success, false when the
     * transition is not in the transition table.
     *
     * On success: calls the old state's [StateHandler.onExit], updates
     * [current]/[previous], then calls the new state's [StateHandler.onEnter].
     */
    fun transition(to: GameState): Boolean {
        val allowed = transitionTable[current] ?: return false
        if (to !in allowed) return false

        val from = current
        handlers[from]?.onExit(from)
        previous = from
        current = to
        handlers[to]?.onEnter(to)
        return true
    }

    /** Returns true when [to] is a valid transition from [current]. */
    fun canTransition(to: GameState): Boolean =
        (transitionTable[current] ?: emptySet()).contains(to)
}
