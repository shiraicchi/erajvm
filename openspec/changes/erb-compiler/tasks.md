# Tasks

## 1. Project Setup & Scaffolding

- [x] 1.1 Create `erajvm.vm.compiler` package; verify Gradle builds — file: references/emuera-em/Emuera/Runtime/Script/Statements/Instruction.cs
- [x] 1.2 Define `CompileException` for compile-time errors (unknown var, arity mismatch, undefined label, unknown function) — file: references/emuera-em/Emuera/Runtime/Script/Process.cs

## 2. Variable Resolver (vm/variable-resolver)

- [x] 2.1 Implement `VariableResolver` class: `resolve(name: String, context: ResolveContext): ResolvedVariable` — file: references/emuera-em/Emuera/Runtime/Script/Statements/Variable/VariableParser.cs
- [x] 2.2 Handle built-in integer variables (DAY, MONEY, FLAG, TFLAG, A-Z, LOCAL, ARG, GLOBAL, RANDDATA) — file: references/emuera-em/Emuera/Runtime/Script/Statements/Variable/VariableCode.cs
- [x] 2.3 Handle built-in string variables (SAVESTR, STR, RESULTS, TSTR, LOCALS, ARGS, GLOBALS) — file: references/emuera-em/Emuera/Runtime/Script/Statements/Variable/VariableCode.cs
- [x] 2.4 Handle character data variables (ISASSI, NO, BASE, MAXBASE, ABL, TALENT, EXP, MARK, PALAM, SOURCE, EX, CFLAG, JUEL, RELATION, EQUIP, TEQUIP, STAIN, GOTJUEL, NOWEX, DOWNBASE, CUP, CDOWN, TCVAR) — file: references/emuera-em/Emuera/Runtime/Script/Statements/Variable/VariableCode.cs
- [x] 2.5 Handle character string variables (NAME, CALLNAME, NICKNAME, MASTERNAME, CSTR) — file: references/emuera-em/Emuera/Runtime/Script/Statements/Variable/VariableCode.cs
- [x] 2.6 Handle 2D arrays (CDFLAG, DITEMTYPE, DA-DE) and 3D arrays (TA, TB) — file: references/emuera-em/Emuera/Runtime/Script/Statements/Variable/VariableCode.cs
- [x] 2.7 Handle global/local/arg prefixes (GBL_, LOCAL_, ARG_) with name operand — file: references/emuera-em/Emuera/Runtime/Script/Statements/Variable/VariableParser.cs
  - **Note**: this task's wording is wrong. `GBL_`/`LOCAL_`/`ARG_` are not language prefixes anywhere in Emuera — they are ordinary user-chosen `#DIM` names (anon-tw writes `#DIM LOCAL_地主`), which the generic name path already handles. The capability it was reaching for is Emuera's `VAR@FUNCNAME` **name operand** (`ExpressionParser.ReduceVariableIdentifier`'s `subId`, `IdentifierDictionary.GetVariableToken`'s `subKey`): every function's `LOCAL`/`LOCALS`/`ARG`/`ARGS` instance is stored under the composite name `LOCAL@function name`, so `LOCAL@EVENTFIRST:10` reads another function's copy, a bare `LOCAL` defaults to the enclosing function's, and a scope on any other variable is Emuera's `UsedAtForGlobalVar` error.
- [x] 2.8 Handle `#DIM` user arrays: resolve name → creation-order ID via `VariableStore.arrays` — file: references/emuera-em/Emuera/Runtime/Script/Data/UserDefinedVariable.cs
- [x] 2.9 Handle calculated vars (RAND, CHARANUM) with CALC flag — file: references/emuera-em/Emuera/Runtime/Script/Statements/Variable/VariableCode.cs
- [x] 2.10 Recognize CSV function calls (CHARDATA, ITEMDATA, SKILLDATA) as built-in functions, not variables — file: references/emuera-em/Emuera/Runtime/Script/Statements/Function/Creator.cs
- [x] 2.11 Case-insensitive name matching per Emuera tokenizer — file: references/emuera-em/Emuera/Runtime/Script/Parser/LexicalAnalyzer.cs
- [x] 2.12 Write unit tests for each variable kind; verify `VariableCode.index` and flags match Emuera — file: sample/ERB/TEST.ERB

