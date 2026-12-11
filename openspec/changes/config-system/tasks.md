# Tasks

## 1. Project Setup

- [x] 1.1 Create `erajvm.config` package; verify Gradle builds — file: references/emuera-em/Emuera/Runtime/Config/ConfigData.cs

## 2. Config Keys (config/keys)

- [x] 2.1 Define `ConfigKey` enum with all Emuera keys (parse ConfigCode.cs or manual port) — file: references/emuera-em/Emuera/Runtime/Config/ConfigCode.cs
- [x] 2.2 Define `ConfigKeyMetadata` data class: code, nameJa, nameEn, type, default, min, max, enumValues, category — file: references/emuera-em/Emuera/Runtime/Config/ConfigData.cs
- [x] 2.3 Build `ConfigKeyRegistry`: Map<ConfigKey, ConfigKeyMetadata> + lookup by name — file: references/emuera-em/Emuera/Runtime/Config/ConfigData.cs
- [x] 2.4 Write test: registry size matches Emuera ConfigCode; all metadata populated — file: references/emuera-em/Emuera/Runtime/Config/ConfigCode.cs

## 3. Config Loader (config/loader)

- [x] 3.1 Implement `ConfigFileParser.parse(content: String): Map<String, String>` — file: references/emuera-em/Emuera/Runtime/Config/Config.cs
- [x] 3.2 Handle sections, comments, line continuations, encoding detection (BOM + heuristic) — file: references/emuera-em/Emuera/Runtime/Utils/EncodingHandler.cs
- [x] 3.3 Implement `ConfigLoader.loadAll(): ConfigLayers` with 5 precedence layers — file: references/emuera-em/Emuera/Runtime/Config/Config.cs
- [x] 3.4 Implement validation against key metadata; apply defaults for invalid — file: references/emuera-em/Emuera/Runtime/Config/ConfigData.cs
- [x] 3.5 Write loader tests: precedence, encoding, validation, Emuera sample configs — file: references/emuera-em/Emuera/Runtime/Config/Config.cs

## 4. Config Runtime (config/runtime)

- [x] 4.1 Implement `Config` class with type-safe getters (getInt, getBool, getString, getPath, getEnum) — file: references/emuera-em/Emuera/Runtime/Config/ConfigData.cs
- [x] 4.2 Implement `ConfigObserver` interface + `addObserver/removeObserver/notifyChange` — file: references/emuera-em/Emuera/Runtime/Config/Config.cs
- [x] 4.3 Implement hot-reload: `reload()` re-runs loader, diffs, notifies observers — file: references/emuera-em/Emuera/Runtime/Config/Config.cs
- [x] 4.4 Implement `snapshot(): Map<ConfigKey, Any>` for save files — file: references/emuera-em/Emuera/Runtime/Config/ConfigData.cs
- [x] 4.5 Write runtime tests: getters, observers, reload, snapshot — file: references/emuera-em/Emuera/Runtime/Config/Config.cs

## 5. Settings Model (config/settings-model)

- [x] 5.1 Define `SettingsTab`, `SettingsGroup`, `SettingsField` data classes — file: references/emuera-em/Emuera/UI/Framework/Forms/ConfigDialog.cs
- [x] 5.2 Build model from key registry + hardcoded tab/group structure (match ConfigDialog) — file: references/emuera-em/Emuera/UI/Framework/Forms/ConfigDialog.cs
- [x] 5.3 Field metadata: inputType, min/max/step, options, tooltip, validator — file: references/emuera-em/Emuera/UI/Framework/Forms/ConfigDialog.cs
- [x] 5.4 Write test: model matches Emuera's 8 tabs, groups, fields — file: references/emuera-em/Emuera/UI/Framework/Forms/ConfigDialog.cs

## 6. Integration Testing

- [x] 6.1 Load Emuera's default EMUERA.CNF; verify all keys parsed — file: references/emuera-em/Emuera/Runtime/Config/Config.cs
- [x] 6.2 Test game config override precedence — file: references/emuera-em/Emuera/Runtime/Config/Config.cs
- [ ] 6.3 Test hot-reload with settings UI (stub) — file: references/emuera-em/Emuera/Runtime/Config/Config.cs — blocked pending console-frontend change (settings UI is a Non-Goal of config-system per design.md)
- [x] 6.4 Verify snapshot contains correct keys for save format — file: references/emuera-em/Emuera/Runtime/Config/ConfigData.cs

## Workflow follow-up

- Archive the change after all tasks complete and tests pass.
- Verify the archived result.