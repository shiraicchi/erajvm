package erajvm.gameflow

import erajvm.vm.Vm

/**
 * A state's BEGIN logic, called by [GameFlowManager] when the state machine
 * enters that state.
 *
 * Mirrors Emuera's `begin*()` methods in `Process.SystemProc.cs`
 * (`beginTitle`, `beginShop`, `beginTrain`, `beginSaveGame`, …): each one
 * initialises state-specific state, calls event functions
 * (`EVENTSHOP`, `EVENTTRAIN`, `EVENTEND`, …) through the VM, and decides the
 * next state.
 *
 * `handleBegin` runs synchronously — `vm.triggerEvent` executes event handlers
 * to completion before returning — so the handler can decide the next state
 * once the event has run. Return null to stay in the current state (used when
 * the handler needs async input, e.g. a title menu or save-slot picker).
 */
interface BeginHandler {

    /**
     * Runs the BEGIN logic for this state.
     *
     * @return the [GameState] to transition to, or null to remain in the
     *         current state.
     */
    fun handleBegin(vm: Vm, gameFlow: GameFlowManager): GameState?
}
