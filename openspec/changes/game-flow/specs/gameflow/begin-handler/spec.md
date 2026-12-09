# Spec Delta

## Purpose

Processes the BEGIN event for each state, executing state-specific initialization: variable setup, event scheduling, console layout, per `Process.SystemProc.cs` BEGIN handling and `vm/system.rs`.

## ADDED Requirements

### Requirement: BEGIN event per state
The system SHALL execute BEGIN event function when entering each state, with state-specific logic.

#### Scenario: TITLE BEGIN
- **WHEN** entering TITLE
- **THEN** initializes title screen: loads title graphic, plays title BGM, shows menu

#### Scenario: SHOP BEGIN
- **WHEN** entering SHOP
- **THEN** initializes shop: sets up shop variables, schedules SHOP_EVENT, shows shop menu

#### Scenario: TRAIN BEGIN
- **WHEN** entering TRAIN
- **THEN** initializes training: sets up train variables, schedules TRAIN_EVENT

#### Scenario: STATUS BEGIN
- **WHEN** entering STATUS
- **THEN** shows character status screen

### Requirement: BEGIN function execution
BEGIN SHALL be executed as a normal event function (CALL BEGIN), supporting all VM features (variables, CALL, JUMP, HTML_PRINT).

#### Scenario: BEGIN uses VM features
- **WHEN** BEGIN contains CALL SUB_INIT
- **THEN** SUB_INIT executes normally

### Requirement: State-specific variable initialization
BEGIN SHALL initialize state-specific system variables (e.g., SHOP_GOLD, TRAIN_COUNT) to defaults.

#### Scenario: Shop variables initialized
- **WHEN** SHOP BEGIN runs
- **THEN** SHOP_GOLD = 0; SHOP_STOCK refreshed