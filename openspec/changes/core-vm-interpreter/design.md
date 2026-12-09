# Design

## Context

Greenfield implementation of EraJVM core VM. No existing Kotlin VM code. References:
- Emuera.EM C#: `Script/Process.cs`, `Script/Process.CalledFunction.cs`, `Script/Statements/Instruction.cs`, `Script/Statements/Variable/VariableEvaluator.cs`, `Runtime/Utils/SFMT.cs`, `Runtime/Utils/RegexFactory.cs`, `Runtime/Utils/EraBinaryDataReader.cs`, `Runtime/Utils/EraBinaryDataWriter.cs`
- emuera-tty Rust: `vm/mod.rs`, `vm/builtins.rs`, `vm/vars.rs`, `vm/save.rs`, `vm/erasav.rs`, `vm/system.rs`

Target: Emuera.NET1824+v22+EMv18+EEv56 parity with byte-compatible saves.

## Goals / Non-Goals

**Goals:**
- Flat instruction vector execution with lazy per-function compilation
- Full variable system (built-in, character, global, local, arrays)
- CALL/JUMP/TRY/RETURN with call stack and event functions
- SFMT RNG with save/restore
- Regex pattern cache
- Binary/text save format reader/writer
- All testable via `sample/TEST.ERB` and `compat/SYSTEM.ERB`

**Non-Goals:**
- libGDX frontend integration (separate change)
- ERB/ERH parsing/loading (separate change: parser-loader)
- Config/system settings (separate change: config-system)
- HTML_PRINT rendering (separate change: console-frontend)
- Sound/graphics resource loading (separate change: resources)
- Anchor translation features (out of scope per CLAUDE.md)

## Decisions

### 1. Package structure: `erajvm.vm`
**Rationale**: Mirrors Emuera's `Script/` namespace and emuera-tty's `vm/` module. Keeps VM isolated from frontend.
**Alternative**: `erajvm.core` - rejected; "vm" is domain term used in both references.

### 2. Instruction representation: sealed class hierarchy + flat IntArray
**Rationale**: 
- Sealed classes (`Instruction.Assign`, `Instruction.Call`, etc.) for type-safe pattern matching in executor
- Each function compiles to `IntArray` of packed opcodes + operand indices (like emuera-tty's `Instr` vectors)
- Operand pool (constants, variable indices, label indices) stored separately per function
**Alternative**: Enum with data - rejected; Kotlin sealed classes allow extensible operands per opcode.

### 3. Compilation: lazy, per-function, cached in `FunctionCache`
**Rationale**: Matches emuera-tty's `vm/mod.rs` lazy compilation. Compile on first CALL; cache keyed by function name + source hash.
**Alternative**: Ahead-of-time full compilation - rejected; Emuera loads ERB incrementally, supports dynamic code.

### 4. Variable storage: `VariableStore` with typed slots
**Rationale**: 
- Built-ins: `IntArray` indexed by `VariableCode` (fixed size from CSV)
- Characters: `Map<String, CharacterVariables>` where `CharacterVariables` holds `IntArray`/`StringArray` per `CharacterData` fields
- Globals: `IntArray`/`StringArray` indexed by global ID (from GAMEBASE CSV)
- Locals: `CallFrame.localVars` array per frame
- Arrays: `ArrayVariable` objects with dimensions + flat storage
**Alternative**: Unified `Map<String, Any>` - rejected; performance and save-order fidelity require structured layout.

### 5. Call frame: data class `CallFrame`
**Rationale**: Immutable-ish data class with `function: CompiledFunction`, `ip: Int`, `localVars: Array<Any>`, `returnTarget: Int?`, `args: Array<Any>`. Stack = `ArrayDeque<CallFrame>`.
**Alternative**: Linked list - rejected; ArrayDeque gives O(1) push/pop and random access for debugger.

### 6. Event functions: `EventScheduler` with priority queue
**Rationale**: 
- #PRI: priority 0 (highest)
- Normal: priority 100
- #LATER: enqueued to run after current event completes
- #SINGLE: deduplicated by (functionName, triggerId)
- #ONLY: cancels same-name non-#ONLY in queue
Matches `vm/system.rs` event handling.

### 7. RNG: `SFMT` class ported from C# `SFMT.cs`
**Rationale**: Direct port ensures bit-for-bit compatibility. 624-element state array + index. Methods: `nextInt()`, `nextInt(max)`, `nextDouble()`, `nextBytes()`.
**Alternative**: `java.util.Random` - rejected; different algorithm, breaks save compatibility.

### 8. Regex cache: `RegexCache` with LRU
**Rationale**: `Map<String, Pattern>` with `LinkedHashMap` for LRU eviction (max 1000 entries). Uses `java.util.regex.Pattern` with `Pattern.CASE_INSENSITIVE` etc. Emuera uses .NET Regex (ECMAScript-compatible); Java's is close but not identical. For exact parity, may need custom engine or thorough testing.
**Alternative**: `Pattern.compile()` on every use - rejected; performance.

### 9. Binary save: `EraBinaryWriter` / `EraBinaryReader`
**Rationale**: 
- Writer: `DataOutputStream`-like with Emuera's byte order (little-endian), string encoding (UTF-8 with length prefix), array serialization
- Reader: `DataInputStream`-like with validation
- Follow `vm/erasav.rs` section order exactly: header → variables → characters → globals → arrays → RNG → call stack → event queue → resources
**Alternative**: Kotlin serialization - rejected; must match Emuera's exact byte layout.

### 10. Text save: `EraTextWriter` / `EraTextReader`
**Rationale**: Line-based `key=value` format per `EraDataStream.cs` and `vm/textsav.rs`. Human-readable, backward compatible.

## Risks / Trade-offs

| Risk | Mitigation |
|------|------------|
| Java regex ≠ .NET regex | Write compat tests for every regex used in sample/compat; if mismatch found, implement minimal custom engine for divergent patterns |
| SFMT port bugs | Validate first 10000 outputs against Emuera.EM reference vectors; add property-based tests |
| Save format byte-order bugs | Round-trip test: Emuera save → EraJVM load → EraJVM save → Emuera load; compare byte-for-byte |
| Instruction set completeness | Map every opcode from `BuiltInFunctionCode.cs` and `vm/builtins.rs`; track coverage in tasks |
| Variable index drift vs CSV | Load VariableSize/GAMEBASE at startup; assert indices match Emuera's `ConstantData.cs` |
| Event function edge cases | Port emuera-tty's event tests; add scenarios for #PRI/#LATER/#SINGLE/#ONLY combinations |
| Memory: instruction cache growth | Limit cache size; evict LRU on ERB reload; monitor in `sample` long runs |