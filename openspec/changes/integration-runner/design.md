# Design

## Context

Every engine piece exists and is unit-tested (see proposal.md — Why): ErbLoader (with body retention and header params), ErhLoader/IdentifierDictionary/ERD, CSV loaders, ErbFunctionCompiler + StatementCompiler + ExpressionCompiler, the VM with scoped locals/args, ConsoleBufferWriter/FrontendInputProvider, SystemProc slot save/load. What's missing is the assembly between them and the language surface the suites exercise; the gap inventory lives in TEMPORARY_DIFFERENCES (rows 2.17, 9.1, 9.2) and drove the proposal's tier list.

## Goals / Non-Goals

- **Goal**: `sample/ERB/TEST.ERB` and `compat/ERB/SYSTEM.ERB` run under a headless runner and reach full green (erb-compiler 7.1/7.2); the same pipeline backs the libGDX app; SAVEGAME-level state saves round-trip.
- **Goal**: Byte-format compatibility is preserved everywhere saves are touched.
- **Non-Goal**: New frontend rendering (console model, HTML renderer, input handler are done; graphics here means the VM-side G-buffer/sprite *semantics* over the existing resource layer, not new rendering paths).
- **Non-Goal**: Performance work (after-completion per CLAUDE.md), Anchor-only features, config or settings changes.

## Decisions

### 1. Assembly as a reusable `GamePipeline` component, consumed by both the headless runner and the app
A single assembly type loads a game dir → one `VariableStore` + one `Vm(functions = LazyFunctionTable(...), store, console, input, save, load)` and exposes the console buffer for inspection. `EraJvmApplication` drops its three disconnected `createVm()` calls and constructs the pipeline once; the headless runner is a thin `main` over the same component.

**Why**: the FunctionCompilerIntegrationTest's `Assembled` pattern is already proven; lifting it avoids divergence between "what tests run" and "what the app runs". Alternative (wiring inside `Vm`'s constructor) was rejected — the VM must not know about loaders.

### 2. Headless runner drives the same console buffer the GUI uses
The runner reads output by rendering/inspecting the `ConsoleBuffer` (or a capturing `ConsoleOutput` in tests). Suite assertions parse `OK `/`NG ` prefixed lines and the `=== A checks; B passed, C failed ===` summary.

### 3. Raw-text argument modes are pre-lex line classification, not lexer changes
Emuera decides `PRINT …` and `LOCALS = …` argument styles *before* tokenizing the rest of the line. EraJVM mirrors that: the statement compiler classifies the line from its first tokens, then hands the remaining *raw source text* to the FORM parser / string-expression path. `;` becomes the comment marker in the lexer and `'` the string-expression quote; `e`/`p` suffixes are a `readNumber` extension.

**Why**: Emuera's `LexicalAnalyzer`/`ArgumentBuilder` classify by line shape first; trying to recover raw text from tokens loses whitespace that FORM strings preserve. Alternative (lexer emits text tokens) rejected — it changes every existing call site.

### 4. Macro expansion is textual, at the loader, before tokenization
`#DEFINE` bodies (ERB + ERH, ERH loaded first per Emuera's order) substitute into instruction lines before `LogicalLineParser`/compile, skipping `[SKIPSTART]`-style directive lines and FORM-string interiors per Emuera's substitution rules (EraSlop ERH doc: `#DIM`/`@EVENTFIRST` regions are not substituted).

### 5. CSV-name indexing resolves at compile time against loaded name tables
`NAME:index` indices resolve through `VariableStore.csvNameTables` during variable resolution (unknown name → `CompileException`, as in Emuera's `VariableEvaluator`). The resolver gains the missing `*NAME` variables and the ITEM/UP/PALAMLV/… entries. Chara templates load into a template list; `ADDCHARA n` copies template values into the new `CharacterVariables` (replacing the blank `chara<n>` path).

### 6. MAP/DT/XML and graphics land as VM-side models over existing seams
`MAP_*` maps to in-memory ordered maps (Emuera's `Utils.cs` stand-in), `DT_*` to a data-table model whose console rendering goes through the existing console `<div>` behavior, `XML_*` to a document model backed by a Java XML parser with Emuera's serialization. Graphics functions operate on the resource layer's G-buffer model (CPU-side buffers suffice for the VM semantics; libGDX textures stay the frontend's concern). `SAVEGLOBAL`/`SAVECHARA` write Emuera's file formats via the existing save IO.

### 7. Whole-state save extends the existing binary/text writers in Emuera's section order
`EraBinaryWriter`/`EraSaveIo` gain the eramaker character/globals/user-array/RNG sections (cross-checked against `VariableEvaluator.SaveToStream*` and emuera-tty's `erasav.rs`/`save.rs`); `EraTextSave` gains the text-format equivalents. SAVEGAME/LOADGAME and F5/F9 call the state snapshot instead of the value-packet path. `SaveRoundTripTest`'s byte-for-byte guarantee must not regress.

### 8. Suite green is climbed tier by tier, with the suites themselves as the test harness
Implementation order follows the gap tiers (raw-text/SIF/macros → string assignment/`#FUNCTION` → control-flow family → CSV name indexing + templates → builtin backlog → MAP/DT/XML → graphics → state save). Each tier adds unit tests plus a run of the suites whose OK/NG count must not regress.

## Risks / Trade-offs

| Risk | Mitigation |
| --- | --- |
| ~40 language clusters is a wide surface; regressions in green tests | Tier order keeps each cluster independently testable; full suite run after each tier; suite OK-counts tracked in tasks |
| `'` comment→quote change breaks existing tests/sources | Sweep `src/` and `sample/`/`compat/` for `'` usage first; the lexer change lands with its own unit tests |
| Byte-format risk in state-save sections | Cross-check every section against the C# writer and emuera-tty's Rust writer; extend `SaveRoundTripTest` with the real `save00.sav` state sections before writing new code |
| MAP/DT/XML semantics drift | Emuera.EM's `Utils.cs`/`Creator.Method.cs` are the reference; port behavior, not data structures |
| FORM raw-text whitespace rules (trailing spaces, full-width spaces) | Test against TEST.ERB/CORE_FORM literals verbatim (e.g. `LOCALS = 　x  `) |
| `#FUNCTION` evaluation model (frame-less CALLF vs CALL) | Start with CALL-backed `RETURNF` (frame per call, catchable), add `CALLF` frame-less only where TEST.ERB needs it; Emuera's `IsMethod` path is the reference |

## Migration Plan

1. Assembly + headless runner land first (suites run, mostly NG).
2. Language tiers land in the order above; after each, run both suites and record the OK/NG counts.
3. State-save sections land once the suites' variable surface is exercised (so a save means something, per the agreed 8.3 sequence).
4. Acceptance: TEST.ERB all `OK`; compat summary `0 failed`; `SaveRoundTripTest` still byte-identical.
5. Rollback: each tier is additive behind the compilers/dispatcher; the assembly is a new component — revert is per-commit.

## Open Questions

(none — scope decisions were made with the maintainer: full-green single change)