## 3. Built-in Function Dispatcher (vm/builtin-function-dispatch)

- [x] 3.1 Define `BuiltinHandler` fun interface and `BuiltinFunctionDispatcher` with `Map<FunctionCode, BuiltinHandler>` — file: references/emuera-em/Emuera/Runtime/Script/Statements/Function/Creator.Method.cs
- [x] 3.2 Arithmetic: ABS, MAX, MIN, MOD, POW, ROUND, FLOOR, CEIL, INT, SQRT, SIN, COS, TAN, ASIN, ACOS, ATAN, LOG, LN, EXP, PI, E — file: references/emuera-em/Emuera/Runtime/Script/Statements/Function/Creator.Method.cs
- [x] 3.3 Bitwise: AND, OR, XOR, NOT, SHL, SHR, GETBIT, SETBIT, CLRBIT, BITCOUNT — file: references/emuera-em/Emuera/Runtime/Script/Statements/Function/Creator.Method.cs
- [x] 3.4 String: STRCOUNT, STRFIND, SUBSTRING, MID, LEFT, RIGHT, REPLACE, TOSTR, TOSTRHEX, TOSTRBIN, STRLENS, STRLENSU, UPPER, LOWER, PROPER, TRIM, LTRIM, RTRIM, ESCAPE, SPLIT, JOIN — file: references/emuera-em/Emuera/Runtime/Script/Statements/Function/Creator.Method.cs
- [x] 3.5 Random: RAND, RANDOMIZE — file: references/emuera-em/Emuera/Runtime/Script/Statements/Function/Creator.Method.cs
- [x] 3.6 Date/Time: GETTIME, GETTIME2, DATEFMT, TIMEFMT — file: references/emuera-em/Emuera/Runtime/Script/Statements/Function/Creator.Method.cs
- [x] 3.7 DataTable stubs: MAP_GET, MAP_SET, MAP_EXIST, MAP_KEYS, DT_GET, DT_SET, DT_ROWS, DT_COLS — file: references/emuera-em/Emuera/Runtime/Script/Statements/Function/Creator.Method.cs
- [x] 3.8 XML stubs: XML_GET, XML_SET, XML_EXIST — file: references/emuera-em/Emuera/Runtime/Script/Statements/Function/Creator.Method.cs
- [x] 3.9 Character/Party: CHARDATA, ITEMDATA, SKILLDATA, CHARANUM, CHARANUM2 — file: references/emuera-em/Emuera/Runtime/Script/Statements/Function/Creator.Method.cs
- [x] 3.10 System/Info: VERSION, EMUERA_VERSION, GAMEBASE_TITLE, GAMEBASE_AUTHOR, GAMEBASE_INFO, GAMEBASE_YEAR, GAMEBASE_URL, GAMEBASE_VERSIONNAME, GAMEBASE_GAMECODE, GAMEBASE_VERSION, GAMEBASE_ALLOWVERSION, GAMEBASE_DEFAULTCHARA, GAMEBASE_NOITEM, LINECOUNT, __LINE__, __FUNCTION__, __FILE__ — file: references/emuera-em/Emuera/Runtime/Script/Statements/Function/Creator.Method.cs
- [x] 3.11 Array ops: ARRAYSIZE, ARRAYCLEAR, ARRAYINSERT, ARRAYDELETE — file: references/emuera-em/Emuera/Runtime/Script/Statements/Function/Creator.Method.cs
- [x] 3.12 Argument validation: enforce arity and types per `FunctionArgType` (INT, STR, VAR, ARRAY, LABEL, FORM, EXPR, FUNCTION, CHARA, EVENT) — file: references/emuera-em/Emuera/Runtime/Script/Statements/FunctionArgType.cs
- [x] 3.13 Write unit tests for each handler group; verify emitted operands match expected opcode sequences — file: sample/ERB/TEST.ERB

## 4. Expression Compiler (vm/expression-compiler)

