# Tasks

## 1. Project Setup & Scaffolding

- [x] 1.1 Create `erajvm.vm` package structure (`src/main/kotlin/erajvm/vm/`) and verify Gradle builds — file: references/emuera-em/Emuera/Runtime/Script/Statements/Instruction.cs
- [x] 1.2 Add Kotlin stdlib dependencies (no external deps for core VM) and verify compile — file: build.gradle.kts (project setup)

## 2. Instruction Execution (vm/instruction-execution)

- [x] 2.1 Define sealed class `Instruction` hierarchy with all opcodes (ASSIGN, CALL, JUMP, IF, FOR, WHILE, RETURN, TRY, CATCH, PRINT, PRINTBUTTON, HTML_PRINT, SAVEDATA, LOADDATA, GETTIME, QUIT, CHARA_ADD, CHARA_DEL) — reference `Script/Statements/Instraction.Child.cs` — file: references/emuera-em/Emuera/Runtime/Script/Statements/Instraction.Child.cs
- [x] 2.2 Implement `CompiledFunction` data class: `name`, `instructions: IntArray`, `operands: OperandPool`, `labels: Map<String, Int>` — file: references/emuera-tty/src/vm/mod.rs
- [x] 2.3 Implement `FunctionCache` with lazy compilation: `getOrCompile(name: String, source: FunctionSource): CompiledFunction` — file: references/emuera-em/Emuera/Runtime/Script/Process.cs
- [x] 2.4 Implement `VM.execute(function: CompiledFunction, args: Array<Any>): Any` with instruction pointer loop and opcode dispatch — file: references/emuera-tty/src/vm/mod.rs
- [x] 2.5 Implement ASSIGN opcode: evaluate expression operand, store to variable target — file: references/emuera-em/Emuera/Runtime/Script/Statements/Instraction.Child.cs
- [x] 2.6 Implement CALL opcode: push CallFrame, bind args, jump to callee entry — file: references/emuera-em/Emuera/Runtime/Script/Process.CalledFunction.cs
- [x] 2.7 Implement JUMP opcode: set IP to label target — file: references/emuera-em/Emuera/Runtime/Script/Process.cs
- [x] 2.8 Implement IF opcode: evaluate condition, branch to else/endif target — file: references/emuera-em/Emuera/Runtime/Script/Process.cs
- [x] 2.9 Implement FOR/WHILE opcodes: loop control with counter/condition — file: references/emuera-em/Emuera/Runtime/Script/Process.cs
- [x] 2.10 Implement RETURN opcode: pop frame, return value to caller — file: references/emuera-em/Emuera/Runtime/Script/Process.CalledFunction.cs
- [x] 2.11 Implement TRY/CATCH opcodes: push handler, on error jump to catch block — file: references/emuera-em/Emuera/Runtime/Script/Process.cs
- [x] 2.12 Implement PRINT/PRINTBUTTON/HTML_PRINT opcodes: delegate to console frontend (stub for now) — file: references/emuera-em/Emuera/UI/Game/EmueraConsole.Print.cs
- [x] 2.13 Implement SAVEDATA/LOADDATA opcodes: delegate to save format (stub for now) — file: references/emuera-em/Emuera/Runtime/Utils/EraBinaryDataWriter.cs
- [x] 2.14 Implement GETTIME opcode: return current timestamp — file: references/emuera-em/Emuera/Runtime/Script/Process.cs
- [x] 2.15 Implement QUIT opcode: signal termination to system proc — file: references/emuera-em/Emuera/Runtime/Script/Process.cs
- [x] 2.16 Implement CHARA_ADD/CHARA_DEL opcodes: delegate to variable system — file: references/emuera-em/Emuera/Runtime/Script/Process.cs
- [ ] 2.17 Write unit tests for each opcode using `sample/ERB/TEST.ERB` CHECK calls; verify all `OK <name>` pass — file: sample/ERB/TEST.ERB

## 3. Variable System (vm/variable-system)

