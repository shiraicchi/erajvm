package erajvm.gameflow

import erajvm.vm.Vm

/**
 * BEGIN TRAIN handler: mirrors Emuera's `beginTrain()`.
 *
 * Calls `EVENTTRAIN` (skipping when it doesn't exist), then returns to NORMAL.
 * Emuera continues via `Train_CallEventTrain`; the full per-command train flow
 * lands with the event scheduler.
 */
class TrainBegin : BeginHandler {
    override fun handleBegin(vm: Vm, gameFlow: GameFlowManager): GameState? {
        // EVENTTRAIN is fired by GameFlowManager.onEnter (TriggerType.ON_ENTER).
        return GameState.NORMAL
    }
}
