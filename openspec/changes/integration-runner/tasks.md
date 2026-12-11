# Tasks

## 1. Startup assembly & headless runner

- [ ] 1.1 Implement `GamePipeline`: loads a game dir → ErbLoader + ErhLoader (macros/user vars/ERD into the store) + CSVs (VariableSize, GAMEBASE, name tables, CHARA templates) → one `VariableStore` → one `Vm(functions = LazyFunctionTable(...), store, console, input, save, load)`; verify with a unit test assembling `sample/` with zero load errors — file: src/main/kotlin/erajvm/frontend/EraJvmApplication.kt
- [ ] 1.2 Rewire `EraJvmApplication` to construct the pipeline once (drop the three disconnected `createVm()` Vms); verify the app compiles and the existing frontend tests stay green — file: src/main/kotlin/erajvm/frontend/EraJvmApplication.kt
- [ ] 1.3 Headless runner entry point: assemble from a game dir, execute a named entry function, expose the produced console text and result/quit flags; verify by running `@SELFTEST` from TEST.ERB and observing output (OK/NG counts expected to be low initially) — file: src/main/kotlin/erajvm/ (runner)
- [ ] 1.4 QUIT plumbing: convert `Execution.quit` into the game-flow `QUIT` transition; verify with a unit test running a QUIT-ending function through the pipeline — file: src/main/kotlin/erajvm/gameflow/GameFlowManager.kt
- [ ] 1.5 Suite harness test: a test that runs TEST.ERB and compat SYSTEM.ERB headlessly, parses `OK `/`NG ` lines and the `=== A checks; B passed, C failed ===` summary, and asserts on the counts (assertion tightened to full-green in 7.x) — file: src/test/kotlin/erajvm/integration/

## 2. Lexer & parser parity

- [ ] 2.1 `;` becomes the line comment; `'` no longer comments (verify: unit test `A = 1 ; note` and that `'` reaches the statement layer) — file: src/main/kotlin/erajvm/parser/Lexer.kt
- [ ] 2.2 `e`/`p` numeric suffixes in `readNumber` (verify: `3e2`/`3p4` unit tests) — file: src/main/kotlin/erajvm/parser/Lexer.kt
- [ ] 2.3 `{}` brace line-joining in `LogicalLineParser` (verify: CORE_SYNTAX brace-join literals) — file: src/main/kotlin/erajvm/parser/logicallines/LogicalLine.kt
- [ ] 2.4 `[IF_DEBUG]`/`[IF_NDEBUG]` preprocessor conditionals seeded from the debug flag (verify: unit test both branches) — file: src/main/kotlin/erajvm/parser/erbloader/ErbLoader.kt
- [ ] 2.5 `#DEFINE` macro expansion at use sites, textual, pre-tokenize, skipping directive lines and FORM interiors (verify: `MAXCHARA == 10` compiles; CORE_HEADER load progresses) — file: src/main/kotlin/erajvm/parser/erbloader/ErbLoader.kt

## 3. Raw-text forms (gate for CHECK/CHECKS)

- [ ] 3.1 Raw-text PRINT argument mode: unquoted rest-of-line → FORM text for the PRINT family (verify: `PRINTFORML OK  %ARGS%` compiles and prints; CHECK/CHECKS callable) — file: src/main/kotlin/erajvm/vm/compiler/StatementCompiler.kt
- [ ] 3.2 SIF one-line conditional (verify: TEST.ERB CHECK helper runs both branches) — file: src/main/kotlin/erajvm/vm/compiler/StatementCompiler.kt
- [ ] 3.3 String `=` raw FORM-text assignment, empty RHS, and `'=` string-expression assignment (verify: `LOCALS = abc`, `LOCALS = 値は{A}で…"…"`, `LOCALS '= "a" + STR`, `LOCALS = 　x  ` literals) — file: src/main/kotlin/erajvm/vm/compiler/StatementCompiler.kt
- [ ] 3.4 FORM width/alignment padding `{A,4}` / `%A,5 LEFT%` (verify: TEST.ERB/CORE_FORM width literals) — file: src/main/kotlin/erajvm/vm/compiler/StatementCompiler.kt

## 4. Control-flow completeness

