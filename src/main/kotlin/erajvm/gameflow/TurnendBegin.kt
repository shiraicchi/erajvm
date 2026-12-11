package erajvm.gameflow

import erajvm.vm.Vm

/**
 * BEGIN TURNEND handler: mirrors Emuera's `beginTurnend()`.
 *
 * Calls `EVENTTURNEND` then returns to NORMAL.
 */
class TurnendBegin : BeginHandler {
    override fun handleBegin(vm: Vm, gameFlow: GameFlowManager): GameState? {
        // EVENTTURNEND is fired by GameFlowManager.onEnter (TriggerType.ON_ENTER).
        return GameState.NORMAL
    }
}
