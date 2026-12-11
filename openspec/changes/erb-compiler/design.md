# Design

## Context

EraJVM has:
- **parser-loader**: Produces `FunctionSource(name, hash)` + `LabelDictionary` from ERB files. The parser generates `ExprAst` (expression AST) and logical lines with parsed arguments per `CommandTable`.
- **core-vm-interpreter**: `Vm.execute` runs `CompiledFunction` (flat `IntArray` instructions + `OperandPool` + `labels`). `FunctionCache` lazily compiles on first call via a `FunctionCompiler` fun interface — currently a stub. `FunctionBuilder` + `Codec` already exist to construct instruction vectors.

**Gap**: No compiler exists to turn `FunctionSource` → `CompiledFunction`. This change builds that compiler.

## Goals / Non-Goals

**Goals:**
- Implement `FunctionCompiler` that compiles `ExprAst` + statement logical lines → `CompiledFunction`
- Wire `FunctionCache.compiler` so lazy compilation works end-to-end
- Support all opcodes in `Instruction.kt` (ASSIGN, CALL, JUMP, IF, FOR, NEXT, WHILE, RETURN, TRY, CATCH, PRINT, PRINTBUTTON, HTML_PRINT, SAVEDATA, LOADDATA, GETTIME, QUIT, CHARA_ADD, CHARA_DEL, INPUT, TINPUT, ONEINPUT, MENUINPUT, NUMINPUT)
- Resolve all variable kinds via `VariableCode` (scalar, 1D/2D/3D arrays, strings, character data, globals, locals, args, `#DIM` user arrays, CALC vars)
- Dispatch ~200 built-in expression functions per `BuiltInFunctionCode.cs` / emuera-tty's `Vm.builtin_fn`
- Preserve Emuera semantics: left-to-right arg evaluation, short-circuit `&&`/`||`, exclusive FOR end, zero-step FOR never enters, `RETURN` without value = 0, `QUIT` stops execution

**Non-Goals:**
- DataTable (`MAP_*`, `DT_*`) and XML (`XML_*`) runtime — emit stub calls; real impl is separate change
- Full CSV name table integration for `CHARDATA`/`ITEMDATA` — resolver recognizes names; dispatch stubs calls
- Optimization passes (dead code elimination, constant folding) — correct first, fast later
- Debug info / source maps — not needed for MVP

## Decisions

### 1. Compiler Architecture: Two-phase within one compiler

**Decision**: Single `FunctionCompiler` implementation that does:
- Phase 1: Collect all labels from the function body (via `LabelDictionary` for function-scoped labels, plus statement-level labels from parser)
- Phase 2: Emit instructions in one pass using `FunctionBuilder`, resolving forward references via label map

**Rationale**: Emuera's compiler is single-pass with forward-reference fixups. Our `FunctionBuilder.markLabel` + `labelRef` + `Codec` already supports this pattern. Two phases keep it simple: first walk collects label→offset, second emits.

**Alternative considered**: Multi-pass with intermediate representation. Rejected — adds complexity; the flat instruction vector is the IR.

### 2. Variable Resolution: Central `VariableResolver` class

**Decision**: Extract variable name → `VariableCode` + operand(s) logic into `VariableResolver` (used by both expression and statement compiler). It holds a reference to `VariableStore` (for `#DIM` array IDs) and `CsvNameTables` (for CSV function recognition).

**Rationale**: Variable resolution is complex (scopes, character indices, array dimensions, prefixes). Centralizing avoids duplication and matches Emuera's `VariableParser.cs` as a single authority.

**Alternative considered**: Inline resolution in expression compiler. Rejected — statement compiler also needs it for LHS targets, `PRINT` args, etc.

### 3. Built-in Function Dispatch: Table-driven with handler objects

**Decision**: `BuiltinFunctionDispatcher` holds a `Map<FunctionCode, BuiltinHandler>` where `BuiltinHandler` is a fun interface:
```kotlin
fun interface BuiltinHandler {
    fun compile(call: FunctionCall, builder: FunctionBuilder, resolver: VariableResolver): CompileResult
}
```
Each handler emits the specific opcode sequence for that function. Unknown functions → compile error.

**Rationale**: ~200 functions; table-driven is maintainable. Handler objects encapsulate per-function quirks (arg count, side effects, return type). Matches emuera-tty's `Vm.builtin_fn` pattern.

**Alternative considered**: Giant `when` expression. Rejected — unmaintainable at 200+ cases.

### 4. Expression Compilation: Pratt parser already done; compiler walks `ExprAst`

**Decision**: The parser already produces `ExprAst` (BinaryOp, UnaryOp, Call, VarRef, ArrayRef, CharaVarRef, Literal, Paren). The expression compiler recursively walks this tree, using `FunctionBuilder.newCell()` for temporaries, emitting `Assign` for the final result into the target cell.

**Rationale**: Reuses parser's precedence handling. `ExprAst` is the semantic IR; compiling it directly avoids re-implementing precedence.

