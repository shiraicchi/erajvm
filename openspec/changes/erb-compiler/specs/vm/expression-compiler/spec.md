# Spec Delta

## Purpose

Compiles eraBasic expression AST (`ExprAst`) into the flat instruction vector that the VM executor consumes. Every expression — arithmetic, comparison, logical, concatenation, function calls, variable references, array accesses, character variable references, literals, and parenthesized sub-expressions — is translated to `Instruction.Assign` or `Instruction.Call` records targeting the VM's `OperandPool`.

## ADDED Requirements

### Requirement: Binary operators compile to correct opcode sequences
The compiler SHALL emit `Instruction.Assign` with the appropriate operand tree for all binary operators: arithmetic (`+`, `-`, `*`, `/`, `%`), power (`^`), comparison (`==`, `!=`, `<`, `<=`, `>`, `>=`), logical (`&&`, `||`), and concatenation (`+`, `&`).

#### Scenario: Arithmetic expression compiles to nested Assign/Call
- **WHEN** compiling `A + B * C`
- **THEN** the instruction vector evaluates `B * C` first, then adds `A`, storing the result in the target cell

#### Scenario: Comparison compiles to boolean result
- **WHEN** compiling `X > Y`
- **THEN** the result is `1` (true) or `0` (false) per eraBasic semantics, stored in the target cell

#### Scenario: String concatenation uses `+` operator
- **WHEN** compiling `"hello" + "world"`
- **THEN** the instruction vector calls the string concatenation builtin and stores the result

### Requirement: Unary operators compile correctly
The compiler SHALL emit instructions for unary negation (`-expr`) and logical NOT (`NOT expr`).

#### Scenario: Negation produces negated value
- **WHEN** compiling `-5`
- **THEN** the instruction vector stores `-5` in the target cell

#### Scenario: NOT inverts truthiness
- **WHEN** compiling `NOT 0`
- **THEN** the instruction vector stores `1` (true) in the target cell

### Requirement: Function calls compile to CALL opcode
The compiler SHALL emit `Instruction.Call` for user-defined and built-in function calls, binding arguments to the callee's parameter cells (`LOCAL_1`, `LOCAL_2`, ...) and capturing the return value in the target cell.

#### Scenario: User function call with arguments
- **WHEN** compiling `MYFUNC(1, 2)`
- **THEN** `Instruction.Call` targets `MYFUNC`, passes two arguments, stores return in target

#### Scenario: Built-in function call
- **WHEN** compiling `ABS(-5)`
- **THEN** the compiler emits a call to the built-in `ABS` handler (resolved via `builtin-function-dispatch`)

### Requirement: Variable references resolve to correct storage
The compiler SHALL emit `Operand.Cell` indices that map to the correct variable group and slot via `VariableCode` (scalar integers, 1D arrays, strings, character data, globals, locals, arguments).

#### Scenario: Simple scalar variable
- **WHEN** compiling `MONEY`
- **THEN** the operand resolves to `VariableCode.MONEY.index` in the integer 1D group

#### Scenario: Array variable with index
- **WHEN** compiling `FLAG:3`
- **THEN** the operand resolves to `VariableCode.FLAG.index` with index operand `3`

#### Scenario: Character variable with TARGET
- **WHEN** compiling `BASE`
- **THEN** the operand resolves to `VariableCode.BASE` with implicit `TARGET` character

#### Scenario: Character variable with explicit character number
- **WHEN** compiling `CHARA:5:BASE`
- **THEN** the operand resolves to `VariableCode.BASE` with character index operand `5`

#### Scenario: Global variable
- **WHEN** compiling `GBL_VAR`
- **THEN** the operand resolves to `VariableCode.GLOBAL` group

#### Scenario: Local variable
- **WHEN** compiling `LOCAL_1`
- **THEN** the operand resolves to the caller's `LOCAL_1` cell

#### Scenario: Argument variable
- **WHEN** compiling `ARG_2`
- **THEN** the operand resolves to the caller's `ARG_2` cell

### Requirement: Literals embed as Const operands
The compiler SHALL emit `Operand.Const` for integer and string literals.

#### Scenario: Integer literal
- **WHEN** compiling `42`
- **THEN** `Operand.Const(42L)` appears in the instruction

#### Scenario: String literal
- **WHEN** compiling `"text"`
- **THEN** `Operand.Const("text")` appears in the instruction

### Requirement: Parenthesized expressions preserve precedence
The compiler SHALL respect parentheses by grouping sub-expressions in the operand tree.

#### Scenario: Parentheses override precedence
- **WHEN** compiling `(A + B) * C`
- **THEN** addition is evaluated before multiplication in the instruction sequence