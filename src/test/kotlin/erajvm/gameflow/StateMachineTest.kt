package erajvm.gameflow

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout
import java.util.concurrent.TimeUnit.SECONDS

/** StateMachine: transitions, onEnter/onExit hooks, invalid-transition rejection (task 2.5). */
@Timeout(value = 30, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class StateMachineTest {

    private val events = mutableListOf<String>()

    private class TrackingHandler(private val name: String, private val log: MutableList<String>) : StateHandler {
        override fun onEnter(state: GameState) { log += "enter $name -> ${state.code}" }
        override fun onExit(state: GameState) { log += "exit $name <- ${state.code}" }
    }

    private fun newMachine(): StateMachine {
        events.clear()
        val sm = StateMachine()
        // NORMAL can go to TITLE, SHOP, TRAIN (all valid BEGIN targets from Normal)
        sm.transitionTable[GameState.NORMAL] = setOf(GameState.TITLE, GameState.SHOP, GameState.TRAIN)
        // TITLE can go to SHOP, TRAIN, SAVE, LOAD, NORMAL
        sm.transitionTable[GameState.TITLE] = setOf(GameState.SHOP, GameState.TRAIN, GameState.SAVE, GameState.LOAD, GameState.NORMAL)
        // SHOP can go to TITLE, SAVE, LOAD, NORMAL (NOT TRAIN directly)
        sm.transitionTable[GameState.SHOP] = setOf(GameState.TITLE, GameState.SAVE, GameState.LOAD, GameState.NORMAL)
        // TRAIN can go to TITLE, SAVE, LOAD, NORMAL
        sm.transitionTable[GameState.TRAIN] = setOf(GameState.TITLE, GameState.SAVE, GameState.LOAD, GameState.NORMAL)
        return sm
    }

    @Test
    fun defaultStateIsNormal() {
        val sm = StateMachine()
        assertEquals(GameState.NORMAL, sm.current)
        assertNull(sm.previous)
    }

    @Test
    fun validTransitionUpdatesCurrentAndPrevious() {
        val sm = newMachine()
        sm.registerHandler(GameState.NORMAL, TrackingHandler("NORMAL", events))
        sm.registerHandler(GameState.SHOP, TrackingHandler("SHOP", events))

        assertTrue(sm.transition(GameState.SHOP))
        assertEquals(GameState.SHOP, sm.current)
        assertEquals(GameState.NORMAL, sm.previous)
        assertEquals(listOf("exit NORMAL <- 65535", "enter SHOP -> 80"), events)
    }

    @Test
    fun chainedTransitionsTrackPrevious() {
        val sm = newMachine()
        sm.registerHandler(GameState.NORMAL, TrackingHandler("NORMAL", events))
        sm.registerHandler(GameState.TITLE, TrackingHandler("TITLE", events))
        sm.registerHandler(GameState.SHOP, TrackingHandler("SHOP", events))

        assertTrue(sm.transition(GameState.TITLE))
        assertTrue(sm.transition(GameState.SHOP))

        assertEquals(GameState.SHOP, sm.current)
        assertEquals(GameState.TITLE, sm.previous)
        assertEquals(
            listOf(
                "exit NORMAL <- 65535",
                "enter TITLE -> 0",
                "exit TITLE <- 0",
                "enter SHOP -> 80",
            ),
            events,
        )
    }

    @Test
    fun invalidTransitionRejected() {
        val sm = newMachine()
        sm.registerHandler(GameState.SHOP, TrackingHandler("SHOP", events))

        // First get into SHOP state
        assertTrue(sm.transition(GameState.SHOP))
        events.clear()

        // SHOP cannot go to TRAIN directly
        assertFalse(sm.transition(GameState.TRAIN))
        assertEquals(GameState.SHOP, sm.current) // unchanged
        assertTrue(events.isEmpty())
    }

    @Test
    fun canTransitionReportsValidity() {
        val sm = newMachine()
        assertTrue(sm.canTransition(GameState.SHOP))   // NORMAL -> SHOP: valid
        assertTrue(sm.canTransition(GameState.TRAIN))  // NORMAL -> TRAIN: valid
        assertFalse(sm.canTransition(GameState.SAVE))  // NORMAL -> SAVE: not in table
    }

    @Test
    fun hooksCalledOnEveryTransition() {
        val sm = newMachine()
        sm.registerHandler(GameState.NORMAL, TrackingHandler("NORMAL", events))
        sm.registerHandler(GameState.TITLE, TrackingHandler("TITLE", events))
        sm.registerHandler(GameState.SHOP, TrackingHandler("SHOP", events))

        sm.transition(GameState.TITLE)
        sm.transition(GameState.SHOP)

        assertEquals(GameState.SHOP, sm.current)
        assertEquals(GameState.TITLE, sm.previous)
        assertEquals(
            listOf(
                "exit NORMAL <- 65535",
                "enter TITLE -> 0",
                "exit TITLE <- 0",
                "enter SHOP -> 80",
            ),
            events,
        )
    }
}
