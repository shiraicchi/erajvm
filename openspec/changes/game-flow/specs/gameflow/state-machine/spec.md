# Spec Delta

## Purpose

Implements Emuera's game state machine: TITLE, SHOP, TRAIN, STATUS, ITEM, MAP, etc., with valid transitions, per `Process.State.cs` and `vm/system.rs`.

## ADDED Requirements

### Requirement: State enum
The system SHALL define all Emuera game states: `TITLE`, `SHOP`, `TRAIN`, `STATUS`, `ITEM`, `MAP`, `SAVE`, `LOAD`, `CONFIG`, `QUIT`, `GAMEOVER`, `END`, plus internal states.

#### Scenario: State values match Emuera
- **WHEN** comparing State enum to Emuera's Process.State
- **THEN** all states present with same ordinal values

### Requirement: Valid transitions
The system SHALL enforce valid state transitions (e.g., TITLE → SHOP via BEGIN, SHOP → TITLE via QUIT, SAVE → previous state).

#### Scenario: Valid transition allowed
- **WHEN** current=TITLE, request=SHOP
- **THEN** transition succeeds; new current=SHOP

#### Scenario: Invalid transition rejected
- **WHEN** current=SHOP, request=TRAIN (not directly allowed)
- **THEN** transition rejected; stays SHOP

### Requirement: State entry/exit actions
Each state SHALL have `onEnter()` and `onExit()` hooks for initialization/cleanup (console clear, event scheduling, variable reset).

#### Scenario: SHOP onEnter clears console
- **WHEN** entering SHOP state
- **THEN** console cleared; SHOP_EVENT scheduled

#### Scenario: TITLE onExit saves state
- **WHEN** leaving TITLE state
- **THEN** title screen state saved (for return)

### Requirement: Current state accessible
VM and frontend SHALL read current state for conditional logic (e.g., `IF STATE = SHOP`).

#### Scenario: STATE variable reflects current
- **WHEN** in SHOP state
- **THEN** SYSTEM.STATE returns SHOP code