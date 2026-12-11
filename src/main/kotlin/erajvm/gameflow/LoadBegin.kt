package erajvm.gameflow

import erajvm.vm.Vm

/**
 * BEGIN LOADGAME handler: mirrors Emuera's `beginLoadGame()`.
 *
 * Prints the load question and slot list, then waits for a slot choice. The
 * save/load menu UI is a later change; until then entering LOAD stays in LOAD
 * (return null) so the state machine holds at LOADGAME_BEGIN.
 */
class LoadBegin : BeginHandler {
    override fun handleBegin(vm: Vm, gameFlow: GameFlowManager): GameState? = null
}