### 5. Statement Compilation: One logical line → instruction sequence

**Decision**: The parser-loader produces logical lines with command name + parsed `Argument` list (per `CommandTable` arg types). The statement compiler matches command → handler, which emits the opcode sequence using evaluated argument operands.

**Rationale**: Mirrors Emuera's `ArgumentBuilder` → `*_Instruction` pattern. Each command's arg types (INT, STR, VAR, ARRAY, LABEL, FORM, EXPR, FUNCTION, CHARA, EVENT) dictate how the compiler evaluates each argument.

### 6. Label Handling: Function-scoped + parser-provided

**Decision**: Labels come from two sources:
- Parser's `LabelDictionary`: function-entry labels (`@FUNCNAME`) and goto labels (`@LABEL`) within the function
- Statement compiler: emits `markLabel` at each logical line that is a label target

Forward jumps use `builder.labelRef(name)` which creates a `LabelRef` operand; `Codec` resolves at decode time via `CompiledFunction.labels`.

### 7. Control Flow: Explicit label management

**Decision**: Each control-flow construct gets unique generated labels:
- `IF`: `elseLabel`, `endifLabel`
- `FOR`: `bodyLabel`, `exitLabel`, cache cells for end/step
- `WHILE`: `condLabel`, `exitLabel`
- `REPEAT`: same as FOR with `COUNT` as counter
- `TRY`: `catchLabel`, `endLabel`

Labels are generated via `FunctionBuilder.newLabel("if_else_1")` to avoid collisions.

### 8. Error Handling: Compile-time vs runtime

**Decision**: 
- Compile-time errors: unknown variable, arity mismatch, type mismatch, unknown function, undefined label → `CompileException` (caught by `FunctionCache`, function marked failed)
- Runtime errors: division by zero, index out of bounds, missing function at CALL → `VmException` / `FunctionNotFoundException` (caught by TRY/CATCH)

**Rationale**: Matches Emuera — syntax/semantic errors at compile time; missing function at CALL time is catchable.

## Risks / Trade-offs

| Risk | Mitigation |
|------|------------|
| **Function table size (~200 handlers)** — easy to miss one | Start with core arithmetic/string/logic; add rest incrementally. Test via `TEST.ERB` CHECKs. |
| **Variable resolution complexity** — many edge cases | Port Emuera's `VariableParser.cs` logic directly; test each variable kind in isolation. |
| **Label collision in nested functions** | Labels are function-scoped (each `CompiledFunction` has its own `labels` map). Generated labels include function name prefix. |
| **Performance of naive compilation** | Acceptable for MVP. `FunctionCache` caches compiled vectors. Optimization passes later. |
| **Built-in function semantic differences vs Emuera** | Cross-check every handler against `Creator.Method.cs` and emuera-tty's `Vm.builtin_fn`. Use `TEST.ERB` as regression suite. |
| **CALL to undefined function** — must be catchable | `Instruction.Call` emits runtime lookup via `FunctionTable`; missing throws `FunctionNotFoundException` which TRY/CATCH catches. Verified in `Vm.executeWithCells`. |
| **RETURN value propagation to caller's expression stack** | Already implemented in `Vm` (task 4.4). Compiler must emit `Call` with correct `returnTargetCell`. |

## Migration Plan

1. Implement `VariableResolver` (standalone, testable)
2. Implement `BuiltinFunctionDispatcher` with core handlers (arithmetic, comparison, logic, string basics)
3. Implement `ExpressionCompiler` walking `ExprAst`
4. Implement `StatementCompiler` dispatching commands
5. Implement `FunctionCompiler` orchestrating both, using `FunctionBuilder` + `Codec`
6. Wire `FunctionCache.compiler = realCompiler` in `Vm` construction
7. Run `sample/ERB/TEST.ERB` — iterate until all `OK` pass
8. Add remaining built-in handlers incrementally

Rollback: `FunctionCache.compiler` reverts to stub; no other code depends on compiler internals.

## Open Questions

1. **FORM string compilation** — parser produces `FormString` AST. Does it compile to string concatenation at runtime, or inline? Emuera evaluates FORM at print time. For MVP: emit as string concatenation in `PRINT`/`HTML_PRINT` args.

2. **Character template loading for `CHARA_ADD`** — currently `VariableEvaluator.addChara` creates blank. Real impl needs `ConstantData` + CSVs. Compiler just emits `CharaAdd` opcode; runtime handles template. Deferred.

3. **`#DIM` array ID assignment** — parser-loader assigns creation-order IDs. Compiler resolves name → ID via `VariableStore.arrays`. Confirmed working in `VariableStore.declareArray`.

4. **Short-circuit `&&`/`||`** — Emuera short-circuits. Compiler must emit `If` branches for `&&`/`||` rather than calling a function. Handled in `ExpressionCompiler` for `BinaryOp` with `AND`/`OR` operators.