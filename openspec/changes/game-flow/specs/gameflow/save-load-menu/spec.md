# Spec Delta

## Purpose

Implements SAVEGAME/LOADGAME menus: slot listing (SAVE0-SAVE9+), metadata display (timestamp, playtime, location), slot selection, overwrite confirmation, and save/load execution, matching Emuera's save/load menu in `SystemProc.cs` and `vm/system.rs`.

## ADDED Requirements

### Requirement: Save menu rendering
The menu SHALL display all save slots with: slot number, timestamp, playtime, current location/state, screenshot thumbnail (if available).

#### Scenario: Save slot listed
- **WHEN** save menu opened with 3 saves
- **THEN** shows SAVE0, SAVE1, SAVE2 with metadata

#### Scenario: Empty slot shown
- **WHEN** slot never used
- **THEN** shows "Empty" with no metadata

### Requirement: Slot selection and confirmation
User SHALL select slot via keyboard/mouse; overwrite confirmation for non-empty slots; cancel returns to game.

#### Scenario: Overwrite confirmation
- **WHEN** selecting non-empty slot for save
- **THEN** shows "Overwrite?" dialog; Yes saves, No returns

#### Scenario: Load confirmation
- **WHEN** selecting slot for load
- **THEN** shows "Load this save?" dialog; Yes loads, No returns

### Requirement: Save/load execution
On confirmation, SHALL call VM save/load (binary format) and return to previous state.

#### Scenario: Save executes
- **WHEN** save confirmed
- **THEN** VM serializes state to slot file; returns to game

#### Scenario: Load executes
- **WHEN** load confirmed
- **THEN** VM deserializes state; restores game; returns to game

### Requirement: Quick save/load (F5/F9)
SHALL support quick save/load to default slot (SAVE0) without menu.

#### Scenario: Quick save
- **WHEN** F5 pressed
- **THEN** saves to SAVE0 silently; shows "Saved" message

#### Scenario: Quick load
- **WHEN** F9 pressed
- **THEN** loads from SAVE0; restores game