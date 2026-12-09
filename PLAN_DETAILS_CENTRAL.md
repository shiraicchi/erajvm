# EraJVM Central Implementation Plan

## Project Overview

**EraJVM** is a Kotlin/JVM reimplementation of **Emuera** — the Windows/.NET engine for eraBasic "ERB" games — running in a window via **libGDX**.

**End goal**: Full fidelity to **Emuera.EM** (tag `Emuera.NET1824+v22+EMv18+EEv56`) — script semantics, console layout, and **byte-compatible save files** that move both ways between EraJVM and Emuera.exe. Players switch engines on the same saves without data loss.

**Stack**: Single-module Gradle project, JDK 17, Gradle 9.9, package `erajvm`. libGDX only for windowing/rendering — no JavaFX, Swing, or AWT for user-facing UI.

## OpenSpec Changes Created

Six changes were planned under OpenSpec (spec-driven schema), each with `proposal.md`, `specs/<capability>/spec.md`, `design.md`, and `tasks.md`:

| #   | Change                | Location                                | Capabilities                                                                                                                                |
| --- | --------------------- | --------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------- |
| 1   | `core-vm-interpreter` | `openspec/changes/core-vm-interpreter/` | vm/instruction-execution, vm/variable-system, vm/function-calls, vm/rng, vm/regex-cache, vm/save-format                                     |
| 2   | `parser-loader`       | `openspec/changes/parser-loader/`       | parser/lexical-analysis, parser/logical-lines, parser/erb-loader, parser/erh-loader, parser/expression, parser/arguments, parser/csv-loader |
| 3   | `config-system`       | `openspec/changes/config-system/`       | config/keys, config/loader, config/runtime, config/settings-model                                                                           |
| 4   | `console-frontend`    | `openspec/changes/console-frontend/`    | frontend/console-model, frontend/html-print, frontend/input-handler, frontend/settings-window, frontend/libgdx-integration                  |
| 5   | `resources`           | `openspec/changes/resources/`           | resources/graphics, resources/sound, resources/fonts, resources/csv-tables                                                                  |
| 6   | `game-flow`           | `openspec/changes/game-flow/`           | gameflow/state-machine, gameflow/begin-handler, gameflow/save-load-menu, gameflow/event-scheduler, gameflow/system-vars                     |

Total: **26 specs**, **256 tracked tasks**, **4 artifacts per change** (proposal, specs, design, tasks — all complete).

## Objectives (per change)

### 1. core-vm-interpreter

Execute eraBasic scripts via flat instruction vectors with lazy per-function compilation. Implement all opcodes matching Emuera.EM's `Instraction.Child.cs` / emuera-tty `vm/builtins.rs`. Full variable system (built-in, character, global, local, arrays). CALL/JUMP/TRY/RETURN with call stack and event functions (#PRI/#LATER/#SINGLE/#ONLY). SFMT-compatible RNG with save/restore. Regex pattern cache. Binary/text save format reader/writer with byte-level compatibility to Emuera.

### 2. parser-loader

Read ERB/ERH source files, tokenize eraBasic syntax, handle `#DEFINE`/`#DIM`/`.ERD`, `[SKIPSTART]`/`[IF]` conditional compilation, label dictionary construction, expression parsing with Emuera precedence, command argument parsing per the `FunctionArgType` table, and CSV loading for name tables / VariableSize / GAMEBASE.

### 3. config-system

Load and merge Emuera config files (EMUERA.CNF, ERAKEY.CNF, etc.) with correct precedence (system → install → game → user → command line), encoding detection (Shift-JIS/UTF-8/UTF-16), type-safe runtime access with change notification, and a settings window data model (tabs, groups, fields) for the console frontend.

### 4. console-frontend

libGDX-based rendering of the Emuera console model: scrollback buffer of styled lines, per-line segments (text/image/button/shape/input), auto `[N]` buttons with two-column layout, text wrapping with half/full-width character counting, HTML_PRINT tag parser/renderer (DIV, SPAN, IMG, TABLE, etc.), input request handling (INPUT/TINPUT/ONEINPUT/MENU/NUMINPUT with timeouts), settings window from config/settings-model, font cache, sprite batch, dirty-line render loop.

### 5. resources

Graphics resource loading (GRAPHICS.CSV/SPRITE.CSV → Texture/TextureRegion cache), G* graphics buffer management (render targets), sound resource loading (SOUND.CSV → Music/Sound cache with play/stop/loop/volume/fade), font loading (TTF via FreeType with Japanese fallback), and resource CSV tables with name→ID reverse lookups.

