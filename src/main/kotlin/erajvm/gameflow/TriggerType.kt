package erajvm.gameflow

/**
 * When an event fires relative to the game state and the turn loop.
 *
 * Mirrors Emuera's event trigger points: events run when entering a state
 * (ON_ENTER), each turn (PER_TURN), on user input (ON_INPUT), and when leaving
 * a state (ON_EXIT).
 */
enum class TriggerType {
    /** Fired when the state machine enters [state]. */
    ON_ENTER,
    /** Fired once per game turn, regardless of state. */
    PER_TURN,
    /** Fired when the user provides input. */
    ON_INPUT,
    /** Fired when the state machine leaves [state]. */
    ON_EXIT,
}
