# TEMPORARY_DIFFERENCES

Tasks marked `[x]` in `openspec/changes/core-vm-interpreter/tasks.md` whose
behaviour currently stops at a **seam, a stub, or a partial result**. Every entry
here is work that is *done as far as its own task text goes* but is not yet the
full Emuera.EM behaviour its spec scenario asks for.

This file is a progress-tracking list, not a design record. Update it as work
lands: when the real implementation replaces a seam, move the row's remainder
into `doc/differences.md` only if the final behaviour deliberately differs from
Emuera, otherwise delete the row. Rows are removed, not archived, so a clean file
means no known stubs remain.

> Distinct from `doc/differences.md`: that file records *deliberate* differences
> from Emuera with their reasons. This one records *unfinished* behaviour.
> Rows for work not yet started (2.17) are listed in advance because their
> task text or their dependencies already settle what they will be.

## How an entry is written

Each row names the task, what exists today (with the seam's location), what is
missing for the spec's THEN clause, and which later task closes it.

| Task | Current state | Missing for the spec | Closed by |
| --- | --- | --- | --- |
| 2.12 | PRINT/PRINTBUTTON/HTML_PRINT evaluate their operands and hand them to a `ConsoleOutput` fun interface (`Vm.kt:47`, `Vm.kt:101`); dispatch at `Vm.kt:263`, `Vm.kt:271`, `Vm.kt:282`. | Nothing consumes it by default — no console model, no styled segments, no buttons that only exist since the last input, no HTML tag parsing (DIV/SPAN/IMG); the spec's THEN asks for parsed-and-rendered tags. | console/frontend change (not in this change's tasks) |
| 2.14 | GETTIME packs `YYYYMMDDHHMMSSmmm` into one long and writes the target cell (`Vm.kt:314`). | The variable system exists (section 3), but `Vm` writes to raw cells, not through `VariableStore`/`VariableEvaluator`, so Emuera's `RESULT:0` (numeric) and `RESULTS:0` (formatted string) are not set. | wiring `Vm` cell writes through `VariableEvaluator` (not in this change's tasks) |
| 2.15 | QUIT returns from the executor with `Execution.quit = true` (`Vm.kt:332`), leaving the run's cells as they were. | No consumer: `Process.SystemProc`'s state machine (return to title, quit the game) is not implemented. | game-flow/system-proc change (not in this change's tasks) |
| 3.9 | Unit tests cover variable read/write, character ops and array ops against `specs/vm/variable-system/spec.md`: `VariableEvaluatorTest`, `ArrayVariableTest`, `CharacterVariablesTest`, `VariableStoreTest`, `VariableRefTest`, `CsvVariableLoaderTest` all green (291 tests across the suite). | The task's other half — running `sample/ERB/TEST.ERB`'s `CALL CHECK`s — needs the ERB loader and a frontend that can show `OK`/`NG`, as 2.17's row says. `ADDCHARA` (`VariableEvaluator.kt`) also still adds a blank character named `chara<n>` until character templates (ConstantData + the chara CSVs) are loaded. | parser-loader change (as 2.17); character templates |
| 7.5 | `SaveRoundTripTest` loads the Emuera-written `sample/save00.sav` through `EraBinaryReader.readDocument()` (`EraSaveIo.kt`), re-saves via `writeSave`, and compares byte-for-byte — identical, including the character-count i64, the three Eoc-closed character runs and the double EOF. | Only this one uncompressed reference save is covered: the gzip variant, and the 2D/3D, MAP/XML/DT encoders, are not exercised by a file Emuera actually wrote; `finish()` still hardcodes `extraCount = 0` (Emuera's `EraBDConst.DataCount` is 0, so no drift today) | more Emuera-written reference saves (gzipped, and one with maps/XML/data tables) |
| 8.3 | The EraJVM-written-save half is closed by 7.5: `writeSave` re-encodes `sample/save00.sav` byte-for-byte, so an EraJVM-written save *is* verifiable without Emuera.exe. | The other half needs .NET/Wine: no one can run Emuera.exe here, so no EraJVM-written save has been reloaded by Emuera itself. Agreed closing sequence (2026-12-10): get `sample`/`compat` green under EraJVM first (8.1/8.2) so a save means something, then — at playable/near-complete state — run a manual pass with real user input: play to a save point, save via SAVEDATA/SAVEGAME, open that file in Emuera.exe and confirm it loads and resumes; cross-check the same bytes in emuera-tty (its `erasav.rs` is an independent implementation of the same format, useful to localize a format bug, though it does not close this row). | manual pass with user input at playable/near-completion |
| 7.6 | `SystemProc` supports slots `SAVE00.sav`… via `slotFileName`/`checkSave`/`saveGame`/`loadGame`/`deleteSave` | Only slot 0 is covered by tests; no test exercises multiple distinct slots each holding different values/metadata, loaded back independently | save-slot tests |
| 7.7 | Not started — `EraTextSave` writes SAVEDATA text format (header + `__EMUERA_1808_STRAT__` + `V0:`…`VN:` + `__EMU_SEPARATOR__`) but omits the eramaker character/globals sections, so it cannot save back a full Emuera text save byte-for-byte | Full eranaker + Emuera section round-trip in `EraTextSave.save()` so EraJVM can write a complete text save that Emuera can load | `EraTextSave` full-format write |
| 2.17 | Not started — opcode coverage is hand-built unit tests (`VmStatementTest` etc.), not `TEST.ERB` itself. | Running `sample/ERB/TEST.ERB` needs an ERB loader, `CALL CHECK`/`CALL CHECKS`, and a frontend that can show `OK`/`NG`; none exist yet and no task in this change provides them. | parser-loader change (not in this change's tasks) |
| 9.1 | Not started — `openspec/changes/parser-loader/tasks.md` marks 9.1 `[ ]`. | Running `sample/ERB/TEST.ERB` needs the ERB loader (Section 6 done), `CALL CHECK`/`CALL CHECKS` dispatch, and a frontend that can print `OK`/`NG`; no `main` entry point or console model exists yet. | console/frontend change with a runnable entry point |
| 9.2 | Not started — `openspec/changes/parser-loader/tasks.md` marks 9.2 `[ ]`. | Running `compat/ERB/SYSTEM.ERB` needs the same executable pipeline as 9.1 plus its label/function resolution; no consumer can execute it and report `OK`/`NG` or the final `=== A checks; B passed, C failed ===` line. | console/frontend change with a runnable entry point |
| 9.3 | Not started — `openspec/changes/parser-loader/tasks.md` marks 9.3 `[ ]`. | Cross-checking label dictionary, array IDs, constant tables vs Emuera requires a working ERB load+execute pass (9.1/9.2) and comparison code against `references/emuera-em` `LabelDictionary.cs`/`ConstantData.cs`. | console/frontend change with a runnable entry point |
| config 6.3 | Config `reload()` + observer diff/notify implemented and tested in ConfigTest; no settings UI stub exists to consume reload notifications | Settings window / settings UI rendering does not exist; it belongs to the console-frontend change which is not yet started | console-frontend change (settings-window task) |

## Rules for keeping this honest

- A row is added only when a task's `[x]` hides a stub, and it states the task's
  own wording ("stub for now", "delegate to …") where that wording exists.
- A row is deleted when the real implementation lands — it does not move to
  `doc/differences.md` unless the final behaviour deliberately differs.
- Marking a task `[x]` while its row above is unresolved is allowed only when the
  task's own text defers the remainder; the row is the record of that deferral.