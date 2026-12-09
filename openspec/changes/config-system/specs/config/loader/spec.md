# Spec Delta

## Purpose

Loads and merges Emuera config files (EMUERA.CNF, ERAKEY.CNF, etc.) with correct precedence, encoding handling, and parsing, matching `Config.cs` and `emuconfig.rs`.

## ADDED Requirements

### Requirement: Config file format parsing
The loader SHALL parse Emuera's INI-like config format: `Key=Value` lines, section headers `[Section]`, comments (`;` or `#`), continued lines (`\` at end).

#### Scenario: Basic key-value parsed
- **WHEN** file contains "WINDOW_WIDTH=1024"
- **THEN** config map: WINDOW_WIDTH -> "1024"

#### Scenario: Section headers ignored
- **WHEN** file contains "[Display]\nWINDOW_WIDTH=1024"
- **THEN** WINDOW_WIDTH parsed; section used for UI grouping only

#### Scenario: Comments skipped
- **WHEN** file contains "; comment\nWINDOW_WIDTH=1024"
- **THEN** only WINDOW_WIDTH parsed

### Requirement: File precedence order
The loader SHALL merge configs in Emuera's precedence: 1) System defaults (built-in), 2) EMUERA.CNF (install dir), 3) Game config (game dir), 4) User config (app data), 5) Command-line overrides. Later wins.

#### Scenario: Game config overrides system
- **WHEN** system: WINDOW_WIDTH=800, game: WINDOW_WIDTH=1024
- **THEN** final: WINDOW_WIDTH=1024

#### Scenario: Command-line highest precedence
- **WHEN** user config: WINDOW_WIDTH=1024, CLI: --width=1280
- **THEN** final: WINDOW_WIDTH=1280

### Requirement: Encoding detection
The loader SHALL detect encoding (Shift-JIS, UTF-8, UTF-16) via BOM or heuristic, per `EncodingHandler.cs`.

#### Scenario: Shift-JIS config loaded
- **WHEN** EMUERA.CNF in Shift-JIS with Japanese values
- **THEN** values decoded correctly

### Requirement: Config validation
The loader SHALL validate loaded values against key metadata (type, min/max, enum), applying defaults for invalid entries and logging warnings.

#### Scenario: Invalid int reverted to default
- **WHEN** WINDOW_WIDTH="abc" (non-numeric)
- **THEN** warning logged; default 800 used

#### Scenario: Out-of-range clamped
- **WHEN** WINDOW_WIDTH=5000 (max 1920)
- **THEN** warning logged; clamped to 1920