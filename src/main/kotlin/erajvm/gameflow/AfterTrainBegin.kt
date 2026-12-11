package erajvm.gameflow

import erajvm.vm.Vm

/**
 * BEGIN AFTERTRAIN handler: mirrors Emuera's `beginAfterTrain()`.
 *
 * Calls `EVENTEND` then returns to NORMAL. Emuera keeps the state at Normal
 * after EVENTEND returns; EraJVM models this as a direct transition.
 */
class AfterTrainBegin : BeginHandler {
    override fun handleBegin(vm: Vm, gameFlow: GameFlowManager): GameState? {
        // EVENTEND is fired by GameFlowManager.onEnter (TriggerType.ON_ENTER).
        return GameState.NORMAL
    }
}
