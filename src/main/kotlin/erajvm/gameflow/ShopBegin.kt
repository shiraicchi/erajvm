package erajvm.gameflow

import erajvm.vm.Vm

/**
 * BEGIN SHOP handler: mirrors Emuera's `beginShop()`.
 *
 * Calls `EVENTSHOP` (skipping to post-shop behaviour when it doesn't exist),
 * then returns to NORMAL. Emuera continues via `Shop_CallEventShop` → autosave
 * → Normal; that full flow lands with the event-scheduler and save/load menu
 * changes.
 */
class ShopBegin : BeginHandler {
    override fun handleBegin(vm: Vm, gameFlow: GameFlowManager): GameState? {
        // EVENTSHOP is fired by GameFlowManager.onEnter (TriggerType.ON_ENTER).
        return GameState.NORMAL
    }
}
