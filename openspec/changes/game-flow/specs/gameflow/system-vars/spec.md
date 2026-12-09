# Spec Delta

## Purpose

Manages state-specific system variables: defaults per state, reset on state change, persistence across save/load, matching Emuera's system variable handling in `VariableEvaluator.cs` and `vm/vars.rs`.

## ADDED Requirements

### Requirement: State-specific variable defaults
Each state SHALL define default values for relevant system variables (TURN, MONEY, SHOP_GOLD, TRAIN_COUNT, etc.).

#### Scenario: TURN reset on new game
- **WHEN** starting new game from TITLE
- **THEN** TURN = 1

#### Scenario: SHOP_GOLD reset on shop enter
- **WHEN** entering SHOP
- **THEN** SHOP_GOLD = 0

### Requirement: Variable persistence across states
Variables not state-specific SHALL persist across state transitions (MONEY, character stats, global flags).

#### Scenario: MONEY persists
- **WHEN** MONEY = 1000 in SHOP, go to TITLE, return to SHOP
- **THEN** MONEY still 1000

### Requirement: Save/load includes all system vars
Save format SHALL include all system variables; load restores them exactly.

#### Scenario: System vars round-trip
- **WHEN** save with TURN=5, MONEY=1000, SHOP_GOLD=50
- **THEN** load restores TURN=5, MONEY=1000, SHOP_GOLD=50