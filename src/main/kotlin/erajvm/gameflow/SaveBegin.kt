package erajvm.gameflow

import erajvm.vm.Vm

/**
 * BEGIN SAVEGAME handler: mirrors Emuera's `beginSaveGame()`.
 *
 * Prints the save question and slot list, then waits for a slot choice. The
 * save/load menu UI (slot list, overwrite confirm, cancel) is a later change;
 * until then entering SAVE stays in SAVE (return null) so the state machine
 * holds at SAVEGAME_BEGIN while the frontend builds the menu.
 */
class SaveBegin : BeginHandler {
    override fun handleBegin(vm: Vm, gameFlow: GameFlowManager): GameState? = null
}
