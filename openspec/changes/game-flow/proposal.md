# Proposal

## Why

EraJVM needs the game flow state machine that drives Emuera's screen states: TITLE, SHOP, TRAIN, etc., with BEGIN event handling, SAVEGAME/LOADGAME menus, and transitions. This matches Emuera.EM's `Process.SystemProc.cs`, `Process.State.cs` and emuera-tty's `vm/system.rs`. The state machine controls which event functions run, menu rendering, and game progression.

## What Changes

- Game state enum (TITLE, SHOP, TRAIN, etc.) with transitions
- BEGIN event processing per state
- SAVEGAME/LOADGAME menu logic (slot selection, confirmation)
- Event function scheduling per state (SHOP_EVENT, TRAIN_EVENT, etc.)
- System variable management (TURN, MONEY, etc. per state)

## Capabilities

### New Capabilities

- `gameflow/state-machine`: State enum, transitions, current state tracking
- `gameflow/begin-handler`: BEGIN event processing, state-specific initialization
- `gameflow/save-load-menu`: Save/load slot UI, confirmation, overwrite handling
- `gameflow/event-scheduler`: Per-state event function triggers (SHOP_EVENT, etc.)
- `gameflow/system-vars`: State-specific system variable defaults/reset

### Modified Capabilities

None

## Impact

- New module: `erajvm.gameflow` (depends on `erajvm.vm`, `erajvm.frontend`, `erajvm.config`)
- References:
  - Emuera.EM: `Script/Process.SystemProc.cs`, `Process.State.cs`, `Process.cs`
  - emuera-tty: `vm/system.rs`