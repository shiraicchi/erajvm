# Spec Delta

## Purpose

Schedules and triggers per-state event functions: SHOP_EVENT, TRAIN_EVENT, STATUS_EVENT, etc., with correct timing and priority, matching `vm/system.rs` event scheduling.

## ADDED Requirements

### Requirement: Per-state event functions
Each state SHALL have associated event functions triggered at specific times: onEnter (BEGIN), per-turn, onInput, onExit.

#### Scenario: SHOP_EVENT per turn
- **WHEN** in SHOP state, turn advances
- **THEN** SHOP_EVENT triggered

#### Scenario: TRAIN_EVENT on input
- **WHEN** in TRAIN state, user selects training
- **THEN** TRAIN_EVENT triggered with selection

### Requirement: Event function priority
Event functions SHALL support #PRI, #LATER, #SINGLE, #ONLY attributes per VM event system.

#### Scenario: #PRI event runs first
- **WHEN** multiple SHOP_EVENT handlers, one #PRI
- **THEN** #PRI handler executes before others

### Requirement: Event scheduling API
VM/SystemProc SHALL expose: `scheduleEvent(state, functionName, attributes)`, `triggerEvents(state, triggerType)`.

#### Scenario: Schedule custom event
- **WHEN** script calls `SCHEDULE_EVENT "SHOP", "MY_EVENT", "#PRI"`
- **THEN** MY_EVENT added to SHOP event queue with PRI attribute