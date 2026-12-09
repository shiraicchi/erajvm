# Spec Delta

## Purpose

Provides type-safe runtime access to merged configuration with change notification, matching `ConfigData.cs` property accessors and `emuconfig.rs` `Config` struct.

## ADDED Requirements

### Requirement: Type-safe getters
The runtime SHALL provide getters for each config type: `getInt(code)`, `getBool(code)`, `getString(code)`, `getPath(code)`, `getEnum(code)` returning validated values.

#### Scenario: Get int config
- **WHEN** `getInt(WINDOW_WIDTH)` called
- **THEN** returns validated int (800-1920)

#### Scenario: Get bool config
- **WHEN** `getBool(FULLSCREEN)` called
- **THEN** returns true/false (accepts 0/1, true/false, on/off)

### Requirement: Change notification
The runtime SHALL emit events when config values change (via settings UI or hot-reload), allowing consumers (VM, frontend) to react.

#### Scenario: Listener notified on change
- **WHEN** settings UI changes WINDOW_WIDTH
- **THEN** registered listeners receive ConfigChangeEvent(WINDOW_WIDTH, old, new)

### Requirement: Hot-reload support
The runtime SHALL support reloading config files at runtime (e.g., F5 in settings), re-merging with precedence, and notifying changes.

#### Scenario: Reload picks up file changes
- **WHEN** user edits EMUERA.CNF, triggers reload
- **THEN** new values applied; listeners notified of diffs

### Requirement: Config snapshot for saves
The runtime SHALL provide a snapshot of current config (relevant keys only) for inclusion in save files, per Emuera's save format.

#### Scenario: Snapshot contains game-relevant keys
- **WHEN** save game requested
- **THEN** snapshot includes RNG_SEED, WINDOW_WIDTH, SOUND_VOLUME, etc.