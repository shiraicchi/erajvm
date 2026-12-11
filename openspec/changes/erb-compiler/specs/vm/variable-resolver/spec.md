# Spec Delta

## Purpose

Resolves eraBasic variable names to `VariableCode` indices and storage groups, mirroring Emuera's `VariableParser.cs`. Handles all variable kinds: scalar integers, 1D/2D/3D arrays, strings, character data (with implicit `TARGET` or explicit character number), globals, locals, arguments, `#DIM` user arrays, and calculated variables (`RAND`, `CHARANUM`, CSV name lookups).

## ADDED Requirements

### Requirement: Built-in integer variables resolve to correct VariableCode
The resolver SHALL map every built-in integer variable name to its `VariableCode` enum entry with correct index and flags (INTEGER, ARRAY_1D, CAN_FORBID, etc.).

#### Scenario: DAY variable
- **WHEN** resolving `DAY`
- **THEN** returns `VariableCode.DAY` (index 0, INTEGER|ARRAY_1D|CAN_FORBID)

#### Scenario: MONEY variable
- **WHEN** resolving `MONEY`
- **THEN** returns `VariableCode.MONEY` (index 1, INTEGER|ARRAY_1D|CAN_FORBID)

#### Scenario: FLAG array
- **WHEN** resolving `FLAG`
- **THEN** returns `VariableCode.FLAG` (index 3, INTEGER|ARRAY_1D|CAN_FORBID)

#### Scenario: TFLAG array (train-specific)
- **WHEN** resolving `TFLAG`
- **THEN** returns `VariableCode.TFLAG` (index 4, INTEGER|ARRAY_1D|CAN_FORBID)

#### Scenario: All A-Z scalar variables
- **WHEN** resolving `A` through `Z`
- **THEN** each returns its `VariableCode` (indices 0x1E-0x37, INTEGER|ARRAY_1D|CAN_FORBID)

#### Scenario: Extended variables (LOCAL, ARG, GLOBAL, RANDDATA)
- **WHEN** resolving `LOCAL`, `ARG`, `GLOBAL`, `RANDDATA`
- **THEN** return entries with EXTENDED flag and correct group flags

### Requirement: Built-in string variables resolve to correct VariableCode
The resolver SHALL map string variable names to `VariableCode` with STRING flag.

#### Scenario: SAVESTR array
- **WHEN** resolving `SAVESTR`
- **THEN** returns `VariableCode.SAVESTR` (index 0, STRING|ARRAY_1D|CAN_FORBID)

#### Scenario: STR array
- **WHEN** resolving `STR`
- **THEN** returns `VariableCode.STR` (index 1, STRING|ARRAY_1D|CAN_FORBID)

#### Scenario: RESULTS array
- **WHEN** resolving `RESULTS`
- **THEN** returns `VariableCode.RESULTS` (index 2, STRING|ARRAY_1D)

#### Scenario: TSTR array (train-specific)
- **WHEN** resolving `TSTR`
- **THEN** returns `VariableCode.TSTR` (index 6, STRING|ARRAY_1D|SAVE_EXTENDED|EXTENDED|CAN_FORBID)

#### Scenario: Extended string arrays (LOCALS, ARGS, GLOBALS)
- **WHEN** resolving `LOCALS`, `ARGS`, `GLOBALS`
- **THEN** return entries with EXTENDED and appropriate scope flags

### Requirement: Character data variables resolve with character index
The resolver SHALL map character variable names to `VariableCode` with CHARACTER_DATA flag, and emit an additional character-index operand when an explicit character number is given (or use `TARGET` implicit).

#### Scenario: ISASSI (non-array character int)
- **WHEN** resolving `ISASSI`
- **THEN** returns `VariableCode.ISASSI` (CHARACTER_DATA, no ARRAY_1D)

#### Scenario: BASE array (1D character int)
- **WHEN** resolving `BASE`
- **THEN** returns `VariableCode.BASE` (CHARACTER_DATA|ARRAY_1D|CAN_FORBID)

#### Scenario: ABL array
- **WHEN** resolving `ABL`
- **THEN** returns `VariableCode.ABL` (CHARACTER_DATA|ARRAY_1D|CAN_FORBID)

#### Scenario: EX array
- **WHEN** resolving `EX`
- **THEN** returns `VariableCode.EX` (CHARACTER_DATA|ARRAY_1D|CAN_FORBID)

#### Scenario: Character string variables (NAME, CALLNAME, NICKNAME, MASTERNAME)
- **WHEN** resolving `NAME`, `CALLNAME`, `NICKNAME`, `MASTERNAME`
- **THEN** return entries with CHARACTER_DATA|STRING (no ARRAY_1D for NAME/CALLNAME; SAVE_EXTENDED|EXTENDED for NICKNAME/MASTERNAME)

