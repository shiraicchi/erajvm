# Spec Delta

## Purpose

Executes eraBasic scripts via a flat instruction vector with per-function compilation caching, providing deterministic opcode dispatch matching Emuera.EM's instruction semantics.

## ADDED Requirements

### Requirement: Instruction vector execution
The VM SHALL execute functions as flat instruction vectors (not AST interpretation) with lazy per-function compilation on first call, matching Emuera.EM's `Instruction` model and emuera-tty's `vm/mod.rs` `Instr` vectors. — file: references/emuera-em/Emuera/Runtime/Script/Statements/Instruction.cs; references/emuera-tty/src/vm/mod.rs

#### Scenario: First call compiles function
- **WHEN** a function is called for the first time
- **THEN** the VM compiles its ERB source to an instruction vector and caches it

#### Scenario: Subsequent calls use cached vector
- **WHEN** the same function is called again
- **THEN** the VM executes the cached instruction vector without recompilation

### Requirement: Opcode dispatch fidelity
The VM SHALL implement all Emuera.EM opcodes (ASSIGN, CALL, JUMP, IF, FOR, WHILE, RETURN, TRY, CATCH, PRINT, PRINTBUTTON, HTML_PRINT, SAVEDATA, LOADDATA, GETTIME, QUIT, character add/delete, etc.) with identical semantics to `Script/Statements/Instraction.Child.cs` and `Vm::command` in `vm/builtins.rs`. — file: references/emuera-em/Emuera/Runtime/Script/Statements/Instraction.Child.cs; references/emuera-tty/src/vm/builtins.rs

#### Scenario: ASSIGN opcode writes variable
- **WHEN** executing ASSIGN with target variable and expression
- **THEN** the expression is evaluated and the result stored in the target variable

#### Scenario: CALL opcode pushes call frame
- **WHEN** executing CALL with function name and arguments
- **THEN** a new call frame is pushed with argument bindings and execution continues at callee entry

#### Scenario: JUMP opcode transfers control
- **WHEN** executing JUMP to a label
- **THEN** instruction pointer moves to the label's instruction index

#### Scenario: IF opcode branches on condition
- **WHEN** executing IF with condition expression
- **THEN** if true, continues at next instruction; if false, jumps to ELSE/ENDIF target

#### Scenario: RETURN opcode pops call frame
- **WHEN** executing RETURN (with optional value)
- **THEN** current call frame is popped, optional value returned to caller

#### Scenario: TRY/CATCH opcode handles errors
- **WHEN** executing TRY block and an error occurs
- **THEN** control transfers to matching CATCH block with error info

#### Scenario: PRINT opcode outputs to console
- **WHEN** executing PRINT with formatted string
- **THEN** string is appended to console buffer with styling

#### Scenario: PRINTBUTTON opcode creates clickable button
- **WHEN** executing PRINTBUTTON with label and target
- **THEN** a button is added to the current console line

#### Scenario: HTML_PRINT opcode renders styled content
- **WHEN** executing HTML_PRINT with tagged content
- **THEN** content is parsed and rendered with Emuera HTML tags (DIV, SPAN, IMG, etc.)

#### Scenario: SAVEDATA opcode writes binary save
- **WHEN** executing SAVEDATA with filename and data
- **THEN** data is serialized in Emuera binary format to the file

#### Scenario: LOADDATA opcode reads binary save
- **WHEN** executing LOADDATA with filename
- **THEN** data is deserialized from Emuera binary format

#### Scenario: GETTIME opcode returns current time
- **WHEN** executing GETTIME
- **THEN** returns current system time in Emuera format

#### Scenario: QUIT opcode terminates execution
- **WHEN** executing QUIT
- **THEN** script execution stops and returns to title/menu state

### Requirement: Instruction pointer management
The VM SHALL maintain an instruction pointer per call frame that advances through the instruction vector, with correct handling of branches, calls, and returns. — file: references/emuera-tty/src/vm/mod.rs

#### Scenario: Sequential instruction advance
- **WHEN** executing non-branch instructions
- **THEN** instruction pointer increments by 1 after each instruction

#### Scenario: Branch updates instruction pointer
- **WHEN** executing JUMP, IF (false branch), CALL, RETURN
- **THEN** instruction pointer is set to target index or caller's next instruction

### Requirement: Per-function compilation cache invalidation
The VM SHALL invalidate cached instruction vectors when source ERB files are reloaded (e.g., during development or mod updates). — file: references/emuera-em/Emuera/Runtime/Script/Process.cs

#### Scenario: Cache cleared on reload
- **WHEN** ERB loader signals file reload
- **THEN** affected function's cached instruction vector is cleared