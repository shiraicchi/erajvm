package erajvm.gameflow

/**
 * A state's entry/exit hooks, called by [StateMachine] on transition.
 *
 * Mirrors Emuera's per-state BEGIN handling: entering SHOP clears the
 * console and schedules SHOP_EVENT; entering TITLE shows the title screen,
 * etc. Implementations are registered per [GameState] in
 * [GameFlowManager] (task 3.6).
 */
interface StateHandler {
    /** Called when entering this state. */
    fun onEnter(state: GameState)
    /** Called when leaving this state. */
    fun onExit(state: GameState)
}
