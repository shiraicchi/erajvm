# Spec Delta

## Purpose

Implements Emuera binary save format reader/writer for byte-compatible save files, matching `Runtime/Utils/EraBinaryDataReader.cs`, `EraBinaryDataWriter.cs`, `vm/erasav.rs`, and `vm/save.rs`, enabling seamless save exchange between EraJVM and Emuera.exe.

## ADDED Requirements

### Requirement: Binary save header
The VM SHALL write/read save files starting with Emuera binary header: magic bytes "ERASAV", version, timestamp, and metadata per `EraBinaryDataWriter.cs` header structure and `vm/erasav.rs` `SaveHeader`.

#### Scenario: Written save has correct header
- **WHEN** SAVEGAME creates binary save
- **THEN** file starts with "ERASAV" magic, correct version, timestamp

#### Scenario: Reader validates header
- **WHEN** LOADGAME reads binary save
- **THEN** validates magic bytes, version compatibility; rejects invalid

### Requirement: Variable data serialization
The VM SHALL serialize all variable state (built-in, character, global, local, arrays) in Emuera's exact order and format per `VariableEvaluator.SaveToStreamBinary` and `vm/save.rs` `save_variables`.

#### Scenario: Built-in variables serialized in code order
- **WHEN** save writes variables
- **THEN** built-ins written by VariableCode enum order

#### Scenario: Character variables serialized per character
- **WHEN** save writes character data
- **THEN** each character's variables written in CharacterData field order

#### Scenario: Global variables include CSV-defined sizes
- **WHEN** save writes globals
- **THEN** each global written with size from GAMEBASE/VariableSize CSV

#### Scenario: Arrays serialized with dimensions
- **WHEN** save writes array variables
- **THEN** dimension sizes written followed by all elements in row-major order

### Requirement: Game flow state serialization
The VM SHALL serialize current game state (TITLE/SHOP/TRAIN/etc.), call stack, event queue, and system variables per `Process.SystemProc.cs` and `vm/system.rs`.

#### Scenario: Current state saved
- **WHEN** in SHOP state, save executed
- **THEN** save contains State.SHOP; load restores to SHOP

#### Scenario: Call stack saved
- **WHEN** save during nested CALL
- **THEN** all call frames with instruction pointers saved

#### Scenario: Event queue saved
- **WHEN** save with pending #LATER events
- **THEN** event queue serialized; events fire after load

### Requirement: RNG state serialization
The VM SHALL serialize full SFMT state (624 uint32 + index) per `vm/erasav.rs` RNG section.

#### Scenario: RNG state round-trips
- **WHEN** save then load
- **THEN** next random call produces same value as without save/load

### Requirement: Resource references serialization
The VM SHALL serialize graphics buffer (G*), sound, and resource references by ID/name per `AppContents.cs` and `resources.rs`.

#### Scenario: Sprite references saved by ID
- **WHEN** save with G1=character.png
- **THEN** save stores G1's resource ID; load resolves to same sprite

### Requirement: Text save format compatibility
The VM SHALL also support Emuera text save format (EraDataStream) per `Runtime/Utils/EraDataStream.cs` and `vm/textsav.rs` for backward compatibility and debugging.

#### Scenario: Text save human-readable
- **WHEN** text save written
- **THEN** file contains key=value lines parseable by Emuera

#### Scenario: Text load restores state
- **WHEN** text save loaded
- **THEN** game state restored equivalently to binary load

### Requirement: Save version compatibility
The VM SHALL read saves from Emuera.EM target version and write saves loadable by Emuera.EM, with graceful handling of version differences per `vm/erasav.rs` version negotiation.

#### Scenario: Emuera save loads in EraJVM
- **WHEN** Emuera.exe save file loaded
- **THEN** game state restored correctly; no data loss

#### Scenario: EraJVM save loads in Emuera
- **WHEN** EraJVM save file loaded in Emuera.exe
- **THEN** game state restored correctly; no data loss

### Requirement: Save slot management
The VM SHALL support multiple save slots (SAVE0, SAVE1, ...) with slot metadata (timestamp, playtime, location) per Emuera's save menu.

#### Scenario: Multiple slots independent
- **WHEN** save to slot 0 and slot 1
- **THEN** each contains independent game state

#### Scenario: Slot metadata displayed
- **WHEN** save menu opens
- **THEN** each slot shows timestamp, playtime, current location