- [x] 3.1 Define `VariableCode` enum matching `Script/Statements/Variable/VariableCode.cs` (all built-in codes with correct indices) — file: references/emuera-em/Emuera/Runtime/Script/Statements/Variable/VariableCode.cs
- [x] 3.2 Define `CharacterData` data class matching `Script/Statements/Variable/CharacterData.cs` fields — file: references/emuera-em/Emuera/Runtime/Script/Statements/Variable/CharacterData.cs
- [x] 3.3 Implement `VariableStore`: `builtins: IntArray`, `characters: Map<String, CharacterVariables>`, `globals: IntArray`, `arrays: Map<Int, ArrayVariable>` — file: references/emuera-em/Emuera/Runtime/Script/Statements/Variable/VariableData.cs
- [x] 3.4 Implement `CharacterVariables` with per-character variable arrays (int/string) — file: references/emuera-em/Emuera/Runtime/Script/Statements/Variable/CharacterData.cs
- [x] 3.5 Implement `ArrayVariable` with dimensions + flat storage; bounds-checked get/set — file: references/emuera-em/Emuera/Runtime/Script/Data/UserDefinedVariable.cs
- [x] 3.6 Implement variable resolution: `resolve(name: String): VariableRef` handling BASE:, GBL_, LOCAL_, array syntax — file: references/emuera-em/Emuera/Runtime/Script/Statements/Variable/VariableParser.cs
- [x] 3.7 Implement `VariableEvaluator` operations: arithmetic, string concat, comparison, character ops (ADDCHARA, DELCHARA, COPYCHARA), array ops (ARRAYSIZE, ARRAYCLEAR) — reference `Script/Statements/Variable/VariableEvaluator.cs` — file: references/emuera-em/Emuera/Runtime/Script/Statements/Variable/VariableEvaluator.cs
- [x] 3.8 Load VariableSize/GAMEBASE from CSV at startup; assert indices match Emuera — file: references/emuera-em/Emuera/Runtime/Script/Data/GameBase.cs
- [ ] 3.9 Write unit tests for variable read/write, character ops, array ops; verify via `TEST.ERB` CALL CHECK — file: sample/ERB/TEST.ERB — unit-test half done: the existing tests were audited against `specs/vm/variable-system/spec.md` and extended for the real gaps (arithmetic edge cases, ADDCHARA/DELCHARA/COPYCHARA, arraySize/arrayClear variants, bounds-check failures on 1D/2D/3D, character and `#DIM` access); the `TEST.ERB` CALL CHECK half is parser-blocked and recorded in TEMPORARY_DIFFERENCES (as 2.17)

## 4. Function Calls & Event Functions (vm/function-calls)

- [x] 4.1 Define `CallFrame` data class: `function`, `ip`, `localVars`, `returnTarget`, `args` — file: references/emuera-em/Emuera/Runtime/Script/Process.CalledFunction.cs
- [x] 4.2 Implement call stack as `ArrayDeque<CallFrame>` in `VM` — file: references/emuera-tty/src/vm/mod.rs
- [x] 4.3 Implement argument binding: map CALL args to callee parameter variables (LOCAL_*) — file: references/emuera-em/Emuera/Runtime/Script/Process.CalledFunction.cs
- [x] 4.4 Implement RETURN value propagation to caller's expression stack — file: references/emuera-em/Emuera/Runtime/Script/Process.CalledFunction.cs
- [x] 4.5 Implement `EventScheduler` with priority queue: #PRI priority 0, Normal 100, #LATER after current, #SINGLE dedup by (functionName, triggerId), #ONLY cancel same-name non-#ONLY — file: references/emuera-em/Emuera/Runtime/Script/Process.cs
- [x] 4.6 Integrate EventScheduler with VM: trigger event functions from system proc — file: references/emuera-em/Emuera/Runtime/Script/Process.SystemProc.cs
- [x] 4.7 Enforce max call stack depth (configurable, default 1000); raise StackOverflow error — file: references/emuera-em/Emuera/Runtime/Script/Process.cs
- [x] 4.8 Write tests for nested CALLs, RETURN values, TRY/CATCH, event function attributes; verify via `TEST.ERB` — file: sample/ERB/TEST.ERB

## 5. RNG (vm/rng)

