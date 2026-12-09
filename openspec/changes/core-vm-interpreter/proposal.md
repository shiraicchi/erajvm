# Proposal

## Why

EraJVM needs a core VM/interpreter that faithfully executes eraBasic (ERB) scripts with byte-compatible saves to Emuera.EM. The interpreter must implement Emuera's instruction set, variable system, function call mechanics (CALL/JUMP/TRY/RETURN), and event functions (#PRI/#LATER/#SINGLE/#ONLY) to achieve parity with Emuera.NET1824+v22+EMv18+EEv56.

## What Changes

- Implement flat instruction vector execution model (mirroring emuera-tty's `vm/mod.rs` lazy per-function compilation)
- Port variable system: built-in variables (VariableCode), character data (CharacterData), arrays, variable evaluation (VariableEvaluator)
- Implement CALL/JUMP/TRY/RETURN with proper call stack and event function handling
- Port RNG (SFMT/MTRandom) for deterministic compatibility
- Implement regex pattern cache (RegexFactory equivalent)
- Port binary save format reader/writer (EraBinaryDataReader/Writer)

## Capabilities

### New Capabilities

- `vm/instruction-execution`: Flat instruction vector execution, opcode dispatch, per-function compilation caching
- `vm/variable-system`: Built-in variables, character variables, arrays, variable reads/writes, character operations, array operations
- `vm/function-calls`: CALL/JUMP/TRY/RETURN mechanics, call stack, event functions (#PRI/#LATER/#SINGLE/#ONLY), called function state
- `vm/rng`: SFMT-compatible RNG (MTRandom) for deterministic parity with Emuera
- `vm/regex-cache`: Compiled regex pattern caching for performance and compatibility
- `vm/save-format`: Binary save format reader/writer (EraBinaryDataReader/Writer), save/load game state serialization

### Modified Capabilities

None (greenfield implementation)

## Impact

- New Kotlin module: `erajvm.vm` (mirrors `references/emuera-em/Emuera/Runtime/Script/` and `references/emuera-tty/src/vm/`)
- Dependencies: Kotlin stdlib, no external deps for core VM
- Test via: `sample/ERB/TEST.ERB` (CALL CHECK/CHECKS), `compat/ERB/SYSTEM.ERB` (500+ checks)
- Reference sources:
  - Emuera.EM: `Script/Process.cs`, `Script/Process.CalledFunction.cs`, `Script/Statements/Variable/VariableEvaluator.cs`, `Script/Statements/Instruction.cs`, `Runtime/Utils/SFMT.cs`, `Runtime/Utils/RegexFactory.cs`, `Runtime/Utils/EraBinaryDataReader.cs`, `Runtime/Utils/EraBinaryDataWriter.cs`
  - emuera-tty: `vm/mod.rs`, `vm/builtins.rs`, `vm/vars.rs`, `vm/save.rs`, `vm/erasav.rs`, `vm/system.rs`