- [x] 4.1 Implement `ExpressionCompiler.compile(ast: ExprAst, targetCell: Int, builder: FunctionBuilder, resolver: VariableResolver, dispatcher: BuiltinFunctionDispatcher)` — file: references/emuera-em/Emuera/Runtime/Script/Statements/Expression/ExpressionParser.cs
- [x] 4.2 Compile `BinaryOp`: arithmetic, comparison, logical (short-circuit &&/||), concat, power — file: references/emuera-em/Emuera/Runtime/Script/Statements/Expression/ExpressionParser.cs
- [x] 4.3 Compile `UnaryOp`: negation, NOT — file: references/emuera-em/Emuera/Runtime/Script/Statements/Expression/ExpressionParser.cs
- [x] 4.4 Compile `Call`: user function + built-in via dispatcher; bind args to callee LOCAL_* cells — file: references/emuera-em/Emuera/Runtime/Script/Statements/Function/Creator.cs
- [x] 4.5 Compile `VarRef`: scalar variable → cell operand — file: references/emuera-em/Emuera/Runtime/Script/Statements/Variable/VariableParser.cs
- [x] 4.6 Compile `ArrayRef`: array variable + index expression → cell operand with index — file: references/emuera-em/Emuera/Runtime/Script/Statements/Variable/VariableParser.cs
- [x] 4.7 Compile `CharaVarRef`: character variable + optional character index → cell operand with chara index — file: references/emuera-em/Emuera/Runtime/Script/Statements/Variable/VariableParser.cs
- [x] 4.8 Compile `Literal`: integer/string → Const operand — file: references/emuera-em/Emuera/Runtime/Script/Statements/Expression/ExpressionParser.cs
- [x] 4.9 Compile `Paren`: recurse into inner expression — file: references/emuera-em/Emuera/Runtime/Script/Statements/Expression/ExpressionParser.cs
- [x] 4.10 Use `FunctionBuilder.newCell()` for temporaries; emit final `Assign` to targetCell — file: references/emuera-em/Emuera/Runtime/Script/Process.cs
- [x] 4.11 Write unit tests: compile sample expressions from TEST.ERB; verify instruction vector via round-trip decode — file: sample/ERB/TEST.ERB

## 5. Statement Compiler (vm/statement-compiler)

