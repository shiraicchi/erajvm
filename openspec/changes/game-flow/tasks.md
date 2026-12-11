# Tasks

## 1. Project Setup

- [x] 1.1 Create `erajvm.gameflow` package; verify Gradle builds — file: references/emuera-em/Emuera/Runtime/Script/Process.SystemProc.cs

## 2. State Machine (gameflow/state-machine)

- [x] 2.1 Define `GameState` enum with all Emuera states (match Process.State.cs ordinals) — file: references/emuera-em/Emuera/Runtime/Script/Process.State.cs
- [x] 2.2 Implement `StateMachine`: `current`, `previous`, `transitionTable`, `transition(to)` — file: references/emuera-em/Emuera/Runtime/Script/Process.SystemProc.cs
- [x] 2.3 Implement `onEnter()`/`onExit()` hooks per state — file: references/emuera-em/Emuera/Runtime/Script/Process.SystemProc.cs
- [x] 2.4 Expose `currentState` to VM (SYSTEM.STATE variable) — file: references/emuera-em/Emuera/Runtime/Script/Statements/Variable/VariableCode.cs
- [x] 2.5 Write state machine tests: all valid/invalid transitions — file: references/emuera-em/Emuera/Runtime/Script/Process.SystemProc.cs

## 3. BEGIN Handler (gameflow/begin-handler)

- [x] 3.1 Define `BeginHandler` interface: `handleBegin(vm, gameFlow)` — file: references/emuera-em/Emuera/Runtime/Script/Process.SystemProc.cs
- [x] 3.2 Implement `TitleBegin`: init title graphic, BGM, menu — file: references/emuera-em/Emuera/Runtime/Script/Process.SystemProc.cs
- [x] 3.3 Implement `ShopBegin`: init shop vars, schedule SHOP_EVENT, show menu — file: references/emuera-em/Emuera/Runtime/Script/Process.SystemProc.cs
- [x] 3.4 Implement `TrainBegin`: init train vars, schedule TRAIN_EVENT — file: references/emuera-em/Emuera/Runtime/Script/Process.SystemProc.cs
- [x] 3.5 Implement `StatusBegin`, `ItemBegin`, `MapBegin`, `SaveBegin`, `LoadBegin`, `ConfigBegin` — file: references/emuera-em/Emuera/Runtime/Script/Process.SystemProc.cs
- [x] 3.6 Register handlers in `GameFlowManager`; call on state enter — file: references/emuera-em/Emuera/Runtime/Script/Process.SystemProc.cs
- [x] 3.7 Write BEGIN handler tests; verify variable init per state — file: sample/ERB/TEST.ERB

## 4. Save/Load Menu (gameflow/save-load-menu)

- [x] 4.1 Implement `SaveLoadMenu` component in frontend (Scene2d Table) — file: references/emuera-em/Emuera/Runtime/Script/Process.SystemProc.cs
- [x] 4.2 Implement slot metadata reading: `SaveFormat.readMetadata(slot) -> SaveMeta?` — file: references/emuera-em/Emuera/Runtime/Utils/EraBinaryDataReader.cs
- [x] 4.3 Render slot list: number, timestamp, playtime, location, thumbnail — file: references/emuera-em/Emuera/Runtime/Script/Process.SystemProc.cs
- [x] 4.4 Implement keyboard/mouse selection; overwrite/load confirmation dialogs — file: references/emuera-em/Emuera/Runtime/Script/Process.SystemProc.cs
- [x] 4.5 On confirm: call `VM.saveGame(slot)` / `VM.loadGame(slot)` — file: references/emuera-em/Emuera/Runtime/Script/Process.SystemProc.cs
- [x] 4.6 Implement quick save (F5) / quick load (F9) to SAVE0 — file: references/emuera-em/Emuera/Runtime/Script/Process.SystemProc.cs
- [x] 4.7 Write save/load menu tests — file: references/emuera-em/Emuera/Runtime/Script/Process.SystemProc.cs

