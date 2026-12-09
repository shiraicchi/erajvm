# Design

## Context

Greenfield game flow system. References: Emuera.EM `Process.SystemProc.cs`, `Process.State.cs`; emuera-tty `vm/system.rs`. Depends on `erajvm.vm`, `erajvm.frontend`, `erajvm.config`.

## Goals / Non-Goals

**Goals:**
- State machine with all Emuera states and transitions
- BEGIN handler per state
- Save/load menu with slot UI
- Per-state event scheduler
- System variable management

**Non-Goals:**
- VM execution (core-vm-interpreter)
- Frontend rendering (console-frontend)
- Save serialization (core-vm-interpreter save-format)

## Decisions

### 1. Package: `erajvm.gameflow`
**Rationale**: Game flow logic isolated; `GameFlowManager` singleton per game.

### 2. State machine: `GameState` enum + `StateMachine`
**Decision**: `GameState` enum with all states. `StateMachine` holds `current: GameState`, `previous: GameState?`, transition table `Map<GameState, Set<GameState>>`. `transition(to)` validates, calls `onExit()`/`onEnter()`.
**Rationale**: Explicit transition table matches Emuera's hardcoded transitions; easy to test.

### 3. BEGIN handler: `BeginHandler` per state
**Decision**: `BeginHandler` interface with `handleBegin(vm: VM, gameFlow: GameFlowManager)`. Implementations: `TitleBegin`, `ShopBegin`, `TrainBegin`, etc. Registered in `GameFlowManager`.
**Rationale**: State-specific logic separated; testable; matches Emuera's BEGIN per state.

### 4. Save/Load menu: `SaveLoadMenu` in frontend
**Decision**: `SaveLoadMenu` as `ConsoleFrontend` component (uses `Stage`/`Table`). Reads save metadata via `SaveFormat.readMetadata(slot)`. Renders slot list with `SelectBox` or custom widget. On confirm, calls `VM.saveGame(slot)` / `VM.loadGame(slot)`.
**Rationale**: Frontend already has UI primitives; save metadata reading in save-format.

### 5. Event scheduler: `EventScheduler` (shared with VM)
**Decision**: Reuse VM's `EventScheduler` (from core-vm-interpreter). `GameFlowManager` calls `scheduler.triggerEvents(currentState, TriggerType.TURN)` etc. State-specific event functions registered via ERB `#EVENT` or `SCHEDULE_EVENT`.
**Rationale**: Single event system; avoids duplication.

### 6. System variables: `SystemVarManager`
**Decision**: `SystemVarManager` holds defaults per state: `Map<GameState, Map<VariableCode, Any>>`. On state enter, applies defaults for that state (only variables marked `stateSpecific=true`). Persistent variables never reset.
**Rationale**: Clean separation; matches Emuera's variable categories.

## Risks / Trade-offs

| Risk | Mitigation |
|------|------------|
| State transition completeness | Map all transitions from Emuera source; test each |
| BEGIN handler parity | Cross-check each state's BEGIN with Emuera source |
| Save menu UX | Copy Emuera's menu layout exactly; test with many slots |
| Event scheduling conflicts | Use VM's EventScheduler; test #PRI/#LATER combos |
| Variable reset bugs | Unit test each state's variable defaults; integration test transitions |