- [x] 5.1 Implement `StatementCompiler.compile(line: LogicalLine, builder: FunctionBuilder, resolver: VariableResolver, dispatcher: BuiltinFunctionDispatcher, exprCompiler: ExpressionCompiler)` — file: references/emuera-em/Emuera/Runtime/Script/Statements/ArgumentBuilder.cs
- [x] 5.2 SET / assignment: evaluate RHS via `exprCompiler`, emit `Assign` to LHS target — file: references/emuera-em/Emuera/Runtime/Script/Statements/Instraction.Child.cs
- [x] 5.3 IF/ELSE/ENDIF: generate else/endif labels; emit `If` (branch on false), `Jump` (skip else) — file: references/emuera-em/Emuera/Runtime/Script/Statements/Instraction.Child.cs
- [x] 5.4 FOR/NEXT: generate body/exit labels; cache end/step in cells; emit `For` + `Next` — file: references/emuera-em/Emuera/Runtime/Script/Statements/Instraction.Child.cs
- [x] 5.5 WHILE/WEND: generate cond/exit labels; emit `While` + `Jump` back to cond — file: references/emuera-em/Emuera/Runtime/Script/Statements/Instraction.Child.cs
- [x] 5.6 REPEAT/REND: same as FOR using COUNT as counter — file: references/emuera-em/Emuera/Runtime/Script/Statements/Instraction.Child.cs
- [x] 5.7 CALL: emit `Call` with returnTargetCell for return value capture — file: references/emuera-em/Emuera/Runtime/Script/Process.CalledFunction.cs
- [x] 5.8 RETURN: emit `Return` with optional value operand; caller receives via returnTargetCell — file: references/emuera-em/Emuera/Runtime/Script/Process.CalledFunction.cs
- [x] 5.9 TRY/CATCH/ENDCATCH: emit `Try` (push handler), `Catch` (handler entry, skipped on success) — file: references/emuera-em/Emuera/Runtime/Script/Statements/Instraction.Child.cs
- [x] 5.10 JUMP: emit `Jump` to label — file: references/emuera-em/Emuera/Runtime/Script/Statements/Instraction.Child.cs
- [x] 5.11 PRINT: emit `Print` with evaluated arg operands — file: references/emuera-em/Emuera/UI/Game/EmueraConsole.Print.cs
- [x] 5.12 PRINTBUTTON: emit `PrintButton` with label + value operands — file: references/emuera-em/Emuera/UI/Game/EmueraConsole.Print.cs
- [x] 5.13 HTML_PRINT: emit `HtmlPrint` with evaluated text operand — file: references/emuera-em/Emuera/UI/Game/HtmlManager.cs
- [x] 5.14 SAVEDATA: emit `SaveData` with fileName + value operands — file: references/emuera-em/Emuera/Runtime/Utils/EraBinaryDataWriter.cs
- [x] 5.15 LOADDATA: emit `LoadData` with fileName + target cell — file: references/emuera-em/Emuera/Runtime/Utils/EraBinaryDataReader.cs
- [x] 5.16 GETTIME: emit `GetTime` targeting timestamp cell — file: references/emuera-em/Emuera/Runtime/Script/Process.cs
- [x] 5.17 INPUT: emit `Input` with target + prompt — file: references/emuera-em/Emuera/Runtime/InputRequest.cs
- [x] 5.18 TINPUT: emit `TInput` with target + prompt + timeout — file: references/emuera-em/Emuera/Runtime/InputRequest.cs
- [x] 5.19 ONEINPUT: emit `OneInput` with target — file: references/emuera-em/Emuera/Runtime/InputRequest.cs
- [x] 5.20 MENUINPUT: emit `MenuInput` with target — file: references/emuera-em/Emuera/Runtime/InputRequest.cs
- [x] 5.21 NUMINPUT: emit `NumInput` with target + min + max — file: references/emuera-em/Emuera/Runtime/InputRequest.cs
- [x] 5.22 CHARA_ADD: emit `CharaAdd` with templateNo + target cell — file: references/emuera-em/Emuera/Runtime/Script/Process.cs
- [x] 5.23 CHARA_DEL: emit `CharaDel` with charaNo — file: references/emuera-em/Emuera/Runtime/Script/Process.cs
- [x] 5.24 QUIT: emit `Quit` (no operands) — file: references/emuera-em/Emuera/Runtime/Script/Process.cs
- [x] 5.25 Label handling: call `builder.markLabel(name)` at label positions; `labelRef` for forward jumps — file: references/emuera-em/Emuera/Runtime/Script/Process.cs
- [x] 5.26 Write unit tests: compile each statement type; verify instruction vector via round-trip decode — file: sample/ERB/TEST.ERB

## 6. Function Compiler Orchestration

- [x] 6.1 Implement `FunctionCompiler.compile(source: FunctionSource): CompiledFunction` — file: references/emuera-em/Emuera/Runtime/Script/Process.cs
  - **Note**: implemented as `ErbFunctionCompiler` (avoids clashing with the `FunctionCompiler` fun interface). `FunctionSource` now carries the retained body (`List<String>`), declared header parameters, and the in-body `#DIM`/`#DIMS` lines; the loader's FUNC-keyword `isFunction` heuristic was replaced by Emuera's every-`@`-line-is-a-function rule (`ErbLoader.cs:397`), and in-body `#DIM`/`#LOCALSIZE`/`#FUNCTION`-class directives are accepted and dropped from the body (their semantics are later work).
