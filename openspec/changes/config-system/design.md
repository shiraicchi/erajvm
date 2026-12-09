# Design

## Context

Greenfield config system. References: Emuera.EM `Runtime/Config/*.cs`, `UI/Framework/Forms/ConfigDialog.cs`; emuera-tty `config_names.rs`, `emuconfig.rs`, `tty/gamecfg.rs`.

## Goals / Non-Goals

**Goals:**
- Config key registry with full metadata
- Multi-file config loading with precedence
- Type-safe runtime access + change notification
- Settings window data model for console-frontend

**Non-Goals:**
- Settings UI rendering (console-frontend)
- VM integration (core-vm-interpreter uses config values)

## Decisions

### 1. Package: `erajvm.config`
**Rationale**: Isolated config logic; feeds VM and frontend.

### 2. Key registry: generated from Emuera source
**Decision**: Parse `ConfigCode.cs` at build time (or maintain manual Kotlin enum) to generate `ConfigKey` enum with metadata annotations.
**Rationale**: Single source of truth; avoids drift. Emuera's ConfigCode is stable.

### 3. Config file parser: custom INI parser
**Decision**: Hand-written parser for Emuera's INI variant (sections, continuations, encodings).
**Rationale**: Emuera's format has quirks; standard INI parsers differ.

### 4. Precedence: layered `ConfigLayer` stack
**Decision**: Immutable layers (system, install, game, user, cli) merged on demand. `Config.get()` checks layers in reverse order.
**Rationale**: Clean separation; easy hot-reload (replace layer, re-merge).

### 5. Change notification: `ConfigObserver` interface
**Decision**: Simple observer pattern; `Config.addObserver(observer)`, `Config.notifyChange(key, old, new)`.
**Rationale**: Lightweight; no reactive framework needed.

### 6. Settings model: data classes mirroring ConfigDialog
**Decision**: `SettingsTab`, `SettingsGroup`, `SettingsField` data classes populated from key registry metadata + hardcoded tab/group structure.
**Rationale**: ConfigDialog layout is fixed; metadata from registry, structure from Emuera.

## Risks / Trade-offs

| Risk | Mitigation |
|------|------------|
| ConfigCode drift | Build-time validation: parse ConfigCode.cs, compare enum values |
| Encoding edge cases | Test with Shift-JIS, UTF-8, UTF-16 configs; use Emuera's EncodingHandler logic |
| Precedence bugs | Unit test each layer combination; verify with Emuera's test configs |
| Settings model completeness | Cross-check with ConfigDialog.Designer.cs layout |