### 6. game-flow

Game state machine (TITLE/SHOP/TRAIN/STATUS/ITEM/MAP/SAVE/LOAD/CONFIG/QUIT/etc.) with valid transitions, BEGIN event handlers per state, SAVEGAME/LOADGAME menus with slot metadata and confirmation dialogs, per-state event scheduling (SHOP_EVENT/TRAIN_EVENT/...), and state-specific system variable defaults with persistence across save/load.

## Reference Sources — Read These Before Implementing Each Feature

The Emuera.EM C# source and emuera-tty Rust port are the authoritative behavioral references. Where they disagree on EM/EE behavior, **Emuera.EM wins**. Where both are unclear, the Emuera source code (not memory) decides. Anchor/emuera-tty-only features are **out of scope** unless in EM.

Where to find them locally:

- `references/emuera-em/` — Emuera.EM C# (tag `Emuera.NET1824+v22+EMv18+EEv56`)
- `references/emuera-tty/` — Rust port (src/vm/, src/parser.rs, src/expr.rs, src/console.rs, src/tty.rs, src/frontend.rs, src/resources.rs, src/gfx/, src/sound.rs)
- `eraslop/.agents/eradoc/docs/` — offline EraSlop docs (Emuera/, EMEE/, Reference/ command-by-command pages A…XML_*)

### Topic → Reference File Mapping (C# → Rust → EraJVM package)