- [x] 6.2 Phase 1: Collect labels from function body (parser's LabelDictionary + statement labels) — file: references/emuera-em/Emuera/Runtime/Script/Data/LabelDictionary.cs
  - **Note**: goto labels are the `$NAME` lines inside the body; phase 1 scans them plus GOTO/JUMP targets so an undefined target is a compile-time `CompileException` (design decision 8). The loader's `LabelDictionary` indexes functions, not goto labels.
- [x] 6.3 Phase 2: Iterate logical lines; for each, dispatch to `StatementCompiler` — file: references/emuera-em/Emuera/Runtime/Script/Statements/ArgumentBuilder.cs
- [x] 6.4 Handle function parameters: bind CALL args to LOCAL_1, LOCAL_2... via `builder.newCell()` — file: references/emuera-em/Emuera/Runtime/Script/Process.CalledFunction.cs
  - **Note**: the wording is wrong on two counts. Emuera binds CALL args into the callee's per-function ARG/ARGS (or private) instances (`Process.State.cs` IntoFunction:491-500), not `LOCAL_1`-style cells — the VM now writes evaluated args into the callee's scoped store (`VariableRef(ARG/ARGS, scope=callee)`), and the vestigial cells machinery (`newFrame` arg copy, `CallFrame.cellIndexForVariable`) is removed. Also, extras beyond the declared header bind positionally to `ARG:i`/`ARGS:i` by runtime type, whereas Emuera's `ConvertArg` errors `TooManyFuncArgs` — lazy per-function compilation cannot arity-check the callee at the call site, and the lenient superset keeps under-declared games working. Declared extras follow Emuera: header defaults apply, string-into-ARG is a strict error.
- [x] 6.5 Build `OperandPool` and `labels` map; encode via `Codec` → `CompiledFunction` — file: references/emuera-em/Emuera/Runtime/Script/Process.cs
  - **Note**: pool/labels/Codec encoding happens inside `FunctionBuilder.build()`; the compiler adds only the undefined-GOTO-target validation.
- [x] 6.6 Wire `FunctionCache.compiler = realCompiler` in `Vm` constructor — file: src/main/kotlin/erajvm/vm/FunctionCache.kt
  - **Note**: `Vm` takes a `FunctionTable`, not a compiler — the wiring is `LazyFunctionTable(result.functions, FunctionCache(ErbFunctionCompiler(store)))` assembled by the caller (tests today; a game-assembly path arrives with section 7 / game flow). `FunctionCache` also gained the compile-failure marking its KDoc promised: a `CompileException` is stored per hash and rethrown as catchable `FunctionCompileException` on later lookups, which the VM routes to TRY/CATCH.
- [x] 6.7 Write integration test: compile a simple function (SET A, 1; PRINT A; RETURN); execute via Vm; verify output — file: sample/ERB/TEST.ERB
  - **Note**: `FunctionCompilerIntegrationTest` runs the full chain — temp ERB → `ErbLoader.load` → `LazyFunctionTable` → lazy compile → `Vm` execution — covering SET/PRINT/RETURN, CALL with header params (`@ADDTWO, ARG, ARG:1` → RESULT 7), `@SQUARE(P_X)` `#DIM` privates, TRY/CATCH around a missing callee, and broken-function compile failures.

## 7. Integration Testing & Validation

- [ ] 7.1 Run `sample/ERB/TEST.ERB` — verify all `CALL CHECK`/`CALL CHECKS` print `OK` — file: sample/ERB/TEST.ERB
- [ ] 7.2 Run `compat/ERB/SYSTEM.ERB` — verify `=== A checks; B passed, C failed ===` shows 0 failed — file: compat/ERB/SYSTEM.ERB
- [ ] 7.3 Test full game flow: TITLE → SHOP → TRAIN → STATUS → SAVE → LOAD → TITLE — file: references/emuera-em/Emuera/Runtime/Script/Process.SystemProc.cs
- [ ] 7.4 Test save/load menu with multiple slots — file: references/emuera-em/Emuera/Runtime/Script/Process.SystemProc.cs
- [ ] 7.5 Test quick save/load (F5/F9) — file: references/emuera-em/Emuera/Runtime/Script/Process.SystemProc.cs
- [ ] 7.6 Test state-specific variable behavior — file: references/emuera-em/Emuera/Runtime/Script/Statements/Variable/VariableData.cs

## Workflow follow-up

- Archive the change after all tasks complete and tests pass.
- Verify the archived result.