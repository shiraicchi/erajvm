# Spec Delta

## Purpose

Defines the canonical registry of all Emuera config keys with Japanese/English names, types, defaults, validation ranges, and UI categories, matching `ConfigCode.cs` and `config_names.rs`.

## ADDED Requirements

### Requirement: Config key metadata
Each config key SHALL have: canonical code (enum), Japanese name, English name, type (INT, BOOL, STR, PATH, ENUM), default value, min/max (for INT), allowed values (for ENUM), category/tab for settings UI.

#### Scenario: Key metadata complete
- **WHEN** registry queried for "WINDOW_WIDTH"
- **THEN** returns: code=WINDOW_WIDTH, ja="ウィンドウ幅", en="Window Width", type=INT, default=800, min=320, max=1920, category="Display"

### Requirement: All Emuera.EM keys present
The registry SHALL include all keys from Emuera.NET1824+v22+EMv18+EEv56 `ConfigCode.cs` (display, sound, input, game, system, compatibility, etc.).

#### Scenario: Key count matches Emuera
- **WHEN** counting registry entries
- **THEN** count equals Emuera's ConfigCode enum size

### Requirement: Key lookup by code/name
The registry SHALL support lookup by enum code, Japanese name, and English name.

#### Scenario: Lookup by Japanese name
- **WHEN** lookup "ウィンドウ幅"
- **THEN** returns WINDOW_WIDTH key metadata

#### Scenario: Lookup by English name
- **WHEN** lookup "Window Width"
- **THEN** returns WINDOW_WIDTH key metadata