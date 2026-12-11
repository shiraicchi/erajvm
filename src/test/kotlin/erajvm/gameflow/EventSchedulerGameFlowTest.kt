package erajvm.gameflow

import erajvm.vm.EventScheduler
import erajvm.vm.Vm
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout
import java.util.concurrent.TimeUnit.SECONDS

/** Event scheduling at the GameFlow level: triggerEvents per state + trigger type,
 *  and scheduleEvent (SCHEDULE_EVENT) dynamic registration (task 5.5). */
@Timeout(value = 30, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class EventSchedulerGameFlowTest {

    private lateinit var vm: Vm
    private lateinit var gameFlow: GameFlowManager

    private fun freshGameFlow(): GameFlowManager {
        vm = Vm()
        return GameFlowManager(vm)
    }

    @Test
    fun onEnterTriggersShopEvent() {
        gameFlow = freshGameFlow()
        gameFlow.transitionTable[GameState.NORMAL] = setOf(GameState.SHOP)
        gameFlow.transitionTable[GameState.SHOP] = setOf(GameState.NORMAL)
        gameFlow.registerBeginHandler(GameState.SHOP, ShopBegin())

        val calls = mutableListOf<String>()
        vm.eventScheduler.register("EVENTSHOP", triggerId = "EVENTSHOP") { calls += "EVENTSHOP" }

        assertTrue(gameFlow.transition(GameState.SHOP))
        assertTrue(calls.contains("EVENTSHOP"))
    }

    @Test
    fun onEnterTriggersTrainEvent() {
        gameFlow = freshGameFlow()
        gameFlow.transitionTable[GameState.NORMAL] = setOf(GameState.TRAIN)
        gameFlow.transitionTable[GameState.TRAIN] = setOf(GameState.NORMAL)
        gameFlow.registerBeginHandler(GameState.TRAIN, TrainBegin())

        val calls = mutableListOf<String>()
        vm.eventScheduler.register("EVENTTRAIN", triggerId = "EVENTTRAIN") { calls += "EVENTTRAIN" }

        assertTrue(gameFlow.transition(GameState.TRAIN))
        assertTrue(calls.contains("EVENTTRAIN"))
    }

    @Test
    fun onEnterTriggersTurnendEvent() {
        gameFlow = freshGameFlow()
        gameFlow.transitionTable[GameState.NORMAL] = setOf(GameState.TURNEND)
        gameFlow.transitionTable[GameState.TURNEND] = setOf(GameState.NORMAL)
        gameFlow.registerBeginHandler(GameState.TURNEND, TurnendBegin())

        val calls = mutableListOf<String>()
        vm.eventScheduler.register("EVENTTURNEND", triggerId = "EVENTTURNEND") { calls += "EVENTTURNEND" }

        assertTrue(gameFlow.transition(GameState.TURNEND))
        assertTrue(calls.contains("EVENTTURNEND"))
    }

    @Test
    fun onEnterTriggersAfterTrainEvent() {
        gameFlow = freshGameFlow()
        gameFlow.transitionTable[GameState.NORMAL] = setOf(GameState.AFTER_TRAIN)
        gameFlow.transitionTable[GameState.AFTER_TRAIN] = setOf(GameState.NORMAL)
        gameFlow.registerBeginHandler(GameState.AFTER_TRAIN, AfterTrainBegin())

        val calls = mutableListOf<String>()
        vm.eventScheduler.register("EVENTEND", triggerId = "EVENTEND") { calls += "EVENTEND" }

        assertTrue(gameFlow.transition(GameState.AFTER_TRAIN))
        assertTrue(calls.contains("EVENTEND"))
    }

    @Test
    fun onEnterTriggersAblupEvent() {
        gameFlow = freshGameFlow()
        gameFlow.transitionTable[GameState.NORMAL] = setOf(GameState.ABLUP)
        gameFlow.transitionTable[GameState.ABLUP] = setOf(GameState.NORMAL)
        gameFlow.registerBeginHandler(GameState.ABLUP, AblupBegin())

        val calls = mutableListOf<String>()
        vm.eventScheduler.register("SHOW_JUEL", triggerId = "SHOW_JUEL") { calls += "SHOW_JUEL" }

        assertTrue(gameFlow.transition(GameState.ABLUP))
        assertTrue(calls.contains("SHOW_JUEL"))
    }

    @Test
    fun perTurnTriggersEventTurn() {
        gameFlow = freshGameFlow()
        val calls = mutableListOf<String>()
        vm.eventScheduler.register("EVENTTURN", triggerId = "EVENTTURN") { calls += "TURN" }

        gameFlow.triggerEvents(GameState.NORMAL, TriggerType.PER_TURN)
        assertTrue(calls.contains("TURN"))
    }

    @Test
    fun onInputTriggersEventInput() {
        gameFlow = freshGameFlow()
        val calls = mutableListOf<String>()
        vm.eventScheduler.register("EVENTINPUT", triggerId = "EVENTINPUT") { calls += "INPUT" }

        gameFlow.triggerEvents(GameState.NORMAL, TriggerType.ON_INPUT)
        assertTrue(calls.contains("INPUT"))
    }

    @Test
    fun onExitTriggersExitEvent() {
        gameFlow = freshGameFlow()
        gameFlow.transitionTable[GameState.NORMAL] = setOf(GameState.SHOP)
        gameFlow.transitionTable[GameState.SHOP] = setOf(GameState.NORMAL)
        gameFlow.registerBeginHandler(GameState.SHOP, ShopBegin())

        val calls = mutableListOf<String>()
        vm.eventScheduler.register("EVENTSHOP", triggerId = "EVENTSHOP") { calls += "EVENTSHOP" }

        // Entering SHOP fires EVENTSHOP (ON_ENTER); ShopBegin returns NORMAL so
        // we immediately exit SHOP, firing EVENTSHOP again (ON_EXIT).
        assertTrue(gameFlow.transition(GameState.SHOP))
        assertEquals(2, calls.filter { it == "EVENTSHOP" }.size)
    }

    @Test
    fun scheduleEventRegistersAndTriggersHandler() {
        gameFlow = freshGameFlow()
        val calls = mutableListOf<String>()

        gameFlow.scheduleEvent("MY_EVENT") { calls += "SCHEDULED" }

        vm.triggerEvent("MY_EVENT")
        assertTrue(calls.contains("SCHEDULED"))
    }

    @Test
    fun scheduleEventHonoursPriority() {
        gameFlow = freshGameFlow()
        val order = mutableListOf<String>()

        gameFlow.scheduleEvent("EV", priority = EventScheduler.LATER) { order += "LATER" }
        gameFlow.scheduleEvent("EV", priority = EventScheduler.PRI) { order += "PRI" }

        vm.triggerEvent("EV")
        assertEquals(listOf("PRI", "LATER"), order)
    }

    @Test
    fun noEventForStatesWithoutMapping() {
        gameFlow = freshGameFlow()
        var ran = false
        vm.eventScheduler.register("EVENTQUIT", triggerId = "x") { ran = true }

        gameFlow.triggerEvents(GameState.QUIT, TriggerType.ON_ENTER)
        assertFalse(ran)
    }

    @Test
    fun triggerEventsWithNoRegistrationIsNoop() {
        gameFlow = freshGameFlow()
        // Should not throw even with no handler registered.
        gameFlow.triggerEvents(GameState.SHOP, TriggerType.ON_ENTER)
        gameFlow.triggerEvents(GameState.NORMAL, TriggerType.PER_TURN)
    }
}
