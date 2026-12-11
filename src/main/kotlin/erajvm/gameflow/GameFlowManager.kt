package erajvm.gameflow

import erajvm.vm.EventScheduler
import erajvm.vm.Vm

/**
 * The game flow manager: holds the [StateMachine], the per-state [BeginHandler]s,
 * and the [Vm]. When the state machine enters a state, the matching
 * [BeginHandler.handleBegin] runs and may request a transition to another state.
 *
 * Mirrors Emuera's `Process.SystemProc.cs` / `Process.State.cs` game flow:
 * `BEGIN <state>` sets the system state, then the matching `begin*()` method
 * runs (e.g. `beginShop` calls `EVENTSHOP`).
 *
 * Event scheduling reuses the VM's [EventScheduler] ([task 4.5]); trigger types
 * ([ON_ENTER], [PER_TURN], [ON_INPUT], [ON_EXIT]) determine when events fire.
 */
class GameFlowManager(

    /** The VM being driven — handlers call `vm.triggerEvent` to run event functions. */
    val vm: Vm,

    /** The state machine tracking current/previous state and valid transitions. */
    val stateMachine: StateMachine = StateMachine(),

    /** Per-state system-variable defaults, applied on state enter
     *  ([task 6.3]). */
    val systemVarManager: SystemVarManager = SystemVarManager.forStore(vm.store),

) {

    /** The singleton game flow instance, set when EraJvmApplication constructs it. */
    companion object {
        var instance: GameFlowManager? = null
    }

    init {
        GameFlowManager.instance = this
    }

    private val beginHandlers = mutableMapOf<GameState, BeginHandler>()

    /** Registers a [handler] for [state]'s BEGIN logic, wired into the state
     *  machine's enter/exit hooks. On enter, [triggerEvents] fires for
     *  [TriggerType.ON_ENTER], then [systemVarManager.applyDefaults] resets
     *  state-specific variables, then the begin handler runs. On exit,
     *  [triggerEvents] fires for [TriggerType.ON_EXIT]. */
    fun registerBeginHandler(state: GameState, handler: BeginHandler) {
        beginHandlers[state] = handler
        stateMachine.registerHandler(state, object : StateHandler {
            override fun onEnter(state: GameState) {
                triggerEvents(state, TriggerType.ON_ENTER)
                val next = beginHandlers[state]?.handleBegin(vm, this@GameFlowManager)
                if (next != null) {
                    stateMachine.transition(next)
                }
            }

            override fun onExit(state: GameState) {
                triggerEvents(state, TriggerType.ON_EXIT)
            }
        })
    }

    /** Transitions to [to] through the state machine, applying [state]'s
     *  state-specific variable defaults on enter ([task 6.3]). Returns true on
     *  success. */
    fun transition(to: GameState): Boolean {
        if (!stateMachine.canTransition(to)) return false
        systemVarManager.applyDefaults(to)
        return stateMachine.transition(to)
    }

    /** Triggers every event registered for [state] under [trigger]. Maps
     *  (state, trigger) to the event function name Emuera would call at that
     *  point, then delegates to [vm.triggerEvent]. */
    fun triggerEvents(state: GameState, trigger: TriggerType) {
        val name = eventNameFor(state, trigger)
        if (name.isNotEmpty()) {
            vm.triggerEvent(name)
        }
    }

    /** Registers an event handler dynamically (the [SCHEDULE_EVENT] concept).
     *  Delegates to [vm.eventScheduler.register] so [triggerEvent] runs it with
     *  priority/single/only semantics. */
    fun scheduleEvent(
        functionName: String,
        triggerId: Any? = functionName,
        priority: Int = EventScheduler.NORMAL,
        single: Boolean = false,
        only: Boolean = false,
        handler: () -> Unit,
    ) {
        vm.eventScheduler.register(functionName, triggerId, priority, single, only, handler)
    }

    /** Maps (state, trigger) to the event function name Emuera calls at that
     *  point. Returns an empty string when no event is fired for the combo. */
    private fun eventNameFor(state: GameState, trigger: TriggerType): String {
        val base = when (state) {
            GameState.TITLE -> "EVENTTITLE"
            GameState.OPENNING -> ""
            GameState.SHOP -> "EVENTSHOP"
            GameState.TRAIN -> "EVENTTRAIN"
            GameState.AFTER_TRAIN -> "EVENTEND"
            GameState.ABLUP -> "SHOW_JUEL"
            GameState.TURNEND -> "EVENTTURNEND"
            GameState.STATUS -> "EVENTSTATUS"
            GameState.ITEM -> "EVENTITEM"
            GameState.MAP -> "EVENTMAP"
            GameState.CONFIG -> "EVENTCONFIG"
            GameState.SAVE -> "EVENTSAVE"
            GameState.LOAD -> "EVENTLOAD"
            GameState.QUIT, GameState.GAMEOVER, GameState.END -> ""
            GameState.NORMAL -> "EVENTNORMAL"
        }
        return when (trigger) {
            TriggerType.ON_ENTER, TriggerType.ON_EXIT -> base
            TriggerType.PER_TURN -> "EVENTTURN"
            TriggerType.ON_INPUT -> "EVENTINPUT"
        }.takeIf { it.isNotEmpty() } ?: ""
    }

    /** Returns true when [to] is a valid transition from the current state. */
    fun canTransition(to: GameState): Boolean = stateMachine.canTransition(to)

    /** Advances the game loop by [delta] seconds: triggers PER_TURN events for
     *  the current state, then yields to the VM/frontend. Called each render
     *  frame by the application loop (task 7.2). */
    fun update(delta: Float) {
        triggerEvents(current, TriggerType.PER_TURN)

        // QUIT returns to the title screen, as Emuera's Console.Quit() does.
        if (current == GameState.QUIT) {
            transition(GameState.TITLE)
        }
    }

    /** The current state. */
    val current: GameState get() = stateMachine.current

    /** The previous state, or null. */
    val previous: GameState? get() = stateMachine.previous

    /** Valid transitions: from-state -> set of allowed to-states. */
    val transitionTable: MutableMap<GameState, Set<GameState>> get() = stateMachine.transitionTable
}