| Topic                                   | Emuera.EM C#                                                                                  | emuera-tty Rust                            | EraJVM Kotlin package                       |
| --------------------------------------- | --------------------------------------------------------------------------------------------- | ------------------------------------------ | ------------------------------------------- |
| Command table / built-in function codes | `Script/Statements/BuiltInFunctionCode.cs`                                                    | `vm/builtins.rs` (COMMANDS/FUNCTIONS)      | `erajvm.vm`                                 |
| Argument parsing                        | `Script/Statements/ArgumentBuilder.cs`, `Argument.cs`                                         | `vm/builtins.rs` (arg/ai/as_/avar helpers) | `erajvm.parser`                             |
| Opcode implementations                  | `Script/Statements/Instraction.Child.cs`                                                      | `Vm::command` in `vm/builtins.rs`          | `erajvm.vm`                                 |
| Expression parsing                      | `Script/Statements/Expression/ExpressionParser.cs`                                            | `expr.rs`                                  | `erajvm.parser`                             |
| Operators / operator codes              | `OperatorCode.cs`, `OperatorMethod.cs`                                                        | `expr.rs`                                  | `erajvm.parser`                             |
| Function name table                     | `Script/Statements/Function/Creator.cs`                                                       | `vm/builtins.rs` (FUNCTIONS)               | `erajvm.parser`                             |
| Function implementations                | `Creator.Method.cs`                                                                           | `Vm::builtin_fn`                           | `erajvm.vm`                                 |
| Variable codes                          | `Script/Statements/Variable/VariableCode.cs`                                                  | `vm/vars.rs` (VarCode)                     | `erajvm.vm`                                 |
| Variable data / sizes                   | `VariableData.cs`, `CharacterData.cs`                                                         | `vm/vars.rs`                               | `erajvm.vm`                                 |
| Variable evaluation + save              | `VariableEvaluator.cs`                                                                        | `vm/mod.rs`, `vm/builtins.rs`              | `erajvm.vm`                                 |
| CALL/JUMP/TRY/RETURN                    | `Process.cs`, `Process.CalledFunction.cs`                                                     | `vm/mod.rs`                                | `erajvm.vm`                                 |
| Event functions (#PRI/#LATER/…)         | `Process.cs`                                                                                  | `vm/mod.rs`                                | `erajvm.vm`                                 |
| Game flow state machine                 | `Process.SystemProc.cs`, `Process.State.cs`                                                   | `vm/system.rs`                             | `erajvm.gameflow`                           |
| Binary save format                      | `EraBinaryDataReader.cs`, `EraBinaryDataWriter.cs`                                            | `vm/erasav.rs`                             | `erajvm.vm` (vm/save-format)                |
| Text save format                        | `EraDataStream.cs`                                                                            | `vm/textsav.rs`                            | `erajvm.vm` (vm/save-format)                |
| What goes in a save                     | `VariableEvaluator.SaveToStream*`                                                             | `vm/save.rs`                               | `erajvm.vm` (vm/save-format)                |
| RNG (SFMT)                              | `Runtime/Utils/SFMT.cs`                                                                       | `vm/mod.rs` (SFMT)                         | `erajvm.vm` (vm/rng)                        |
| Regex cache                             | `Runtime/Utils/RegexFactory.cs`                                                               | `regex.rs`                                 | `erajvm.vm` (vm/regex-cache)                |
| Tokenising / lexer                      | `Script/Parser/LexicalAnalyzer.cs`                                                            | `parser.rs`                                | `erajvm.parser`                             |
| Logical lines / line joining            | `LogicalLineParser.cs`                                                                        | `parser.rs`                                | `erajvm.parser`                             |
| FORM strings                            | `Script/Data/StrForm.cs`                                                                      | `expr.rs`, `parser.rs`                     | `erajvm.parser`                             |
| ERB loading / file order                | `Script/Loader/ErbLoader.cs`                                                                  | `loader.rs`                                | `erajvm.parser`                             |
| ERH (#DEFINE/#DIM/.ERD)                 | `Script/Loader/ErhLoader.cs`                                                                  | `parser.rs`, `vm/mod.rs`                   | `erajvm.parser`                             |
| Label resolution                        | `Script/Data/LabelDictionary.cs`                                                              | `vm/mod.rs`                                | `erajvm.parser`                             |
| CSV / name tables / GAMEBASE            | `ConstantData.cs`, `GameBase.cs`                                                              | `csvdata.rs`                               | `erajvm.parser` (parser/csv-loader)         |
| Config keys / defaults                  | `ConfigData.cs`, `Config.cs`, `ConfigCode.cs`                                                 | `config_names.rs`, `emuconfig.rs`          | `erajvm.config`                             |
| Settings window                         | `UI/Framework/Forms/ConfigDialog.cs` (+Designer)                                              | `tty/gamecfg.rs`                           | `erajvm.config` (settings-model) + frontend |
| Console model / lines / buttons         | `EmueraConsole.cs`, `PrintStringBuffer.cs`, `ButtonStringCreator.cs`, `ConsoleDisplayLine.cs` | `console.rs`, `tty.rs`                     | `erajvm.frontend` (console-model)           |
| HTML_PRINT tags                         | `HtmlManager.cs`                                                                              | `html.rs`                                  | `erajvm.frontend` (html-print)              |
| Input requests / timeouts               | `Runtime/InputRequest.cs`, `EmueraConsole.cs`                                                 | `frontend.rs`                              | `erajvm.frontend` (input-handler)           |
| Graphics buffers / sprites              | `GraphicsImage.cs`, `AppContents.cs`, `CroppedImage.cs`                                       | `resources.rs`, `gfx/`                     | `erajvm.resources` (graphics)               |
| Sound                                   | `Sound.NAudio.cs`                                                                             | `sound.rs`                                 | `erajvm.resources` (sound)                  |

### Emphasis Notes on Reading References

- **Read `references/emuera-em/Emuera/Runtime/Script/Statements/Variable/VariableEvaluator.cs`** before any variable or save work — it contains `SaveToStreamBinary`/`SaveChara`/`SaveGlobal`/`CheckData` which define the byte layout EraJVM must reproduce exactly.
- **Read `references/emuera-tty/src/vm/erasav.rs`** alongside the C# binary writer — emuera-tty implements the same format in Rust and is often clearer on field order.
- **Read `references/emuera-em/Emuera/Runtime/Utils/SFMT.cs`** before porting RNG — EraJVM's RNG must produce bit-identical sequences for the same seed to keep save compatibility.
- **Read `references/emuera-em/Emuera/UI/Game/HtmlManager.cs`** before HTML_PRINT — the tag set and attribute parsing (DIV, SPAN, IMG, TABLE, RUBY, A, INPUT, BUTTON, SELECT, OPTION, TEXTAREA, etc.) must match Emuera's behavior.
- **Read `references/emuera-em/Emuera/Script/Loader/ErhLoader.cs`** and `UserDefinedVariable.cs` before ERH loading — `#DIM` creation order determines array IDs, which affects save byte order.
- **Read `references/emuera-em/Emuera/Script/Statements/Expression/OperatorCode.cs`** before the expression parser — Emuera's precedence order (`^` > `* / %` > `+ -` > `&` > comparison > `NOT` > `AND` > `OR` > `XOR`) is specific and must be preserved.
- **Read `references/emuera-em/Emuera/UI/Game/EmueraConsole.cs`** before console work — the two-column width rule (half-width=1, full-width=2) and auto `[N]` button lifecycle are Emuera-specific quirks games depend on.
- **Read `references/emuera-tty/src/vm/system.rs`** for game flow — it shows how BEGIN, state transitions, and per-state events wire together in a completed port.

## Change-by-Change Breakdown

### Change 1: core-vm-interpreter

**Location**: `openspec/changes/core-vm-interpreter/`
**End goal**: A self-contained Kotlin VM that executes compiled eraBasic functions with all opcodes, variable types, call mechanics, RNG, regex, and save format — byte-compatible with Emuera.

**Capabilities & specs** (`specs/vm/*/spec.md`):

- `vm/instruction-execution` — flat `IntArray` instruction vectors, lazy per-function compilation cache, opcode dispatch loop, instruction pointer management
- `vm/variable-system` — `VariableCode` enum, `CharacterData`, globals/locals/arrays, `VariableStore`, `VariableEvaluator` operations (arithmetic, concat, comparison, character ops, array ops)
- `vm/function-calls` — `CallFrame`, call stack (`ArrayDeque`), argument binding, CALL/JUMP/TRY/RETURN/RETURN value propagation, event scheduler (#PRI/#LATER/#SINGLE/#ONLY), max call depth
- `vm/rng` — SFMT port from `SFMT.cs`, `MTRandom` wrapper, `saveState`/`loadState` for save/restore
- `vm/regex-cache` — LRU `Map<String, Pattern>`, `RegexEscape`/`RegexUnescape`, ECMAScript-compatible matching
- `vm/save-format` — `EraBinaryWriter`/`EraBinaryReader`, header ("ERASAV"+version+timestamp), variable/character/global/array/RNG/call-stack/event/resource sections, text save format

**Key files to create** (Kotlin, `src/main/kotlin/erajvm/vm/`):

- `Vm.kt` — main executor with instruction pointer loop and opcode dispatch
- `CompiledFunction.kt` — `name`, `instructions: IntArray`, `operands`, `labels: Map<String,Int>`
- `FunctionCache.kt` — lazy compile-on-first-call cache
- `Instruction.kt` — sealed class hierarchy for all opcodes (ASSIGN, CALL, JUMP, IF, FOR, WHILE, RETURN, TRY, CATCH, PRINT, PRINTBUTTON, HTML_PRINT, SAVEDATA, LOADDATA, GETTIME, QUIT, CHARA_ADD, CHARA_DEL, …)
- `VariableStore.kt` — `builtins: IntArray`, `characters: Map<String,CharacterVariables>`, `globals: IntArray`, `arrays: Map<Int,ArrayVariable>`
- `VariableCode.kt` — enum matching `VariableCode.cs` indices
- `CharacterData.kt` — matching `CharacterData.cs` fields
- `ArrayVariable.kt` — dimensions + flat storage, bounds-checked get/set
- `VariableEvaluator.kt` — read/write/eval operations
- `CallFrame.kt` — `function`, `ip`, `localVars`, `returnTarget`, `args`
- `EventScheduler.kt` — priority queue for #PRI/#LATER/#SINGLE/#ONLY
- `SFMT.kt` — port of `Runtime/Utils/SFMT.cs`
- `MTRandom.kt` — `NextInt()`, `NextInt(max)`, `NextDouble()`, `NextBytes()`
- `RegexCache.kt` — LRU pattern cache
- `EraBinaryWriter.kt` / `EraBinaryReader.kt` — little-endian, UTF-8 length-prefixed strings
- `EraTextWriter.kt` / `EraTextReader.kt` — key=value text format

**Specific reference lines to cross-check**:

- `Script/Statements/Variable/VariableCode.cs` — built-in variable enum values and indices (EraJVM `VariableCode` must match ordinal order for save compatibility)
- `Script/Statements/Variable/CharacterData.cs` — character variable field order (affects save byte order)
- `Script/Statements/Variable/VariableEvaluator.cs` — `SaveToStreamBinary`, `SaveChara`, `SaveGlobal`, `CheckData` — the exact save sequence
- `Runtime/Utils/SFMT.cs` — 624-element state array, tempering, `nextInt`/`nextDouble` implementation
- `Runtime/Utils/RegexFactory.cs` — pattern dictionary keyed by pattern+options
- `Runtime/Utils/EraBinaryDataWriter.cs` / `EraBinaryDataReader.cs` — header magic "ERASAV", little-endian, section order

---

### Change 2: parser-loader

**Location**: `openspec/changes/parser-loader/`
**End goal**: Parse ERB/ERH files into VM-ready compiled functions, label dictionaries, constant tables, and CSV data — matching Emuera's load order and conditional compilation.

**Capabilities & specs** (`specs/parser/*/spec.md`):

- `parser/lexical-analysis` — token stream (keywords, identifiers incl. Japanese, literals, FORM strings, operators), position tracking, comment/whitespace skipping
- `parser/logical-lines` — `_` continuation joining, FORM string parsing to `FormString` AST, multi-line joining, line-range mapping
- `parser/erb-loader` — ERB file load order (system first), `@INCLUDE`/`#INCLUDE`, `[SKIPSTART]`/`[SKIPEND]`, `[IF]`/`[ELSE]`/`[ENDIF]`, label dictionary, function definitions
- `parser/erh-loader` — `#DEFINE` constants, `#DIM` arrays with creation order, `.ERD` includes, identifier dictionary
- `parser/expression` — Pratt parser, precedence per `OperatorCode.cs`, function calls, variable references (simple/array/character/global), parentheses, unary ops
- `parser/arguments` — `FunctionArgType` enum, `CommandTable` from `BuiltInFunctionCode.cs`, `ArgumentBuilder` semantics, optional/varargs
- `parser/csv-loader` — encoding detection (BOM + Shift-JIS fallback), CHARA/ITEM/SKILL CSVs, GAMEBASE VariableSize table, name tables

**Key files to create** (`src/main/kotlin/erajvm/parser/` + `erajvm/loader/`):

- `Lexer.kt` — `tokenize(source, fileName): List<Token>`
- `Token.kt` — sealed interface + position (file, line, column)
- `LogicalLineParser.kt` — continuation joining, `FormString` AST
- `FormString.kt` / `FormSegment.kt` — `Literal(text)` | `Placeholder(expr)`
- `ErbLoader.kt` — two-phase load (collect defs, then compile), `LabelDictionary`
- `ErhLoader.kt` — `#DEFINE`/`#DIM`/`.ERD`, `LinkedHashMap` for creation order
- `IdentifierDictionary.kt` — variable name → code/ID mapping
- `ExprAst.kt` — sealed hierarchy (`BinaryOp`, `UnaryOp`, `Call`, `VarRef`, `ArrayRef`, `CharaVarRef`, `Literal`)
- `PrattParser.kt` — precedence climbing
- `Argument.kt` / `ArgumentParser.kt` — per-command arg types from `BuiltInFunctionCode.cs`
- `CsvLoader.kt` — encoding-aware CSV parsing, name tables, `VariableSize`

**Specific reference lines to cross-check**:

- `Script/Parser/LexicalAnalyzer.cs` — token types, Japanese identifier rules, FORM backtick handling
- `Script/Loader/ErbLoader.cs` — load order, `[SKIPSTART]`/`[IF]` handling
- `Script/Loader/ErhLoader.cs` + `Script/Data/UserDefinedVariable.cs` — `#DIM` creation order → array IDs
- `Script/Data/LabelDictionary.cs` — label → (file, line, function) mapping
- `Script/Statements/Expression/OperatorCode.cs` — precedence table
- `Script/Statements/BuiltInFunctionCode.cs` — command → arg type sequence
- `Script/Data/ConstantData.cs` + `GameBase.cs` — CSV loading, VariableSize

---

### Change 3: config-system

**Location**: `openspec/changes/config-system/`
**End goal**: Config registry + loader + runtime access + settings model that feeds both the VM (game behavior flags) and frontend (settings window).

**Capabilities & specs** (`specs/config/*/spec.md`):

- `config/keys` — `ConfigKey` enum + metadata (name JP/EN, type, default, min/max, enum values, category)
- `config/loader` — INI-like parsing, sections/comments/continuations, 5-layer precedence, encoding detection, validation
- `config/runtime` — type-safe getters (`getInt`/`getBool`/`getString`/`getPath`/`getEnum`), observer change notification, hot-reload, save snapshot
- `config/settings-model` — `SettingsTab`/`SettingsGroup`/`SettingsField`, 8 tabs matching ConfigDialog, field widgets (slider/checkbox/dropdown/text/file picker), validation

**Key files to create** (`src/main/kotlin/erajvm/config/`):

- `ConfigKey.kt` — enum (generated/ported from `ConfigCode.cs`)
- `ConfigKeyMetadata.kt` — data class with all metadata fields
- `ConfigKeyRegistry.kt` — `Map<ConfigKey, ConfigKeyMetadata>` + lookup by name
- `ConfigFileParser.kt` — INI parsing with sections/comments/continuations
- `ConfigLoader.kt` — 5-layer merge (system/install/game/user/cli)
- `Config.kt` — type-safe getters, observer list, `notifyChange`, `reload`, `snapshot`
- `ConfigObserver.kt` — `onConfigChange(key, old, new)`
- `SettingsModel.kt` — `SettingsTab`/`SettingsGroup`/`SettingsField` data classes
- `SettingsField.kt` — inputType, min/max/step, options, tooltip, validator

**Specific reference lines to cross-check**:

- `Runtime/Config/ConfigCode.cs` — all config keys and their codes
- `Runtime/Config/ConfigData.cs` — defaults, types, validation
- `Runtime/Config/Config.cs` — file precedence order
- `UI/Framework/Forms/ConfigDialog.cs` + `.Designer.cs` — tab/group/field layout
- `config_names.rs` / `emuconfig.rs` — Rust-side key names and defaults

---

### Change 4: console-frontend

**Location**: `openspec/changes/console-frontend/`
**End goal**: libGDX window that renders Emuera's console exactly — scrollback, styled segments, `[N]` buttons, HTML_PRINT, all input types, settings window — connected to VM output/input.

**Capabilities & specs** (`specs/frontend/*/spec.md`):

- `frontend/console-model` — `ConsoleBuffer`, `ConsoleLine`, `Segment` hierarchy, `ButtonManager`, `TextWrapper` (half/full-width), dirty-line tracking
- `frontend/html-print` — `HtmlParser` (recursive descent), `HtmlNode` tree, `HtmlRenderer` with tag handler registry (DIV/SPAN/IMG/TABLE/HR/BR/FONT/B/I/U/S/RUBY/RT/RP/A/INPUT/BUTTON/SELECT/OPTION/TEXTAREA)
- `frontend/input-handler` — `InputRequest` hierarchy (Line/Timed/OneKey/Menu/Number), `InputManager`, timeouts, history, key/mouse translation
- `frontend/settings-window` — Scene2d `Window` with 8 tabs, field widgets, Apply/OK/Cancel/Reset, persistence
- `frontend/libgdx-integration` — `EraJvmApplication extends ApplicationAdapter`, `FontManager` (FreeType cache), `SpriteBatch`, `InputProcessor`, dirty render loop, dispose

**Key files to create** (`src/main/kotlin/erajvm/frontend/`):

- `EraJvmApplication.kt` — libGDX entry point
- `ConsoleBuffer.kt` — `ArrayDeque<ConsoleLine>`, maxLines, append/clear/scroll, dirty tracking
- `ConsoleLine.kt` — `segments`, `lineHeight`, `alignment`, `dirty`
- `Segment.kt` — sealed: `Text`, `Image`, `Button`, `Shape`, `Input`
- `ButtonManager.kt` — auto `[N]` buttons, `clearSinceLastInput()`, `hitTest`
- `TextWrapper.kt` — half-width(1)/full-width(2) measurement, wrapping at console width
- `HtmlParser.kt` / `HtmlRenderer.kt` — tag tree → segments
- `InputManager.kt` — current request, submit/cancel/tick
- `InputRequest.kt` — sealed hierarchy per request type
- `SettingsWindow.kt` — Scene2d Table layout from `SettingsModel`
- `FontManager.kt` — FreeTypeFontGenerator cache by (file,size,style)
- `RenderContext.kt` — SpriteBatch, font cache, dirty-line render

**Specific reference lines to cross-check**:

- `UI/Game/EmueraConsole.cs` + `EmueraConsole.Print.cs` — console model, line management
- `UI/Game/PrintStringBuffer.cs` — segment buffer logic
- `UI/Game/ButtonStringCreator.cs` — `[N]` button creation, two-column layout
- `UI/Game/ConsoleDisplayLine.cs` — display line with alignment
- `UI/Game/HtmlManager.cs` — HTML_PRINT tag set and attributes
- `Runtime/InputRequest.cs` — input request types
- `console.rs` / `tty.rs` — Emuera console model in Rust (per-character width work)

---

### Change 5: resources

**Location**: `openspec/changes/resources/`
**End goal**: Resource manager that loads graphics/sound/fonts from CSV-defined paths, manages G* buffers, and provides name→ID lookups for VM functions.

**Capabilities & specs** (`specs/resources/*/spec.md`):

- `resources/graphics` — `TextureCache`, `GBufferManager` (FrameBuffer per G* ID), `CroppedImage`, disposal
- `resources/sound` — `SoundManager` (Music cache for BGM, Sound cache for SE), play/stop/loop/volume/fade, max SE voices
- `resources/fonts` — `FontManager` (FreeType generator cache), font discovery (config → system → bundled fallback), Japanese glyph coverage
- `resources/csv-tables` — GRAPHICS.CSV/SOUND.CSV/FONT.CSV parsing, name→ID reverse maps

**Key files to create** (`src/main/kotlin/erajvm/resources/`):

- `ResourceManager.kt` — singleton holding all sub-managers
- `ResourceTables.kt` — `graphics/sounds/fonts` maps + reverse name→ID
- `CsvResourceParser.kt` — encoding-aware CSV parsing for resource tables
- `TextureCache.kt` — `getTexture(path)`, `getRegion(id)`
- `GBufferManager.kt` — `getBuffer(id,w,h)`, `resize`, `dispose`
- `CroppedImage.kt` — sub-rect TextureRegion
- `SoundManager.kt` — `playBgm`/`stopBgm`/`playSe`/`stopSe`/`setVolume`/`setLoop`/`fade`
- `FontManager.kt` — shared with frontend, `BitmapFont` cache

**Specific reference lines to cross-check**:

- `UI/Game/Image/GraphicsImage.cs` — G* buffer operations
- `AppContents.cs` — resource CSV loading
- `CroppedImage.cs` — sub-rectangle sprite handling
- `Runtime/Utils/Sound.NAudio.cs` — BGM/SE playback model
- `resources.rs` / `gfx/` / `sound.rs` — Rust-side resource management

---

### Change 6: game-flow

**Location**: `openspec/changes/game-flow/`
**End goal**: Game state machine driving TITLE→SHOP→TRAIN→... transitions, BEGIN handlers, save/load menus, per-state events, system variables — connected to VM and frontend.

**Capabilities & specs** (`specs/gameflow/*/spec.md`):

- `gameflow/state-machine` — `GameState` enum, valid transitions, `onEnter`/`onExit` hooks, `currentState` exposed to VM
- `gameflow/begin-handler` — `BeginHandler` per state (Title/Shop/Train/Status/Item/Map/Save/Load/Config)
- `gameflow/save-load-menu` — slot listing with metadata, selection, overwrite/load confirmation, quick save/load (F5/F9)
- `gameflow/event-scheduler` — per-state events (SHOP_EVENT/TRAIN_EVENT/…), #PRI/#LATER/#SINGLE/#ONLY via VM scheduler
- `gameflow/system-vars` — state-specific defaults, persistence, save/load inclusion

**Key files to create** (`src/main/kotlin/erajvm/gameflow/`):

- `GameState.kt` — enum matching `Process.State.cs`
- `StateMachine.kt` — `current`/`previous`, transition table, `transition(to)`
- `BeginHandler.kt` — interface + per-state implementations
- `SaveLoadMenu.kt` — frontend UI component (Scene2d)
- `SaveMeta.kt` — slot metadata (timestamp, playtime, location)
- `EventScheduler.kt` reuse from VM + trigger types (ON_ENTER/PER_TURN/ON_INPUT/ON_EXIT)
- `SystemVarManager.kt` — per-state defaults, apply-on-enter, persistence flags

**Specific reference lines to cross-check**:

- `Script/Process.SystemProc.cs` — BEGIN handling per state, state transitions
- `Process.State.cs` — state enum values
- `vm/system.rs` — complete state machine reference
- `Script/Process.CalledFunction.cs` — CALL/RETURN interaction with state

## Recommended Implementation Order

The order below is a general recommendation. Dependencies between changes mean some ordering is forced; within a change, specs can be implemented in any order. Reassess once implementation starts — especially whether `parser-loader` or `core-vm-interpreter` should start first (they are interdependent: parser produces `CompiledFunction` for VM, VM needs label/variable codes from parser).

### Suggested sequence

1. **core-vm-interpreter** (foundation — everything else depends on it)

   - Order within: `vm/variable-system` → `vm/rng` → `vm/regex-cache` → `vm/instruction-execution` → `vm/function-calls` → `vm/save-format`
   - Variable system first because instructions reference variables; save-format last because it depends on all variable types being serializable

2. **parser-loader** (produces input for VM)

   - Order within: `parser/lexical-analysis` → `parser/logical-lines` → `parser/expression` → `parser/arguments` → `parser/erh-loader` → `parser/erb-loader` → `parser/csv-loader`
   - Lexer first; ERB loader last because it depends on label dict + function parsing + ERH constants

3. **config-system** (feeds frontend + VM behavior flags)

   - Order within: `config/keys` → `config/loader` → `config/runtime` → `config/settings-model`

4. **resources** (feeds frontend rendering + VM sound/graphic functions)

   - Order within: `resources/csv-tables` → `resources/graphics` → `resources/sound` → `resources/fonts`

5. **console-frontend** (depends on VM, config, resources)

   - Order within: `frontend/libgdx-integration` → `frontend/console-model` → `frontend/html-print` → `frontend/input-handler` → `frontend/settings-window`

6. **game-flow** (depends on VM, frontend, config)

   - Order within: `gameflow/state-machine` → `gameflow/system-vars` → `gameflow/begin-handler` → `gameflow/event-scheduler` → `gameflow/save-load-menu`

### Cross-change integration points

- VM `PRINT`/`HTML_PRINT`/`PRINTBUTTON` opcodes → frontend `ConsoleBuffer`
- VM input requests → frontend `InputManager`
- VM `SAVEDATA`/`LOADDATA` → `vm/save-format` + game-flow save/load menu
- VM RNG state → save-format serialization
- Config `FONT_NAME`/`WINDOW_WIDTH` → frontend `FontManager`/window size
- Resource `TextureCache` → frontend `ImageSegment` rendering
- Game-flow `StateMachine` → VM `SYSTEM.STATE` variable

## Project Constraints (from CLAUDE.md)

- **libGDX only** for windowing/rendering — no JavaFX, Swing, AWT, `javax.swing`, `java.awt` frames for user-facing UI
- **Saves byte-compatible with Emuera, both ways** — never write anything Emuera can't load; read Emuera's binary format exactly
- **Emuera is the reference** — copy behavior, quirks included, where games need it; deliberate differences shall be recorded in `doc/differences.md`
- **Errors are not lenient** — what is an error in Emuera-EM/EE is also an error here
- **Low memory, quicker performance** — minimize memory, outperform Emuera (optimization is after-completion, fidelity first)
- **Anchor features out of scope** — no translation system (`translate.rs`, `*_TR.csv`, `TRCHARA`) unless in EM
- **All characters are adults** — `BASE:<character>:年齢` is apparent age; follow `eraslop/.agents/skills/character-age-check/SKILL.md`
- **Do not invent ERA syntax, encoding/BOM/line-endings preservation, or rename Japanese identifiers** (from EraSlop AGENTS.md shared rules)

## Acceptance Criteria

- `sample/ERB/TEST.ERB` runs — every `CALL CHECK`/`CALL CHECKS` prints `OK <name>`, zero `NG`
- `compat/ERB/SYSTEM.ERB` runs — `=== A checks; B passed, C failed ===` shows 0 failed
- Save round-trip: Emuera.exe save → EraJVM load → EraJVM save → Emuera.exe load, byte-for-byte identical where Emuera preserves bytes
- RNG: same seed → identical first N outputs vs Emuera reference vectors
- All 6 OpenSpec changes archived after implementation + tests pass

## How to Use This Plan

1. Pick a change to start (recommendation: `core-vm-interpreter`).
2. Run `openspec instructions apply --change "<change>" --json` to begin the apply phase.
3. Implement tasks in order, verifying each against its spec's scenarios.
4. Cross-check every behavioral decision against the reference sources listed in section 2 before finalizing.
5. Run `sample/TEST.ERB` and `compat/SYSTEM.ERB` after each change completes.
6. Archive each change with `openspec archive-change` when all its tasks and tests pass.

## Fragment Merge Command

This file was assembled from fragments:

```bash
cat PLAN_DETAILS_CENTRAL.md.1 PLAN_DETAILS_CENTRAL.md.2 PLAN_DETAILS_CENTRAL.md.3 PLAN_DETAILS_CENTRAL.md.4 > PLAN_DETAILS_CENTRAL.md
```