- [ ] 4.1 `CONTINUE`/`BREAK` in loops (verify: TEST.ERB "for" block) — file: src/main/kotlin/erajvm/vm/compiler/StatementCompiler.kt
- [ ] 4.2 `DO`/`LOOP` (verify: TEST.ERB do-loop block) — file: src/main/kotlin/erajvm/vm/compiler/StatementCompiler.kt
- [ ] 4.3 `SELECTCASE`/`CASE`/`CASEELSE` with `TO`, `IS op`, string cases, trailing commas, `BREAK` (verify: TEST.ERB "select"/"caseisand"/"casetrail") — file: src/main/kotlin/erajvm/vm/compiler/StatementCompiler.kt
- [ ] 4.4 `CALLFORM`/`GOTOFORM`/`TRYCALL`/`TRYJUMP`/`TRYGOTO`/`TRYCCALL` with dynamic names, paren-arg form (verify: TEST.ERB:122,269; CORE_FLOW TRY family) — file: src/main/kotlin/erajvm/vm/compiler/StatementCompiler.kt
- [ ] 4.5 `RESTART`, `WAIT` (and `OUTPUTLOG` as accepted no-op) as executable statements (verify: compat SYSTEM.ERB WAIT line runs) — file: src/main/kotlin/erajvm/vm/compiler/StatementCompiler.kt
- [ ] 4.6 `BEGIN` statement → game-flow state transition (verify: sample SYSTEM.ERB `BEGIN SHOP`) — file: src/main/kotlin/erajvm/vm/compiler/StatementCompiler.kt

## 5. #FUNCTION methods & multi-value forms

- [ ] 5.1 `#FUNCTION`/`#FUNCTIONS` bodies with `RETURNF`/`RETURNFORM` callable in expressions (verify: TEST.ERB @SQUARE/@FACT) — file: src/main/kotlin/erajvm/vm/compiler/ErbFunctionCompiler.kt
- [ ] 5.2 `CALLF` (verify: CORE_FLOW CALLF use) — file: src/main/kotlin/erajvm/vm/compiler/StatementCompiler.kt
- [ ] 5.3 Multi-value `RETURN 1, 2, 3` → RESULT:0… and list assignment `A:10 = 5, 3, 9, 1` (verify: TEST.ERB:148 multi-assign) — file: src/main/kotlin/erajvm/vm/compiler/StatementCompiler.kt
- [ ] 5.4 `++`/`--` in prefix and postfix expression position (verify: TEST.ERB `LOCAL++ + ++LOCAL`) — file: src/main/kotlin/erajvm/parser/expression/ExpressionParser.kt
- [ ] 5.5 `@"…"` interpolated string literals incl. nesting (verify: TEST.ERB:164-166) — file: src/main/kotlin/erajvm/parser/expression/ExpressionParser.kt

## 6. Data & array statements

- [ ] 6.1 `PRINTDATA`/`DATA`/`ENDDATA` (verify: TEST.ERB:156-158) — file: src/main/kotlin/erajvm/vm/compiler/StatementCompiler.kt
- [ ] 6.2 `VARSET`/`VARSETEX` (verify: TEST.ERB:146,243) — file: src/main/kotlin/erajvm/vm/compiler/StatementCompiler.kt
- [ ] 6.3 `SPLIT` statement form (verify: TEST.ERB SPLIT use) — file: src/main/kotlin/erajvm/vm/compiler/StatementCompiler.kt
- [ ] 6.4 `SWAP`, `ARRAYSORT`/`ARRAYSHIFT`/`ARRAYREMOVE`/`ARRAYCOPY`/`ARRAYMSORT` (verify: CORE_ARRAYS) — file: src/main/kotlin/erajvm/vm/compiler/StatementCompiler.kt
- [ ] 6.5 Misc small statements: `DRAWLINE`, `TIMES`, `POWER`, `SETBIT`/`CLEARBIT`/`INVERTBIT`, `STRLEN`/`STRLENU`/`STRLENFORM`, `BAR`, `SETCOLOR`-class, `ALIGNMENT`, `CLEARLINE`, `PUTFORM`, `SKIPDISP`, `DELALLCHARA`/`ADDVOIDCHARA`/`COPYCHARA`/`SORTCHARA`/`PICKUPCHARA` (verify: CORE_MATH/CORE_STRINGS/CORE_CHARA lines) — file: src/main/kotlin/erajvm/vm/compiler/StatementCompiler.kt
- [ ] 6.6 `#LOCALSIZE`/`#LOCALSSIZE` sizing, `#DIM` initializers (incl. CONST), `#DIM`/`#DIMS` `REF` parameters (verify: TEST.ERB LOCALSIZE_TEST, CORE_HEADER initializers) — file: src/main/kotlin/erajvm/vm/compiler/ErbFunctionCompiler.kt

