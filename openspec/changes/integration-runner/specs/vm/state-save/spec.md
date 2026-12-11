# Spec Delta

## Purpose

Whole-`VariableStore` save/restore for SAVEGAME-level saves: what Emuera's `SAVEGAME` snapshots — built-in variables, characters (from templates and play), globals, user `#DIM` arrays, RNG state — in the existing binary and text save formats, so TITLE→SHOP→TRAIN→SAVE→LOAD works and saves stay byte-compatible with Emuera, both ways.

## ADDED Requirements

### Requirement: Whole-state binary snapshot
The system SHALL serialize and restore a full variable state in Emuera's binary save format: the SAVEDATA packet plus the eramaker character section (every character's variables in Emuera's order), globals, user-declared arrays, and the SFMT RNG state — written and read in Emuera's exact section order.

#### Scenario: State save round trip in-memory
- **WHEN** a game state (characters added from templates, variables set, RNG advanced) is saved to binary and reloaded into a fresh store
- **THEN** every variable, character, and the next RNG outputs match the saved state

#### Scenario: Emuera-written state loads
- **WHEN** a full-state save written by Emuera.exe is loaded
- **THEN** the store reflects the saved variables and characters

### Requirement: Text save format completeness
The system SHALL write the complete Emuera text save format: the existing SAVEDATA text sections plus the eramaker character/globals sections, so an EraJVM-written text save is loadable by Emuera.

#### Scenario: Text save round trip
- **WHEN** a full state is written in text format and reloaded
- **THEN** the restored state matches, and the written file's section structure matches Emuera's text-save layout

### Requirement: SAVEGAME drives state saves
The system SHALL connect SAVEGAME/LOADGAME (slot flow, quick save/load) to the whole-state snapshot: saving a slot captures the full variable state with slot metadata, and loading restores it.

#### Scenario: Save and load a slot
- **WHEN** a game saves to slot 0, variables change, then slot 0 is loaded
- **THEN** the pre-save state is restored (variables, characters, RNG sequence)

#### Scenario: Multiple independent slots
- **WHEN** two slots are saved with different states and each is loaded in turn
- **THEN** each load restores its own saved state
