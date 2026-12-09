# Spec Delta

## Purpose

Provides SFMT-compatible RNG (MTRandom) for deterministic random number generation matching Emuera.EM's `Runtime/Utils/SFMT.cs` and emuera-tty's `vm/mod.rs` SFMT implementation, ensuring save compatibility and reproducible gameplay.

## ADDED Requirements

### Requirement: SFMT algorithm compatibility
The VM SHALL implement the SIMD-oriented Fast Mersenne Twister (SFMT) algorithm with identical state transition and output as Emuera.EM's `SFMT.cs` (period 2^19937-1), producing bit-for-bit identical sequences for same seed.

#### Scenario: Same seed produces identical sequence
- **WHEN** RNG initialized with seed 12345
- **THEN** first 1000 outputs match Emuera.EM exactly

#### Scenario: State save/restore preserves sequence
- **WHEN** RNG state saved mid-sequence and restored
- **THEN** subsequent outputs continue identically from save point

### Requirement: MTRandom API parity
The VM SHALL expose MTRandom-compatible methods: `NextInt()`, `NextInt(max)`, `NextDouble()`, `NextBytes(byte[])`, matching `Script/Statements/Variable/VariableEvaluator.cs` usage and `vm/mod.rs` RNG access.

#### Scenario: NextInt() returns 32-bit signed integer
- **WHEN** NextInt() called
- **THEN** returns int in [-2^31, 2^31-1] matching Emuera

#### Scenario: NextInt(max) returns bounded integer
- **WHEN** NextInt(100) called
- **THEN** returns int in [0, 99] with uniform distribution

#### Scenario: NextDouble() returns [0,1) double
- **WHEN** NextDouble() called
- **THEN** returns double in [0.0, 1.0) matching Emuera precision

#### Scenario: NextBytes fills array
- **WHEN** NextBytes(byte[16]) called
- **THEN** array filled with random bytes matching Emuera

### Requirement: RNG state in save files
The VM SHALL serialize full SFMT internal state (624 32-bit integers + index) in binary saves per `vm/erasav.rs` and `EraBinaryDataWriter.cs`, enabling exact resume after load.

#### Scenario: Save includes RNG state
- **WHEN** SAVEGAME executes
- **THEN** binary save contains complete SFMT state

#### Scenario: Load restores RNG state
- **WHEN** LOADGAME executes
- **THEN** RNG state restored; next random call continues sequence

### Requirement: Deterministic seed initialization
The VM SHALL initialize RNG from game-defined seed (config, scenario, or fixed default) ensuring reproducible runs for testing and save compatibility.

#### Scenario: Fixed seed yields reproducible game
- **WHEN** game starts with seed 0
- **THEN** all random events (combat, drops, etc.) identical across runs

#### Scenario: Config seed overrides default
- **WHEN** config specifies RNG_SEED=42
- **THEN** RNG initialized with 42 instead of default