#### Scenario: CSTR array
- **WHEN** resolving `CSTR`
- **THEN** returns `VariableCode.CSTR` (CHARACTER_DATA|STRING|ARRAY_1D|SAVE_EXTENDED|EXTENDED|CAN_FORBID)

#### Scenario: Explicit character number (CHARA:5:BASE)
- **WHEN** resolving `CHARA:5:BASE`
- **THEN** returns `VariableCode.BASE` with character-index operand = 5

#### Scenario: Implicit TARGET character
- **WHEN** resolving `BASE` without prefix
- **THEN** returns `VariableCode.BASE` with character-index operand = `TARGET` variable (resolved at runtime)

### Requirement: 2D and 3D array variables resolve correctly
The resolver SHALL map 2D/3D array names to `VariableCode` with ARRAY_2D/ARRAY_3D flags and emit multiple index operands.

#### Scenario: DITEMTYPE 2D array
- **WHEN** resolving `DITEMTYPE:1:2`
- **THEN** returns `VariableCode.DITEMTYPE` with two index operands

#### Scenario: DA-DE 2D arrays
- **WHEN** resolving `DA:0:1`
- **THEN** returns `VariableCode.DA` with two index operands

#### Scenario: TA/TB 3D arrays
- **WHEN** resolving `TA:0:1:2`
- **THEN** returns `VariableCode.TA` with three index operands

### Requirement: User-defined (#DIM) arrays resolve by creation-order ID
The resolver SHALL map `#DIM` array names to their creation-order ID (stored in `VariableStore.arrays`) and emit the ID as an operand for `ArrayVariable` access.

#### Scenario: 1D user array
- **WHEN** resolving `MYARRAY:3` after `#DIM MYARRAY[10]`
- **THEN** returns the `ArrayVariable` with ID = creation order, index operand = 3

#### Scenario: 2D user array
- **WHEN** resolving `MY2D:1:2` after `#DIM MY2D[5][5]`
- **THEN** returns the `ArrayVariable` with ID, two index operands

#### Scenario: 3D user array
- **WHEN** resolving `MY3D:0:1:2` after `#DIM MY3D[3][3][3]`
- **THEN** returns the `ArrayVariable` with ID, three index operands

### Requirement: Global/Local/Argument variables resolve to correct scope
The resolver SHALL distinguish `GBL_`, `LOCAL_`, `ARG_` prefixes and map to `VariableCode.GLOBAL`/`GLOBALS`, `LOCAL`/`LOCALS`, `ARG`/`ARGS` with correct scope flags.

#### Scenario: Global integer
- **WHEN** resolving `GBL_MYVAR`
- **THEN** returns `VariableCode.GLOBAL` with name operand for `MYVAR`

#### Scenario: Global string
- **WHEN** resolving `GBLS_MYSTR`
- **THEN** returns `VariableCode.GLOBALS` with name operand

#### Scenario: Local integer
- **WHEN** resolving `LOCAL_1`
- **THEN** returns `VariableCode.LOCAL` with index 1

#### Scenario: Local string
- **WHEN** resolving `LOCALS_2`
- **THEN** returns `VariableCode.LOCALS` with index 2

#### Scenario: Argument integer
- **WHEN** resolving `ARG_3`
- **THEN** returns `VariableCode.ARG` with index 3

#### Scenario: Argument string
- **WHEN** resolving `ARGS_1`
- **THEN** returns `VariableCode.ARGS` with index 1

### Requirement: Calculated variables (RAND, CHARANUM) resolve to CALC entries
The resolver SHALL map `RAND` and `CHARANUM` to `VariableCode` with CALC|UNCHANGEABLE flags (computed on read, not stored).

#### Scenario: RAND with argument
- **WHEN** resolving `RAND(100)`
- **THEN** returns `VariableCode.RAND` with argument operand

#### Scenario: CHARANUM
- **WHEN** resolving `CHARANUM`
- **THEN** returns `VariableCode.CHARANUM` (no operand)

### Requirement: CSV name table lookups (CHARDATA, ITEMDATA, etc.) resolve to function calls
The resolver SHALL recognize `CHARDATA`, `ITEMDATA`, `SKILLDATA`, etc. as built-in function calls (handled by `builtin-function-dispatch`), not direct variable access.

#### Scenario: CHARDATA call
- **WHEN** resolving `CHARDATA("name")`
- **THEN** treated as function call to built-in `CHARDATA`

### Requirement: Variable name case-insensitivity matches Emuera
The resolver SHALL treat variable names case-insensitively per Emuera's tokenizer (uppercase/lowercase normalization).

#### Scenario: Mixed case variable
- **WHEN** resolving `money` or `Money` or `MONEY`
- **THEN** all resolve to `VariableCode.MONEY`