## 7. Built-in function backlog

- [ ] 7.1 Variadic MAX/MIN + LIMIT/INRANGE/SIGN/CBRT/LOG10/EXPONENT/POWER (verify: CORE_MATH lines) — file: src/main/kotlin/erajvm/vm/compiler/BuiltinFunctions.kt
- [ ] 7.2 Array functions SUMARRAY/MAXARRAY/MINARRAY/MATCH/INRANGEARRAY/FINDELEMENT/FINDLASTELEMENT (verify: TEST.ERB:410) — file: src/main/kotlin/erajvm/vm/compiler/BuiltinFunctions.kt
- [ ] 7.3 GROUPMATCH/ALLSAMES/NOSAMES + GETCHARA/FINDCHARA/FINDLASTCHARA (verify: CORE_CHARA) — file: src/main/kotlin/erajvm/vm/compiler/BuiltinFunctions.kt
- [ ] 7.4 String function semantics fix: regex STRCOUNT/REPLACE/ESCAPE, byte-semantics STRLENS/STRLENSU, SUBSTRING/STRFIND start+negative-length, TOSTR format strings (verify: TEST.ERB "arith"–"replace" CHECKs) — file: src/main/kotlin/erajvm/vm/compiler/BuiltinFunctions.kt
- [ ] 7.5 TOINT/TOUPPER/TOLOWER/TOFULL/TOHALF/ISNUMERIC/CONVERT/MONEYSTR/BARSTR/UNICODE/UNICODEBYTE/CHARATU/STRFORM/HTML_ESCAPE-class/ISSKIP/GETCONFIG/ENUMFUNCBEGINSWITH (verify: CORE_STRINGS/CORE_VARS lines) — file: src/main/kotlin/erajvm/vm/compiler/BuiltinFunctions.kt
- [ ] 7.6 RAND 0-arg (`RAND:1`) and 2-arg forms wired to SFMT (verify: CORE_OPERATORS RAND checks) — file: src/main/kotlin/erajvm/vm/VariableEvaluator.kt
- [ ] 7.7 VARSIZE as a function; missing resolver entries ITEM/ITEMSALES/UP/DOWN/PALAMLV/EXPLV/EJAC/BOUGHT/LOSEBASE + the `*NAME` variables (verify: CORE_VARIABLES size tests, sample SYSTEM.ERB `UP:快C`) — file: src/main/kotlin/erajvm/vm/compiler/VariableResolver.kt

## 8. MAP / DT / XML subsystems

- [ ] 8.1 MAP_* family (create/size/get/set/has/keys/remove/clear/to-XML/from-XML/release) (verify: TEST.ERB MAPTEST) — file: src/main/kotlin/erajvm/vm/ (map model)
- [ ] 8.2 DT_* data table family incl. the console `<div>` stand-in rendering path (verify: TEST.ERB DT blocks) — file: src/main/kotlin/erajvm/vm/ (data table model)
- [ ] 8.3 XML_* document family (verify: TEST.ERB XML blocks) — file: src/main/kotlin/erajvm/vm/ (xml model)

## 9. Graphics function set

- [ ] 9.1 G-buffer functions GCREATE/GCREATED/GCLEAR/GGETCOLOR/GWIDTH/GDISPOSE/GSETPEN/GDRAWLINE/GDRAWSPRITE/GGETTEXTSIZE over the resource layer's buffer model (verify: TEST.ERB GTEST) — file: src/main/kotlin/erajvm/vm/ + erajvm/resources
- [ ] 9.2 Sprite functions SPRITECREATE/SPRITEDISPOSE and the color-matrix argument form (verify: TEST.ERB NEWFNTEST) — file: src/main/kotlin/erajvm/vm/ + erajvm/resources

## 10. Game data integration

