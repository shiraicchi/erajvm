package erajvm.gameflow

import erajvm.vm.VariableCode
import erajvm.vm.VariableStore
import erajvm.vm.Vm
import erajvm.vm.index
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.jupiter.api.Timeout
import java.util.concurrent.TimeUnit.SECONDS

/** SystemVarManager: per-state defaults, state-specific vs persistent vars,
 *  and application on state enter (task 6.6). */
@Timeout(value = 30, unit = SECONDS, threadMode = Timeout.ThreadMode.SEPARATE_THREAD)
class SystemVarManagerTest {

    private lateinit var vm: Vm
    private lateinit var gameFlow: GameFlowManager

    private fun freshGameFlow(): GameFlowManager {
        vm = Vm()
        return GameFlowManager(vm)
    }

    @Test
    fun persistentVariableCarriesAcrossStateChange() {
        gameFlow = freshGameFlow()
        gameFlow.transitionTable[GameState.NORMAL] = setOf(GameState.TRAIN)
        gameFlow.transitionTable[GameState.TRAIN] = setOf(GameState.NORMAL)

        // MONEY is persistent: setting it before entering TRAIN keeps it.
        vm.store.dataIntegerArray[VariableCode.MONEY.index][0] = 500
        assertTrue(gameFlow.transition(GameState.TRAIN))
        assertEquals(500L, vm.store.dataIntegerArray[VariableCode.MONEY.index][0])
    }

    @Test
    fun trainEnterResetsStateSpecificVariables() {
        gameFlow = freshGameFlow()
        gameFlow.transitionTable[GameState.NORMAL] = setOf(GameState.TRAIN)
        gameFlow.transitionTable[GameState.TRAIN] = setOf(GameState.NORMAL)

        // Scribble over every train-specific variable before entering TRAIN.
        vm.store.dataIntegerArray[VariableCode.ASSIPLAY.index][0] = 999
        vm.store.dataIntegerArray[VariableCode.PREVCOM.index][0] = 42
        vm.store.dataIntegerArray[VariableCode.NEXTCOM.index][0] = 42
        vm.store.dataIntegerArray[VariableCode.TFLAG.index].fill(7)
        assertTrue(gameFlow.transition(GameState.TRAIN))

        assertEquals(0L, vm.store.dataIntegerArray[VariableCode.ASSIPLAY.index][0])
        assertEquals(-1L, vm.store.dataIntegerArray[VariableCode.PREVCOM.index][0])
        assertEquals(-1L, vm.store.dataIntegerArray[VariableCode.NEXTCOM.index][0])
        assertTrue(vm.store.dataIntegerArray[VariableCode.TFLAG.index].all { it == 0L })
    }

    @Test
    fun trainEnterResetsStringArray() {
        gameFlow = freshGameFlow()
        gameFlow.transitionTable[GameState.NORMAL] = setOf(GameState.TRAIN)
        gameFlow.transitionTable[GameState.TRAIN] = setOf(GameState.NORMAL)

        vm.store.dataStringArray[VariableCode.TSTR.index].fill("dirty")
        assertTrue(gameFlow.transition(GameState.TRAIN))

        assertTrue(vm.store.dataStringArray[VariableCode.TSTR.index].all { it == "" })
    }

    @Test
    fun nonTrainStateDoesNotResetTrainVars() {
        gameFlow = freshGameFlow()
        gameFlow.transitionTable[GameState.NORMAL] = setOf(GameState.SHOP)
        gameFlow.transitionTable[GameState.SHOP] = setOf(GameState.NORMAL)

        vm.store.dataIntegerArray[VariableCode.ASSIPLAY.index][0] = 999
        assertTrue(gameFlow.transition(GameState.SHOP))

        // SHOP has no state-specific defaults; ASSIPLAY is untouched.
        assertEquals(999L, vm.store.dataIntegerArray[VariableCode.ASSIPLAY.index][0])
    }

    @Test
    fun applyDefaultsDirectlyResetsTrainVars() {
        val store = VariableStore()
        val svm = SystemVarManager.forStore(store)

        store.dataIntegerArray[VariableCode.ASSIPLAY.index][0] = 999
        store.dataIntegerArray[VariableCode.PREVCOM.index][0] = 42
        store.dataIntegerArray[VariableCode.TFLAG.index].fill(5)
        svm.applyDefaults(GameState.TRAIN)

        assertEquals(0L, store.dataIntegerArray[VariableCode.ASSIPLAY.index][0])
        assertEquals(-1L, store.dataIntegerArray[VariableCode.PREVCOM.index][0])
        assertTrue(store.dataIntegerArray[VariableCode.TFLAG.index].all { it == 0L })
    }

    @Test
    fun applyDefaultsDoesNotResetPersistentVars() {
        val store = VariableStore()
        val svm = SystemVarManager.forStore(store)

        store.dataIntegerArray[VariableCode.MONEY.index][0] = 12345
        svm.applyDefaults(GameState.TRAIN)

        assertEquals(12345L, store.dataIntegerArray[VariableCode.MONEY.index][0])
    }

    @Test
    fun applyDefaultsNoopForStatesWithoutDefaults() {
        val store = VariableStore()
        val svm = SystemVarManager.forStore(store)

        store.dataIntegerArray[VariableCode.ASSIPLAY.index][0] = 999
        // SHOP has no defaults entry; nothing should change and nothing should throw.
        svm.applyDefaults(GameState.SHOP)

        assertEquals(999L, store.dataIntegerArray[VariableCode.ASSIPLAY.index][0])
    }

    @Test
    fun stateSpecificMarksOnlyTrainVars() {
        val store = VariableStore()
        val svm = SystemVarManager.forStore(store)

        assertTrue(VariableCode.ASSIPLAY in svm.stateSpecific)
        assertTrue(VariableCode.PREVCOM in svm.stateSpecific)
        assertTrue(VariableCode.TFLAG in svm.stateSpecific)
        assertTrue(VariableCode.TSTR in svm.stateSpecific)
        assertFalse(VariableCode.MONEY in svm.stateSpecific)
        assertFalse(VariableCode.DAY in svm.stateSpecific)
    }
}
