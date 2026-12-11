package erajvm.gameflow

import erajvm.vm.Vm

/**
 * Stub BEGIN handlers for states without a direct Emuera equivalent
 * (STATUS, ITEM, MAP, CONFIG). Each returns NORMAL so the state machine moves
 * through them; real screen logic lands with the console-frontend integration.
 */
class StatusBegin : BeginHandler {
    override fun handleBegin(vm: Vm, gameFlow: GameFlowManager): GameState? =
        GameState.NORMAL
}

class ItemBegin : BeginHandler {
    override fun handleBegin(vm: Vm, gameFlow: GameFlowManager): GameState? =
        GameState.NORMAL
}

class MapBegin : BeginHandler {
    override fun handleBegin(vm: Vm, gameFlow: GameFlowManager): GameState? =
        GameState.NORMAL
}

class ConfigBegin : BeginHandler {
    override fun handleBegin(vm: Vm, gameFlow: GameFlowManager): GameState? =
        GameState.NORMAL
}
