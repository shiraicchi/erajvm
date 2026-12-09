# Spec Delta

## Purpose

Loads ERB script files in Emuera's defined order, processes `[SKIPSTART]`/`[IF]` conditional compilation blocks, and builds the label dictionary for JUMP/CALL targets, matching `Script/Loader/ErbLoader.cs` and `Script/Data/LabelDictionary.cs`.

## ADDED Requirements

### Requirement: ERB file load order
The loader SHALL load ERB files in Emuera's specified order: system ERBs first (SYSTEM.ERB, CONSTANT.ERB, etc.), then game ERBs in directory order, respecting `@INCLUDE` and `#INCLUDE` directives.

#### Scenario: System ERBs loaded first
- **WHEN** loading game with SYSTEM.ERB and GAME.ERB
- **THEN** SYSTEM.ERB labels/functions available before GAME.ERB parses

#### Scenario: Include directive processes file
- **WHEN** ERB contains `@INCLUDE "COMMON.ERB"`
- **THEN** COMMON.ERB loaded and parsed at that point

### Requirement: Conditional compilation [SKIPSTART]/[SKIPEND]
The loader SHALL skip lines between `[SKIPSTART]` and `[SKIPEND]` markers, per Emuera's conditional compilation for version/platform differences.

#### Scenario: Skipped block excluded
- **WHEN** source has "[SKIPSTART]\nDEBUG = 1\n[SKIPEND]"
- **THEN** DEBUG = 1 not parsed; not in label dictionary

#### Scenario: Nested skip blocks handled
- **WHEN** nested [SKIPSTART] blocks
- **THEN** inner block tracked independently

### Requirement: Conditional compilation [IF]/[ELSE]/[ENDIF]
The loader SHALL evaluate `[IF] condition` at load time (using `#DEFINE` constants) and include/exclude blocks accordingly.

#### Scenario: True condition includes block
- **WHEN** `#DEFINE VER 1` then `[IF] VER == 1` block
- **THEN** block parsed and included

#### Scenario: False condition excludes block
- **WHEN** `#DEFINE VER 2` then `[IF] VER == 1` block
- **THEN** block skipped; `[ELSE]` block parsed if present

### Requirement: Label dictionary construction
The loader SHALL build a label dictionary mapping label names to (file, line, function) for JUMP/CALL resolution, per `LabelDictionary.cs`.

#### Scenario: Label registered
- **WHEN** source has "@MAIN" at line 100
- **THEN** label dictionary: "MAIN" -> (file, 100, functionContext)

#### Scenario: Duplicate label error
- **WHEN** two @MAIN labels in same scope
- **THEN** loader reports duplicate label error

#### Scenario: Label scope (function vs global)
- **WHEN** @LABEL inside function vs top-level
- **THEN** dictionary distinguishes function-local vs global labels

### Requirement: Function definition parsing
The loader SHALL parse function definitions (`FUNCTION name` ... `ENDFUNCTION`) and register in function table for VM compilation.

#### Scenario: Function registered
- **WHEN** source has "FUNCTION FOO\n...\nENDFUNCTION"
- **THEN** function table: "FOO" -> FunctionDef with body lines

#### Scenario: Function parameters parsed
- **WHEN** "FUNCTION FOO(A, B)"
- **THEN** function def records parameter names ["A", "B"]