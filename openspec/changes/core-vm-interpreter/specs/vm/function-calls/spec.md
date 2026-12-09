# Spec Delta

## Purpose

Implements CALL/JUMP/TRY/RETURN mechanics with call stack management, argument binding, and event function handling (#PRI/#LATER/#SINGLE/#ONLY) matching Emuera.EM's Process.cs and Process.CalledFunction.cs.

## ADDED Requirements

### Requirement: CALL instruction semantics
The VM SHALL execute CALL with function name and arguments, pushing a new call frame with bound arguments, local variable space, and return address, per `Script/Process.CalledFunction.cs` and `vm/mod.rs` call handling.

#### Scenario: CALL with arguments binds parameters
- **WHEN** CALL func(1, "test") executes
- **THEN** callee's parameter variables receive 1 and "test"

#### Scenario: CALL preserves caller state
- **WHEN** CALL executes
- **THEN** caller's instruction pointer, local variables, and stack frame are saved

#### Scenario: Nested CALLs maintain separate frames
- **WHEN** funcA calls funcB calls funcC
- **THEN** each has independent local variables and return address

### Requirement: JUMP instruction semantics
The VM SHALL execute JUMP to transfer control to a label within the same function, updating instruction pointer without call frame changes, per Emuera's JUMP implementation.

#### Scenario: JUMP to label in same function
- **WHEN** JUMP target_label executes
- **THEN** instruction pointer moves to target_label's instruction index

#### Scenario: JUMP does not affect call stack
- **WHEN** JUMP executes inside nested CALL
- **THEN** call stack depth unchanged; only instruction pointer updated

### Requirement: TRY/CATCH error handling
The VM SHALL implement TRY/CATCH blocks with error propagation, catching Emuera runtime errors (division by zero, index out of bounds, undefined variable, etc.) and transferring to CATCH block with error info, per `Script/Process.cs` error handling.

#### Scenario: TRY catches runtime error
- **WHEN** TRY block contains division by zero
- **THEN** execution transfers to CATCH block with error code/message

#### Scenario: TRY without error completes normally
- **WHEN** TRY block executes without error
- **THEN** CATCH block skipped; execution continues after ENDTRY

#### Scenario: Nested TRY/CATCH propagates to nearest
- **WHEN** inner TRY has no CATCH but outer does
- **THEN** error caught by outer CATCH block

### Requirement: RETURN instruction semantics
The VM SHALL execute RETURN to pop current call frame, optionally returning a value to caller, restoring caller's instruction pointer and local variables, per `Script/Process.CalledFunction.cs`.

#### Scenario: RETURN with value
- **WHEN** RETURN 42 executes in function
- **THEN** caller receives 42 as CALL expression result

#### Scenario: RETURN without value
- **WHEN** RETURN executes in function
- **THEN** caller receives empty/0 as CALL expression result

#### Scenario: RETURN from top-level returns to system
- **WHEN** RETURN executes at top-level (no caller)
- **THEN** script execution ends; returns to game flow state machine

### Requirement: Event function handling (#PRI/#LATER/#SINGLE/#ONLY)
The VM SHALL support Emuera's event function attributes: #PRI (priority), #LATER (deferred), #SINGLE (single execution), #ONLY (exclusive), with correct scheduling and execution order per `Script/Process.cs` and `vm/system.rs`.

#### Scenario: #PRI function executes before normal
- **WHEN** multiple event functions triggered, one has #PRI
- **THEN** #PRI function executes first

#### Scenario: #LATER function executes after current
- **WHEN** #LATER function triggered during event
- **THEN** it executes after current event function completes

#### Scenario: #SINGLE function executes once per trigger
- **WHEN** #SINGLE function triggered multiple times in same event
- **THEN** executes only on first trigger

#### Scenario: #ONLY function cancels others
- **WHEN** #ONLY function triggered with other same-name functions
- **THEN** only #ONLY function executes; others suppressed

### Requirement: Call stack depth limit
The VM SHALL enforce a maximum call stack depth (matching Emuera's limit) and raise StackOverflow error on exceedance.

#### Scenario: Deep recursion hits limit
- **WHEN** recursive CALL exceeds max depth
- **THEN** VM raises StackOverflow error; CATCH can handle it