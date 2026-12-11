# Proposal

## Why

EraJVM has a complete parser (`parser-loader` change) that produces `FunctionSource` (function name + hash) and a complete VM executor (`core-vm-interpreter` change) that runs `CompiledFunction` instruction vectors — but **no compiler exists to bridge them**. The `FunctionCache.compiler` is a stub, so `sample/ERB/TEST.ERB` and `compat/ERB/SYSTEM.ERB` cannot execute. This is the single blocker for all integration testing across every change (console-frontend §8, resources §7, game-flow §8, parser-loader §9, core-vm-interpreter §8).

## What Changes

- **New capability**: `vm/expression-compiler` — compiles eraBasic expression AST (`ExprAst`) and statements into the flat `IntArray` instruction vector that `Vm.execute` consumes
- **New capability**: `vm/statement-compiler` — compiles control-flow statements (IF/ELSE/ENDIF, FOR/NEXT, WHILE/WEND, REPEAT/REND, CALL/RETURN, TRY/CATCH/ENDCATCH, JUMP, PRINT/PRINTBUTTON/HTML_PRINT, SAVEDATA/LOADDATA, GETTIME, INPUT/TINPUT/ONEINPUT/MENUINPUT/NUMINPUT, CHARA_ADD/CHARA_DEL, QUIT) into opcodes
- **New capability**: `vm/variable-resolver` — resolves variable names (scalar, array, character, global, local) to `VariableCode` indices and storage groups
- **New capability**: `vm/builtin-function-dispatch` — maps Emuera's built-in function codes (`BuiltInFunctionCode.cs`) to compiler emission logic (arithmetic, string, comparison, bitwise, RAND, GETBIT, MAP_*, DT_*, XML_*, etc.)
- **Integration**: Wire `FunctionCache.compiler` to the new compiler so lazy compilation works end-to-end

## Capabilities

### New Capabilities

- `vm/expression-compiler`: Compiles `ExprAst` (binary/unary ops, calls, variable refs, array refs, character var refs, literals, parens) → `Instruction` records using `FunctionBuilder`
- `vm/statement-compiler`: Compiles parsed logical lines (statements with arguments) → `Instruction` records; handles all control-flow and VM opcodes
- `vm/variable-resolver`: Resolves variable names to `VariableCode` (index + flags) for both built-in and `#DIM` user arrays; mirrors Emuera's `VariableParser.cs`
- `vm/builtin-function-dispatch`: Implements emission logic for ~200 built-in expression functions per `Creator.Method.cs` / emuera-tty's `Vm.builtin_fn`

### Modified Capabilities

- `core-vm-interpreter/vm/instruction-execution`: The `FunctionCache.compiler` stub becomes a real compiler; no requirement changes (the existing `CompiledFunction` contract is exactly what the compiler produces)

## Impact

**Code affected:**
- New: `src/main/kotlin/erajvm/vm/compiler/` (compiler package)
- Modified: `src/main/kotlin/erajvm/vm/FunctionCache.kt` (wire real compiler)
- Depends on: `parser/expression/ExprAst.kt`, `vm/Instruction.kt`, `vm/FunctionBuilder.kt`, `vm/Codec.kt`, `vm/VariableCode.kt`, `vm/VariableStore.kt`, `parser/arguments/CommandTable.kt`

**Dependencies:** No new external deps. Uses existing Kotlin stdlib, parser AST, VM instruction model.

**Testing:** Unlocks `sample/ERB/TEST.ERB` and `compat/ERB/SYSTEM.ERB` execution — the ultimate validation.