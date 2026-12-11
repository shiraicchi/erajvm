package erajvm.gameflow

import erajvm.vm.Vm
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout
import java.util.concurrent.TimeUnit.SECONDS

/** BEGIN handlers: state initialisation, event triggering, and next-state choice (task 3.7). */
@Timeout(value = 30, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class BeginHandlerTest {

    private lateinit var vm: Vm
    private lateinit var gameFlow: GameFlowManager

    private fun freshGameFlow(): GameFlowManager {
        vm = Vm()
        return GameFlowManager(vm)
    }

    private fun registerEvent(name: String): MutableList<String> {
        val calls = mutableListOf<String>()
        vm.eventScheduler.register(name, triggerId = name) { calls += name }
        return calls
    }

    @Test
    fun titleBeginReturnsOpening() {
        gameFlow = freshGameFlow()
        val handler = TitleBegin()
        assertEquals(GameState.OPENNING, handler.handleBegin(vm, gameFlow))
    }

    @Test
    fun shopBeginReturnsNormal() {
        gameFlow = freshGameFlow()
        val handler = ShopBegin()
        assertEquals(GameState.NORMAL, handler.handleBegin(vm, gameFlow))
    }

    @Test
    fun trainBeginReturnsNormal() {
        gameFlow = freshGameFlow()
        val handler = TrainBegin()
        assertEquals(GameState.NORMAL, handler.handleBegin(vm, gameFlow))
    }

    @Test
    fun afterTrainBeginReturnsNormal() {
        gameFlow = freshGameFlow()
        val handler = AfterTrainBegin()
        assertEquals(GameState.NORMAL, handler.handleBegin(vm, gameFlow))
    }

    @Test
    fun turnendBeginReturnsNormal() {
        gameFlow = freshGameFlow()
        val handler = TurnendBegin()
        assertEquals(GameState.NORMAL, handler.handleBegin(vm, gameFlow))
    }

    @Test
    fun ablupBeginStays() {
        gameFlow = freshGameFlow()
        val handler = AblupBegin()
        assertNull(handler.handleBegin(vm, gameFlow))
    }

    @Test
    fun saveBeginStays() {
        gameFlow = freshGameFlow()
        val handler = SaveBegin()
        assertNull(handler.handleBegin(vm, gameFlow))
    }

    @Test
    fun loadBeginStays() {
        gameFlow = freshGameFlow()
        val handler = LoadBegin()
        assertNull(handler.handleBegin(vm, gameFlow))
    }

    @Test
    fun screenBeginHandlersReturnNormal() {
        gameFlow = freshGameFlow()
        assertEquals(GameState.NORMAL, StatusBegin().handleBegin(vm, gameFlow))
        assertEquals(GameState.NORMAL, ItemBegin().handleBegin(vm, gameFlow))
        assertEquals(GameState.NORMAL, MapBegin().handleBegin(vm, gameFlow))
        assertEquals(GameState.NORMAL, ConfigBegin().handleBegin(vm, gameFlow))
    }

    @Test
    fun gameFlowManagerCallsHandlerOnStateEnter() {
        gameFlow = freshGameFlow()
        val entered = mutableListOf<GameState>()

        // Set up transitions: NORMAL -> TITLE -> NORMAL
        gameFlow.transitionTable[GameState.NORMAL] = setOf(GameState.TITLE)
        gameFlow.transitionTable[GameState.TITLE] = setOf(GameState.NORMAL)

        gameFlow.registerBeginHandler(GameState.TITLE, object : BeginHandler {
            override fun handleBegin(vm: Vm, gameFlow: GameFlowManager): GameState? {
                entered += GameState.TITLE
                return GameState.NORMAL
            }
        })

        // Transitioning to TITLE triggers the handler, which returns NORMAL,
        // so we end up in NORMAL with TITLE as previous.
        assertTrue(gameFlow.transition(GameState.TITLE))
        assertEquals(GameState.NORMAL, gameFlow.current)
        assertEquals(GameState.TITLE, gameFlow.previous)
        assertEquals(listOf(GameState.TITLE), entered)
    }

    @Test
    fun gameFlowManagerHandlerReturningNullStaysInState() {
        gameFlow = freshGameFlow()
        var handleCalled = false

        gameFlow.transitionTable[GameState.NORMAL] = setOf(GameState.SHOP)
        gameFlow.transitionTable[GameState.SHOP] = setOf(GameState.NORMAL)
        gameFlow.registerBeginHandler(GameState.SHOP, object : BeginHandler {
            override fun handleBegin(vm: Vm, gameFlow: GameFlowManager): GameState? {
                handleCalled = true
                return null // stay in SHOP
            }
        })

        assertTrue(gameFlow.transition(GameState.SHOP))
        assertEquals(GameState.SHOP, gameFlow.current)
        assertEquals(GameState.NORMAL, gameFlow.previous)
        assertTrue(handleCalled)
    }

    @Test
    fun canTransitionReportsTableMembership() {
        gameFlow = freshGameFlow()
        gameFlow.transitionTable[GameState.NORMAL] = setOf(GameState.TITLE, GameState.SHOP)
        assertTrue(gameFlow.canTransition(GameState.TITLE))
        assertTrue(gameFlow.canTransition(GameState.SHOP))
        assertFalse(gameFlow.canTransition(GameState.SAVE))
    }
}
