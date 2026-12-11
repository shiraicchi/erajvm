# TEMPORARY_DIFFERENCES

Tasks marked `[x]` in the OpenSpec changes (`core-vm-interpreter`,
`parser-loader`, `erb-compiler`, …) whose behaviour currently stops at a
**seam, a stub, or a partial result**. Every entry here is work that is *done as
far as its own task text goes* but is not yet the full Emuera.EM behaviour its
spec scenario asks for.

This file is a progress-tracking list, not a design record. Update it as work
lands: when the real implementation replaces a seam, move the row's remainder
into `doc/differences.md` only if the final behaviour deliberately differs from
Emuera, otherwise delete the row. Rows are removed, not archived, so a clean file
means no known stubs remain.

> Distinct from `doc/differences.md`: that file records *deliberate* differences
> from Emuera with their reasons. This one records *unfinished* behaviour.
> Rows for work not yet started are listed in advance because their task text or
> dependencies already settle what they will be.

Last revised: 2026-12-12 (after erb-compiler sections 1–6; integration survey +
TEST.ERB/compat gap analysis).

## How an entry is written

Each row names the task, what exists today (with the seam's location), what is
missing for the spec's THEN clause, and which later task closes it.

| Task | Current state | Missing for the spec | Closed by |
| --- | --- | --- | --- |
| 2.14 | GETTIME packs `YYYYMMDDHHMMSSmmm` into one long and writes the target cell (`Vm.kt` GetTime branch). | Emuera's `RESULT:0` (numeric) and `RESULTS:0` (formatted string) side effects are not written. | GETTIME RESULT wiring ( erb-compiler section 7 / integration) |
| 2.15 | QUIT returns from the executor with `Execution.quit = true`; `GameFlowManager` knows a `QUIT → TITLE` transition. | Nothing converts `Execution.quit` into `GameState.QUIT` — no production consumer of the flag outside `Vm`. | game-flow wiring (integration change) |
| 3.9 | Variable ops green; `ADDCHARA` still adds a blank character named `chara<n>` (`VariableEvaluator.addChara`). | Character templates from `CHARA*.CSV` (ConstantData + name/seed values), so `NAME:1 == "博麗霊夢"`, `ABL:1:技巧` seeds etc. work; the sample/compat CSVs use `Chara0.csv`-style lowercase names the current `loadNameTables` does not match. | CSV/chara-template wiring (integration change) |
| 5.11 | `PRINTL`/`PRINTW`/`PRINTFORML` compile to `Print` + a trailing `"\n"` argument. | PRINTW's wait-for-input after printing is not representable in the current Print opcode; it is dropped. | PRINT wait semantics (with frontend input flow) |
| 5.13 | FORM interpolation `%expr%`, `{expr}`, `***` segments, `\@cond?a#b\@` compile. | `{A,4}`-style width/alignment padding throws `CompileException` ("not supported yet"). | FORM width/align support |
| 5.15 | `LOADDATA` loads a slot packet into the target variable. | The VM stores only `values.firstOrNull()` into one cell — multi-target LOADDATA statements lose everything after the first element. | VM LoadData multi-value |
| 5.17 | `INPUT`/`INPUTS` accept Emuera's `(defaultValue, canClick, allowSkip)` and write `RESULT:0`/`RESULTS:0`. | The VM input seam has no default-value field, so a given defaultValue is accepted and dropped. | VM input default-value support |
| 5.23 | `DELCHARA n` removes one character per emitted record. | Emuera's multi-arg/range form (`DELCHARA 0, 2-4`) — the VM's `CharaDel` reads only `args[0]`. | VM CharaDel ranges |
| 5.9 | TRY/CATCH/ENDCATCH push/pop handler regions. | Only `FunctionNotFoundException` and `FunctionCompileException` are catchable in-region; other `VmException`s (type mismatch, bounds) propagate out of the whole run, where Emuera's TRYC catches them. | TRY/CATCH catch scope (deliberate-scope decision; revisit against Emuera's TRYC) |
| 6.4 | CALL binds args into the callee's scoped ARG/ARGS/privates per the header. | Extras beyond the declared header bind positionally to `ARG:i`/`ARGS:i` by runtime type; Emuera's `ConvertArg` errors `TooManyFuncArgs`. Lazy compilation cannot arity-check the callee at the call site. Deliberate deviation — move to `doc/differences.md` when the integration change lands. | integration change (then doc/differences.md) |
| 6.1 | Bare `LOCAL`/`ARG` outside any function resolves to the shared built-in slot. | Emuera errors `CannotGetKeyNotExistRunningFunction` when a local is read outside a running function. | function-context error (integration change) |
| 6.1 (ERH) | `ErhLoader` produces `ErhData` (macros, `#DIM`/`#DIMS` user variables incl. SAVEDATA/CHARADATA, `.ERD` data) — tested, but consumed by nothing in main. | ERH→store/compiler hand-off: macros usable at use sites, user variables declared into `VariableStore.arrays`, ERD initial data loaded. TEST.ERB's `CHECKCOUNT` lives in `DIM.ERH`, so this gates the 9.1 run. | integration change |
| 6.1 (CSV) | `loadVariableSizeCsv`/`loadGameBaseCsv`/`loadNameTables` are tested but never called from main; `VariableStore.csvNameTables` has no writer; `CHARDATA`/`ITEMDATA` builtins are stubs returning 0; `GAMEBASE_*` functions return `""`/`0` though the loaders exist. | Startup CSV wiring + the samples' lowercase `Chara0.csv`-style filenames + `GAMEBACK`… see 3.9. | integration change |
| 2.17 | The full engine chain (ErbLoader → LazyFunctionTable → FunctionCache → ErbFunctionCompiler → Vm) is proven end-to-end in `FunctionCompilerIntegrationTest`; a real `ConsoleOutput` (`ConsoleBufferWriter`) and `InputProvider` (`FrontendInputProvider`) are wired in `EraJvmApplication`. | Running `sample/ERB/TEST.ERB` itself: a headless runner/assembly path (no production code loads ERB/ERH/CSV today; `createVm()` passes no FunctionTable), plus the language-coverage tiers listed under 9.1. | integration change (runner) |
| 9.1 | Blockers named in the row ("no `main` entry point or console model exists yet") are gone: the console model, input handler, and the loader→compiler→VM chain all exist and are tested. | (a) Startup assembly: one store + one Vm built from ErbLoader/ErhLoader/CSV loaders behind a headless runner. (b) Language coverage for TEST.ERB, ~40 clusters, gated by: raw-text PRINT args (`PRINTFORML OK  %ARGS%` — the CHECK/CHECKS helpers themselves), `SIF`, `#DEFINE` macro expansion (stored, never applied), string `=` / `'=` FORM-text assignment (and `'` currently lexes as a comment — Emuera's `;` is the comment), `CONTINUE`/`BREAK`, `VARSIZE`, and a first built-in-function slice (variadic MAX/MIN, LIMIT, SUMARRAY, byte-semantics STRLENS/STRFIND/SUBSTRING, TOSTR formats, regex STRCOUNT/REPLACE/ESCAPE, GETCHARA/FINDCHARA, RAND 0/2-arg forms). Then the walls: CSV-name indexing (`ABL:1:技巧`, `FLAG:周回数`), CHARA templates + `*NAME` resolver entries, `#FUNCTION`/`RETURNF`/`CALLF`, SELECTCASE family, DO/LOOP, CALLFORM/TRY* family, multi-value RETURN, ++/-- in expressions, `@"…"` interpolation, e/p numeric suffixes, PRINTDATA, VARSET/SPLIT/SWAP/ARRAYSORT family, MAP_*/DT_*/XML_* subsystems, graphics functions, SAVEGLOBAL/SAVECHARA statements, ~45 more built-in names. | integration change (proposed) |
| 9.2 | Same pipeline readiness as 9.1; compat SYSTEM.ERB's runner (`@SYSTEM_TITLE` + `CALL CORE_*` + final `=== A checks; B passed, C failed ===` line) adds no unique constructs beyond 9.1's list except `RESTART` and `WAIT` as an executable statement. | Same as 9.1 (assembly + language tiers); the run then reports the real pass/fail counts. | integration change (proposed) |
| 9.3 | Not started. | Cross-checking label dictionary, array IDs, constant tables vs `references/emuera-em` `LabelDictionary.cs`/`ConstantData.cs` requires the 9.1/9.2 runs first. | integration change (after 9.1/9.2) |
| 7.5 | `SaveRoundTripTest` loads the Emuera-written `sample/save00.sav` through `EraBinaryReader.readDocument()`, re-saves via `writeSave`, byte-for-byte identical. | Only this one uncompressed reference save: the gzip variant, and the 2D/3D, MAP/XML/DT encoders, are not exercised by a file Emuera actually wrote; `finish()` still hardcodes `extraCount = 0` (Emuera's `EraBDConst.DataCount` is 0, so no drift today) | more Emuera-written reference saves (gzipped, and one with maps/XML/data tables) |
| 7.6 | `SystemProc` supports slots `SAVE00.sav`… via `slotFileName`/`checkSave`/`saveGame`/`loadGame`/`deleteSave`. | Only slot 0 is covered by tests; no test exercises multiple distinct slots each holding different values/metadata, loaded back independently. | save-slot tests |
| 7.7 | `EraTextSave` writes SAVEDATA text format (header + `__EMUERA_1808_STRAT__` + `V0:`…`VN:` + `__EMU_SEPARATOR__`) but omits the eramaker character/globals sections. | Full eramaker + Emuera section round-trip in `EraTextSave.save()` so EraJVM can write a complete text save Emuera can load. Beyond that, SAVEGAME-level saves snapshot the *whole* variable state — nothing serializes/restores a full `VariableStore` (characters, globals, RNG) yet. | `EraTextSave` full-format write + whole-state save |
| 8.3 | The EraJVM-written-save half is closed by 7.5: `writeSave` re-encodes `sample/save00.sav` byte-for-byte, so an EraJVM-written save *is* verifiable without Emuera.exe. | The other half needs .NET/Wine: no one can run Emuera.exe here, so no EraJVM-written save has been reloaded by Emuera itself. Agreed closing sequence (2026-12-10): get `sample`/`compat` green under EraJVM first (8.1/8.2) so a save means something, then — at playable/near-complete state — run a manual pass with real user input: play to a save point, save via SAVEDATA/SAVEGAME, open that file in Emuera.exe and confirm it loads and resumes; cross-check the same bytes in emuera-tty (its `erasav.rs` is an independent implementation of the same format, useful to localize a format bug, though it does not close this row). | manual pass with user input at playable/near-completion |

## Closed rows (removed 2026-12-12)

- **2.12** (console seam) — closed: `ConsoleBuffer`/segments/`HtmlParser`/`HtmlRenderer` landed with the console-frontend change, and `ConsoleBufferWriter` implements `Vm.ConsoleOutput` for real.
- **config 6.3** (settings UI stub) — closed: `frontend/settings/SettingsWindow.kt` consumes config snapshot/pending/bindings with tests. (Opening it from the running app is part of the startup-assembly work above.)

## Rules for keeping this honest

- A row is added only when a task's `[x]` hides a stub, and it states the task's
  own wording ("stub for now", "delegate to …") where that wording exists.
- A row is deleted when the real implementation lands — it does not move to
  `doc/differences.md` unless the final behaviour deliberately differs.
- Marking a task `[x]` while its row above is unresolved is allowed only when the
  task's own text defers the remainder; the row is the record of that deferral.