## 5. Event Scheduler (gameflow/event-scheduler)

- [x] 5.1 Reuse VM's `EventScheduler` (from core-vm-interpreter) — file: references/emuera-em/Emuera/Runtime/Script/Process.cs
- [x] 5.2 Define trigger types: `ON_ENTER`, `PER_TURN`, `ON_INPUT`, `ON_EXIT` — file: references/emuera-em/Emuera/Runtime/Script/Process.SystemProc.cs
- [x] 5.3 `GameFlowManager` calls `scheduler.triggerEvents(state, trigger)` at appropriate times — file: references/emuera-em/Emuera/Runtime/Script/Process.SystemProc.cs
- [x] 5.4 Support `SCHEDULE_EVENT` command for dynamic registration — file: references/emuera-em/Emuera/Runtime/Script/Process.cs
- [x] 5.5 Write event scheduler tests per state — file: sample/ERB/TEST.ERB

## 6. System Variables (gameflow/system-vars)

- [x] 6.1 Define `SystemVarManager`: `defaults: Map<GameState, Map<VariableCode, Any>>` — file: references/emuera-em/Emuera/Runtime/Script/Statements/Variable/VariableCode.cs
- [x] 6.2 Populate defaults from Emuera source (TURN=1, MONEY=0, etc. per state) — file: references/emuera-em/Emuera/Runtime/Script/Statements/Variable/VariableData.cs
- [x] 6.3 On state enter: apply state-specific defaults (only `stateSpecific` vars) — file: references/emuera-em/Emuera/Runtime/Script/Process.SystemProc.cs
- [x] 6.4 Mark persistent vs state-specific variables — file: references/emuera-em/Emuera/Runtime/Script/Statements/Variable/VariableData.cs
- [x] 6.5 Ensure save/load includes all system vars (via core-vm-interpreter) — file: references/emuera-em/Emuera/Runtime/Script/Statements/Variable/VariableEvaluator.cs
- [x] 6.6 Write system var tests: persistence, reset, save/load round-trip — file: references/emuera-em/Emuera/Runtime/Script/Statements/Variable/VariableEvaluator.cs

## 7. Integration

- [x] 7.1 `GameFlowManager` singleton: holds `StateMachine`, `BeginHandlers`, `SystemVarManager` — file: references/emuera-em/Emuera/Runtime/Script/Process.SystemProc.cs
- [x] 7.2 Main game loop: `update()` → `StateMachine` → `EventScheduler` → `VM` → `Frontend` — file: references/emuera-em/Emuera/Runtime/Script/Process.SystemProc.cs
- [x] 7.3 Handle QUIT: `StateMachine.transition(TITLE)` or exit — file: references/emuera-em/Emuera/Runtime/Script/Process.cs
- [x] 7.4 Connect config: window size, fullscreen applied on state change — file: references/emuera-em/Emuera/Runtime/Config/ConfigData.cs

## 8. Testing

- [ ] 8.1 Run `sample/ERB/TEST.ERB` — verify game flow CHECKs pass — file: sample/ERB/TEST.ERB
- [ ] 8.2 Run `compat/ERB/SYSTEM.ERB` — verify state/flow CHECKs pass — file: compat/ERB/SYSTEM.ERB
- [ ] 8.3 Test full game: TITLE → SHOP → TRAIN → STATUS → SAVE → LOAD → TITLE — file: references/emuera-em/Emuera/Runtime/Script/Process.SystemProc.cs
- [ ] 8.4 Test save/load menu with multiple slots — file: references/emuera-em/Emuera/Runtime/Script/Process.SystemProc.cs
- [ ] 8.5 Test quick save/load (F5/F9) — file: references/emuera-em/Emuera/Runtime/Script/Process.SystemProc.cs
- [ ] 8.6 Test state-specific variable behavior — file: references/emuera-em/Emuera/Runtime/Script/Statements/Variable/VariableData.cs

## Workflow follow-up

- Archive the change after all tasks complete and tests pass.
- Verify the archived result.
