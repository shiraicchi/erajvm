# Proposal

## Why

EraJVM needs a configuration system that loads, merges, and validates Emuera config files (EMUERA.CNF, ERAKEY.CNF, etc.) with Japanese/English keys, file precedence, and default values, matching Emuera.EM's `ConfigData.cs`, `Config.cs`, `ConfigCode.cs`, and emuera-tty's `config_names.rs`, `emuconfig.rs`. This enables the settings window and game behavior configuration.

## What Changes

- Config key definitions (Japanese + English names, types, defaults, validation)
- Config file loading with precedence (system → game → user → command line)
- Config merging and runtime access
- Settings window data model (tabs, fields, categories) for console-frontend

## Capabilities

### New Capabilities

- `config/keys`: Config key registry with metadata (name JP/EN, type, default, min/max, category)
- `config/loader`: Config file parsing (INI-like), encoding handling, precedence merging
- `config/runtime`: Runtime config access with type-safe getters, change notification
- `config/settings-model`: Settings window structure (tabs, groups, fields) for UI rendering

### Modified Capabilities

None

## Impact

- New module: `erajvm.config`
- Dependencies: Kotlin stdlib, maybe kotlinx-io for INI parsing
- Feeds: console-frontend (settings window), VM (game behavior flags), resources (paths)
- References:
  - Emuera.EM: `Runtime/Config/ConfigData.cs`, `Config.cs`, `ConfigCode.cs`, `UI/Framework/Forms/ConfigDialog.cs`
  - emuera-tty: `config_names.rs`, `emuconfig.rs`, `tty/gamecfg.rs`