- [ ] 10.1 ERH→store/compiler hand-off: ERH `#DIM` variables declared in creation order, macros expanded, `.ERD` initial data (incl. per-dimension `NAME@n.ERD`) loaded (verify: DIM.ERH's CHECKCOUNT/所持品数/盤面 usable in TEST.ERB) — file: src/main/kotlin/erajvm/parser/erhloader/ + GamePipeline
- [ ] 10.2 CSV startup wiring incl. lowercase `Chara0.csv`-style names; `GAMEBASE_*` functions read the loaded GameBase; CHARDATA/ITEMDATA return real lookups (verify: CORE_VARIABLES:22-26, sample CSVs load) — file: src/main/kotlin/erajvm/vm/CsvVariableLoader.kt + BuiltinFunctions.kt
- [ ] 10.3 Character templates feed ADDCHARA (NAME/CALLNAME/seeded values from CHARA*.csv) (verify: TEST.ERB/CORE_CHARA template checks) — file: src/main/kotlin/erajvm/vm/VariableEvaluator.kt
- [ ] 10.4 CSV-name indexing at compile time (`ABL:1:技巧`, `FLAG:周回数`, `BASE:TARGET:体力`); unknown name = CompileException (verify: TEST.ERB csvname block) — file: src/main/kotlin/erajvm/vm/compiler/VariableResolver.kt
- [ ] 10.5 CSV accessor functions CSVNAME/CSVCALLNAME/CSVNICKNAME/CSVBASE/CSVABL/CSVTALENT/CSVCFLAG/CSVCSTR/EXISTCSV (verify: TEST.ERB csvname_by_string) — file: src/main/kotlin/erajvm/vm/compiler/BuiltinFunctions.kt

## 11. Whole-state save

- [ ] 11.1 Binary state sections: eramaker characters, globals, user arrays, RNG state in Emuera's order, cross-checked against `VariableEvaluator.SaveToStream*` and emuera-tty `erasav.rs`; `SaveRoundTripTest` byte-compat must not regress (verify: round-trip a full state; load `sample/save00.sav` still identical) — file: src/main/kotlin/erajvm/vm/EraBinaryWriter.kt + EraSaveIo.kt
- [ ] 11.2 Text save: eramaker character/globals sections in `EraTextSave` (verify: text round-trip test) — file: src/main/kotlin/erajvm/vm/EraTextSave.kt
- [ ] 11.3 SAVEGAME/LOADGAME + F5/F9 use the whole-state snapshot; multi-slot independence (verify: TITLE→SHOP→TRAIN→SAVE→LOAD integration test; two slots hold different states) — file: src/main/kotlin/erajvm/vm/SystemProc.kt
- [ ] 11.4 SAVEGLOBAL/LOADGLOBAL/SAVECHARA/LOADCHARA/CHKCHARADATA/FIND_CHARADATA statements on Emuera file formats (verify: TEST.ERB:246-259) — file: src/main/kotlin/erajvm/vm/compiler/StatementCompiler.kt

## 12. Acceptance runs

- [ ] 12.1 TEST.ERB full green: every `CALL CHECK`/`CALL CHECKS` prints `OK`; the harness test asserts zero NG (verify: `./gradlew test` integration suite) — file: src/test/kotlin/erajvm/integration/
- [ ] 12.2 compat SYSTEM.ERB full green: `=== A checks; B passed, C failed ===` shows 0 failed (verify: harness test) — file: src/test/kotlin/erajvm/integration/
- [ ] 12.3 Parser-loader cross-checks (9.3): label dictionary, array IDs, constant tables vs `references/emuera-em` LabelDictionary.cs/ConstantData.cs (verify: comparison test) — file: src/test/kotlin/erajvm/integration/
- [ ] 12.4 Update TEMPORARY_DIFFERENCES.md: close 2.14/2.15/2.17/3.9/7.7/9.1–9.3 rows, move 6.4's extras-binding deviation to doc/differences.md (verify: doc review) — file: TEMPORARY_DIFFERENCES.md

## Workflow follow-up

- Re-run `openspec instructions apply --change integration-runner` at session start; work tiers in order, running the full Gradle suite after each.
- After full green: `openspec archive` per the workflow; erb-compiler/parser-loader/core-vm-interpreter archive after their acceptance rows are ticked.
- Emuera.exe cross-load of an EraJVM-written save (TEMPORARY_DIFFERENCES 8.3) stays a manual pass at playable/near-completion — outside this change.
