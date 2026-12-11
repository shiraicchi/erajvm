package erajvm.gameflow

import erajvm.vm.Vm

/**
 * BEGIN TITLE handler: mirrors Emuera's `beginTitle()`.
 *
 * Shows the title screen and waits for the menu choice ([0] new game / [1]
 * load). The frontend renders the title and feeds the choice back to the game
 * flow, which transitions to NORMAL (new game, calling EVENTFIRST) or LOAD.
 * Until then, entering TITLE moves to OPENNING to await input.
 */
class TitleBegin : BeginHandler {
    override fun handleBegin(vm: Vm, gameFlow: GameFlowManager): GameState? =
        GameState.OPENNING
}
