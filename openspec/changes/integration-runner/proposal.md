# Proposal

## Why

Every engine piece of EraJVM now exists and is unit-tested — loader → function compiler → VM, console model, input handler, CSV/ERH loaders, slot save/load — but nothing assembles them: no production code loads an ERB game, the running VM has an empty function table, and neither `sample/ERB/TEST.ERB` nor `compat/ERB/SYSTEM.ERB` can execute (the acceptance criteria of erb-compiler §7, parser-loader §9, and core-vm 8.1/8.2/2.17). A gap analysis against those suites found ~40 language-coverage clusters the compiler/VM do not support yet, plus two whole subsystems (MAP/DT/XML, graphics) and whole-state save serialization.

## What Changes

- **Startup assembly**: one production path that loads a game directory — ERB (ErbLoader), ERH (`ErhLoader` → macros, user `#DIM` variables, `.ERD` data into the store), CSVs (VariableSize, GAMEBASE, name tables, `CHARA*.csv` character templates) — into a single `VariableStore` behind a single `Vm` with a `LazyFunctionTable`; `EraJvmApplication` stops constructing three disconnected `Vm`s.
- **Headless runner**: a non-GUI entry point that assembles the pipeline, executes an entry function, and reports `OK <name>`/`NG <name>` lines and the final `=== A checks; B passed, C failed ===` summary — the harness for TEST.ERB, compat SYSTEM.ERB, and the save-round-trip checks.
- **Language coverage to full-green** (the gap tiers from TEMPORARY_DIFFERENCES 9.1/9.2):
  - statements: raw-text PRINT argument mode, `SIF`, `CONTINUE`/`BREAK`, `DO`/`LOOP`, `SELECTCASE`/`CASE` (incl. `TO`/`IS` forms), `#FUNCTION`/`RETURNF`/`RETURNFORM`/`CALLF`, `CALLFORM`/`GOTOFORM`/`TRYCALL`/`TRYJUMP`/`TRYGOTO`/`TRYCCALL` family, multi-value `RETURN` and list assignment, `PRINTDATA`/`DATA`/`ENDDATA`, `VARSET`/`VARSETEX`, `SPLIT`, `SWAP`, array ops (`ARRAYSORT`/`ARRAYSHIFT`/`ARRAYREMOVE`/`ARRAYCOPY`), `WAIT`/`RESTART`/`BEGIN`/`VARSIZE`/`DRAWLINE`/`TIMES`/`BAR`/`SETCOLOR`-class, `SAVEGLOBAL`/`LOADGLOBAL`/`SAVECHARA`/`LOADCHARA`.
  - expressions: `++`/`--` in expression position, `e`/`p` numeric suffixes, `@"…"` interpolated string literals, `{}`/`[IF_DEBUG]` line-joining/preprocessor fixes, `'` as string-quote instead of comment (Emuera's `;` is the comment).
  - compiler-level forms: `#DEFINE` macro expansion at use sites, string `=` / `'=` FORM-text assignment (raw-to-end-of-line RHS), FORM width/alignment padding (`{A,4}`).
  - built-in functions: variadic `MAX`/`MIN`, `LIMIT`/`INRANGE`/`SIGN`/`CBRT`/`LOG10`/`SUMARRAY`/`MATCH`/`GROUPMATCH`/… array/chara finders, regex-correct `STRCOUNT`/`REPLACE`/`ESCAPE`, byte-semantics `STRLENS`/`STRLENSU`/`SUBSTRING`/`STRFIND`, formatted `TOSTR`, `CSV*` accessors, `RAND` 0/2-arg forms, `GETCONFIG`, and the ~45-name backlog.
  - **MAP/DT/XML subsystems**: Emuera's `MAP_*`, `DT_*`, and `XML_*` function families (the DataTable stand-in and XML document model).
  - **Graphics function set**: `GCREATE`/`GCLEAR`/`GGETCOLOR`/`GDRAW*`/sprite functions backing TEST.ERB's GTEST block (VM-side semantics; rendering is the frontend's).
- **Game data wiring**: `VariableStore.csvNameTables` populated at startup (incl. the samples' lowercase `Chara0.csv` filenames), character templates feeding `ADDCHARA`, CSV-name indexing (`ABL:1:技巧`, `FLAG:周回数`) at compile/run time, `*NAME` variable entries, `GAMEBASE_*` functions reading the loaded GameBase, ERH→compiler/store hand-off.
- **Whole-state save**: serialization/restoration of a full `VariableStore` (built-ins, characters, globals, user arrays, RNG state) for SAVEGAME-level saves, so TITLE→SHOP→TRAIN→SAVE→LOAD works; `EraTextSave` gains the eramaker character/globals sections.
- **QUIT plumbing**: `Execution.quit` drives the game-flow `QUIT` state.
- **Accepted-and-dropped directives** get real semantics where suites need them (`#LOCALSIZE`/`#LOCALSSIZE` sizing, `#DIM` initializers/`REF` parameters, `[IF_DEBUG]`/`[IF_NDEBUG]`).

## Capabilities

### New Capabilities
- `vm/game-pipeline`: loading a game directory (ERB+ERH+CSV) into one assembled VM and running it — the startup assembly, headless runner, suite reporting (`OK`/`NG` lines and the compat summary), and QUIT→game-state plumbing.
- `vm/erb-language`: the full eraBasic statement/expression/builtin-function semantics EM games use beyond the compiler baseline — control-flow completeness, raw-text PRINT/assignment forms, `#FUNCTION` methods, macro expansion, the MAP/DT/XML and graphics function families, and the built-in function backlog.
- `vm/game-data`: game-data integration — ERH variables/macros in the store and compiler, CSV name tables and character templates, CSV-name indexing, `GAMEBASE_*` accessors.
- `vm/state-save`: whole-`VariableStore` save/restore for SAVEGAME-level saves (built-ins, characters, globals, user arrays, RNG), text-format completeness.

### Modified Capabilities

(none — no main specs exist yet; all four capabilities above are introduced as new capability specs)

## Impact

- `src/main/kotlin/erajvm/frontend/EraJvmApplication.kt` (assembly, single shared Vm), new headless runner entry point.
- `src/main/kotlin/erajvm/parser/` (macro expansion, `'`/comment fix, `e`/`p` suffixes, raw-text arg modes, line-joining), `src/main/kotlin/erajvm/vm/compiler/` (StatementCompiler dispatch, ExpressionCompiler, ErbFunctionCompiler), `src/main/kotlin/erajvm/vm/` (Instruction/Codec new opcodes, VariableEvaluator CSV-name indexing + chara templates, VariableStore, BuiltinFunctions backlog, new MAP/DT/XML and graphics function backends, state-save serialization, EraTextSave).
- Test suites: new integration tests running `sample/ERB/TEST.ERB` and `compat/ERB/SYSTEM.ERB` end-to-end with OK/NG assertions.
- Acceptance: erb-compiler 7.1/7.2 (all `CALL CHECK`s print `OK`; compat summary shows 0 failed), parser-loader 9.1–9.3, core-vm 8.1/8.2/2.17. TEMPORARY_DIFFERENCES rows 2.14/2.15/2.17/3.9/7.7/9.1–9.3 close or shrink; row 6.4's extras-binding deviation moves to `doc/differences.md`.
