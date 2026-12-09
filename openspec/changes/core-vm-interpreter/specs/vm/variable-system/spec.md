# Spec Delta

## Purpose

Manages all variable state (built-in, character, global, local, arrays) with read/write semantics, character operations, and array operations matching Emuera.EM's VariableEvaluator and VariableCode/CharacterData.

## ADDED Requirements

### Requirement: Built-in variable codes
The VM SHALL expose all Emuera.EM built-in variables (MONEY, TURN, CHARA_NAME, etc.) with exact codes from `Script/Statements/Variable/VariableCode.cs` and `vm/vars.rs` `VarCode`, each with correct default size and initial value.

#### Scenario: Variable code lookup by name
- **WHEN** script references a built-in variable by name (e.g., "MONEY")
- **THEN** VM resolves to correct VariableCode and returns current value

#### Scenario: Variable code lookup by index
- **WHEN** script references a built-in variable by index
- **THEN** VM resolves to correct VariableCode and returns current value

### Requirement: Character variable system
The VM SHALL support character-scoped variables (BASE:<character>:<var>) with CharacterData structure matching `Script/Statements/Variable/CharacterData.cs`, including apparent age (年齢), name, and all character-specific variables.

#### Scenario: Read character variable
- **WHEN** script reads BASE:Yukari:年齢
- **THEN** returns that character's apparent age value

#### Scenario: Write character variable
- **WHEN** script writes BASE:Yukari:年齢 = 20
- **THEN** that character's apparent age is updated to 20

#### Scenario: Character creation adds variable slot
- **WHEN** CHARACTER command creates new character
- **THEN** VM allocates CharacterData slot with default variable values

#### Scenario: Character deletion removes variable slot
- **WHEN** DELETECHARA command removes character
- **THEN** VM frees that character's variable slot

### Requirement: Array variables
The VM SHALL support 1D and 2D arrays (DIM declaration) with bounds checking, default initialization, and DIM order semantics matching Emuera.EM's `UserDefinedVariable.cs` and emuera-tty's array handling in `vm/vars.rs`.

#### Scenario: 1D array declaration and access
- **WHEN** script declares DIM ARR[10] and writes ARR[5] = 42
- **THEN** ARR[5] returns 42; other indices return 0/empty

#### Scenario: 2D array declaration and access
- **WHEN** script declares DIM ARR[3][4] and writes ARR[1][2] = 99
- **THEN** ARR[1][2] returns 99

#### Scenario: Out-of-bounds access is an error
- **WHEN** script reads or writes ARR[100] on DIM ARR[10]
- **THEN** the access fails as Emuera's `UserDefinedVariableToken.CheckElement` does (its `OoRVarArg`), and nothing outside the array changes

#### Scenario: DIM creation order preserved
- **WHEN** multiple DIM statements declare arrays
- **THEN** array IDs assigned in declaration order (affects save format)

### Requirement: Global variables
The VM SHALL maintain global variables (GBL_*) persisted across saves/loads, with VariableSize from CSV (GAMEBASE) matching `Script/Data/ConstantData.cs` and `csvdata.rs`.

#### Scenario: Global variable persists across save/load
- **WHEN** script sets GBL_FLAG = 1, saves, loads
- **THEN** GBL_FLAG remains 1

### Requirement: Local variables
The VM SHALL support function-scoped local variables (LOCAL_*) that exist only during function execution, allocated on call frame per `Process.CalledFunction.cs`.

#### Scenario: Local variable isolated per call
- **WHEN** recursive function uses LOCAL_X
- **THEN** each call frame has independent LOCAL_X value

### Requirement: Variable evaluation operations
The VM SHALL implement all VariableEvaluator operations: arithmetic, string concat, comparison, character ops (ADDCHARA, DELCHARA, COPYCHARA), array ops (ARRAYSIZE, ARRAYCLEAR), per `Script/Statements/Variable/VariableEvaluator.cs` and `vm/builtins.rs`.

#### Scenario: Arithmetic on variables
- **WHEN** script evaluates MONEY + 100
- **THEN** returns sum as integer

#### Scenario: String concatenation
- **WHEN** script evaluates "Hello " + NAME
- **THEN** returns concatenated string

#### Scenario: Character copy operation
- **WHEN** script executes COPYCHARA source target
- **THEN** target character's variables become copy of source

#### Scenario: Array size query
- **WHEN** script calls ARRAYSIZE(ARR)
- **THEN** returns declared size of array

#### Scenario: Array clear operation
- **WHEN** script calls ARRAYCLEAR(ARR)
- **THEN** all elements reset to 0/empty