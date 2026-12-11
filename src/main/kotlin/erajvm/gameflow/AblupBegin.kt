package erajvm.gameflow

import erajvm.vm.Vm

/**
 * BEGIN ABLUP handler: mirrors Emuera's `beginAblup()`.
 *
 * Calls `SHOW_JUEL` then stays in ABLUP to await input (Emuera continues via
 * `SHOW_ABLUP_SELECT` → `Ablup_WaitInput` → `ABLUPxx`/`USERABLUP`). Returning
 * null keeps the state machine in ABLUP until the frontend drives the next
 * transition.
 */
class AblupBegin : BeginHandler {
    override fun handleBegin(vm: Vm, gameFlow: GameFlowManager): GameState? {
        // SHOW_JUEL is fired by GameFlowManager.onEnter (TriggerType.ON_ENTER).
        return null
    }
}
