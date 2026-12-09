# Spec Delta

## Purpose

Loads ERH header files for `#DEFINE` constants, `#DIM` array declarations (preserving creation order), and `.ERD` include files, matching `Script/Loader/ErhLoader.cs`, `Script/Data/UserDefinedVariable.cs`, and `IdentifierDictionary.cs`.

## ADDED Requirements

### Requirement: #DEFINE constant parsing
The loader SHALL parse `#DEFINE NAME VALUE` directives, storing constants for `[IF]` evaluation and token substitution, per `ErhLoader.cs`.

#### Scenario: Define constant
- **WHEN** ERH contains "#DEFINE MAX_HP 100"
- **THEN** constant table: "MAX_HP" -> 100

#### Scenario: Define string constant
- **WHEN** ERH contains "#DEFINE NAME \"Hero\""
- **THEN** constant table: "NAME" -> "Hero"

#### Scenario: Constant used in [IF]
- **WHEN** `#DEFINE VER 1` then `[IF] VER == 1`
- **THEN** condition evaluates true using constant

### Requirement: #DIM array declaration with creation order
The loader SHALL parse `#DIM NAME[SIZE]` (1D) and `#DIM NAME[SIZE1][SIZE2]` (2D), assigning array IDs in declaration order — critical for save format compatibility, per `UserDefinedVariable.cs`.

#### Scenario: 1D array declared
- **WHEN** ERH contains "#DIM ITEMS[50]"
- **THEN** array table: "ITEMS" -> ArrayDef(id=0, dims=[50])

#### Scenario: 2D array declared
- **WHEN** ERH contains "#DIM MAP[10][20]"
- **THEN** array table: "MAP" -> ArrayDef(id=1, dims=[10,20])

#### Scenario: Creation order determines ID
- **WHEN** "#DIM A[10]\n#DIM B[20]"
- **THEN** A.id=0, B.id=1 (affects save byte order)

#### Scenario: Duplicate #DIM error
- **WHEN** two #DIM with same name
- **THEN** loader reports duplicate array error

### Requirement: .ERD include file processing
The loader SHALL process `.ERD` files referenced by ERH, merging their `#DEFINE`/`#DIM` into the same tables, per Emuera's include semantics.

#### Scenario: ERD included
- **WHEN** ERH references "COMMON.ERD"
- **THEN** COMMON.ERD's defines/dims merged into tables

#### Scenario: ERD load order preserved
- **WHEN** multiple .ERD files
- **THEN** processed in declaration order; later can override earlier

### Requirement: Identifier dictionary for variables
The loader SHALL build an identifier dictionary mapping variable names to codes (built-in, user-defined, character, global) for parser resolution, per `IdentifierDictionary.cs`.

#### Scenario: Built-in variable mapped
- **WHEN** parser encounters "MONEY"
- **THEN** dictionary returns VariableCode.MONEY

#### Scenario: User-defined variable mapped
- **WHEN** #DIM defines "MYARR"
- **THEN** dictionary returns array ID for "MYARR"

#### Scenario: Character variable prefix handled
- **WHEN** parser encounters "BASE:Yukari:HP"
- **THEN** dictionary resolves to character variable "HP"