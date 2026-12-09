# Spec Delta

## Purpose

Parses command statement arguments according to Emuera's `FunctionArgType` and `ArgumentBuilder.cs`, mapping each command's declared argument types to parsed expressions/variables/labels, for VM instruction operand generation.

## ADDED Requirements

### Requirement: Argument type system
The parser SHALL support all Emuera `FunctionArgType` variants: `INT`, `STR`, `VAR` (variable reference), `ARRAY`, `LABEL`, `FORM`, `EXPR` (expression), `FUNCTION`, `CHARA`, `EVENT`, per `FunctionArgType.cs`.

#### Scenario: INT argument parsed
- **WHEN** command expects INT, given "123"
- **THEN** argument node: IntArg(123)

#### Scenario: VAR argument parsed as reference
- **WHEN** command expects VAR, given "MONEY"
- **THEN** argument node: VarArg(VariableCode.MONEY) — not evaluated yet

#### Scenario: LABEL argument parsed
- **WHEN** JUMP expects LABEL, given "@TARGET"
- **THEN** argument node: LabelArg("TARGET")

#### Scenario: FORM argument parsed
- **WHEN** PRINT expects FORM, given "`FORM: %NAME%`"
- **THEN** argument node: FormArg(FormString(...))

### Requirement: Command argument table
The parser SHALL use Emuera's command table (`BuiltInFunctionCode.cs`) mapping each command name to its argument type sequence, for validation and parsing.

#### Scenario: PRINT args parsed per table
- **WHEN** parsing "PRINT \"Hello\""
- **THEN** table says PRINT takes FORM; parsed as FormArg

#### Scenario: CALL args parsed per table
- **WHEN** parsing "CALL FUNC(1, \"A\")"
- **THEN** table says CALL takes FUNCTION, EXPR...; parsed accordingly

#### Scenario: Wrong arg count error
- **WHEN** command given wrong number of arguments
- **THEN** parser reports argument count mismatch

### Requirement: ArgumentBuilder semantics
The parser SHALL implement `ArgumentBuilder` logic: evaluate EXPR args immediately, defer VAR/ARRAY args as references, resolve LABEL to index, per `ArgumentBuilder.cs`.

#### Scenario: EXPR evaluated at parse
- **WHEN** "PRINT 1 + 2" (EXPR arg)
- **THEN** expression parsed to AST for VM evaluation

#### Scenario: VAR deferred to runtime
- **WHEN** "SET MONEY 100" (VAR arg for target)
- **THEN** argument holds VariableCode.MONEY; VM writes at runtime

#### Scenario: ARRAY element reference
- **WHEN** "SET ARR[0] 10" (ARRAY arg)
- **THEN** argument holds array ID + index expression

### Requirement: Optional/varargs handling
The parser SHALL handle optional arguments and varargs per command flags in `BuiltInFunctionCode.cs`.

#### Scenario: Optional arg omitted
- **WHEN** command has optional 3rd arg, only 2 given
- **THEN** parser fills default or marks absent

#### Scenario: Varargs collected
- **WHEN** "CALL FUNC(1, 2, 3, 4)" with varargs
- **THEN** extra args collected into array argument