- [x] 5.1 Port `SFMT` class from `Runtime/Utils/SFMT.cs` (624-element state, tempering, nextInt/nextDouble/nextBytes) — file: references/emuera-em/Emuera/Runtime/Utils/SFMT.cs
- [x] 5.2 Implement `MTRandom` wrapper with `NextInt()`, `NextInt(max)`, `NextDouble()`, `NextBytes()` — file: references/emuera-em/Emuera/Runtime/Utils/SFMT.cs
- [x] 5.3 Add `saveState(): ByteArray` and `loadState(bytes: ByteArray)` for save format — file: references/emuera-tty/src/vm/erasav.rs
- [x] 5.4 Write property tests: same seed → identical first 10000 outputs vs Emuera reference vectors — file: references/emuera-em/Emuera/Runtime/Utils/SFMT.cs
- [x] 5.5 Write save/restore test: serialize state mid-sequence, deserialize, verify continuity — file: references/emuera-tty/src/vm/erasav.rs

## 6. Regex Cache (vm/regex-cache)

- [x] 6.1 Implement `RegexCache` with `LinkedHashMap<String, Pattern>` (LRU, max 1000) — file: references/emuera-em/Emuera/Runtime/Utils/RegexFactory.cs
- [x] 6.2 Implement `getPattern(pattern: String, options: RegexOptions): Pattern` — file: references/emuera-em/Emuera/Runtime/Utils/RegexFactory.cs
- [x] 6.3 Implement `RegexEscape/Unescape` matching .NET behavior — file: references/emuera-em/Emuera/Runtime/Utils/RegexFactory.cs
- [x] 6.4 Write compat tests for every regex pattern used in `sample/` and `compat/`; document any .NET vs Java discrepancies — file: references/emuera-em/Emuera/Runtime/Utils/RegexFactory.cs

## 7. Save Format (vm/save-format)

- [x] 7.1 Implement `EraBinaryWriter`: Header magic "ERASAV", version, timestamp; Section order per `vm/erasav.rs`: variables → characters → globals → arrays → RNG → call stack → event queue → resources; Little-endian, UTF-8 length-prefixed strings — file: references/emuera-em/Emuera/Runtime/Utils/EraBinaryDataWriter.cs
- [x] 7.2 Implement `EraBinaryReader` with validation and version negotiation — file: references/emuera-em/Emuera/Runtime/Utils/EraBinaryDataReader.cs
- [x] 7.3 Implement `EraTextWriter`/`EraTextReader` for text save format (key=value lines) — file: references/emuera-em/Emuera/Runtime/Utils/EraDataStream.cs
- [x] 7.4 Integrate with VM: SAVEDATA/LOADDATA opcodes, SAVEGAME/LOADGAME system proc — file: references/emuera-em/Emuera/Runtime/Script/Process.cs
- [x] 7.5 Round-trip test: Emuera save → EraJVM load → EraJVM save → Emuera load; compare byte-for-byte — file: references/emuera-tty/src/vm/erasav.rs (byte-identical against the Emuera-written `sample/save00.sav`, so Emuera reloads the same bytes; residual gaps recorded in `TEMPORARY_DIFFERENCES.md`)
- [x] 7.6 Test multiple save slots (SAVE0, SAVE1, ...) with metadata — file: references/emuera-em/Emuera/Script/Process.SystemProc.cs

## 8. Integration & Compatibility Testing

- [ ] 8.1 Run `sample/ERB/TEST.ERB` — verify all `CALL CHECK`/`CALL CHECKS` print `OK` — file: sample/ERB/TEST.ERB
- [ ] 8.2 Run `compat/ERB/SYSTEM.ERB` — verify `=== A checks; B passed, C failed ===` shows 0 failed — file: compat/ERB/SYSTEM.ERB
- [ ] 8.3 Verify save/load compatibility with Emuera.exe saves (manual test with reference saves) — file: references/emuera-em/Emuera/Runtime/Utils/EraBinaryDataReader.cs (EraJVM-written-save half folded into 7.5; the Emuera.exe-reload half needs .NET/Wine, so it stays open as deferred manual verification — recorded in `TEMPORARY_DIFFERENCES.md`)
- [ ] 8.4 Performance baseline: measure instruction throughput, memory usage vs Emuera — file: references/emuera-em/Emuera/Runtime/Script/Process.cs

## Workflow follow-up

- Archive the change after all tasks complete and tests pass.
- Verify the archived result.