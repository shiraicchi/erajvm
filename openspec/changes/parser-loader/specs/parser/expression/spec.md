# Spec Delta

## Purpose

Parses eraBasic expressions with operator precedence, function calls, variable references, and parentheses, producing an AST or bytecode for VM execution, matching `Script/Statements/Expression/ExpressionParser.cs`, `OperatorMethod.cs`, and emuera-tty's `expr.rs`.

## ADDED Requirements

### Requirement: Operator precedence parsing
The parser SHALL parse expressions with correct precedence: `^` (power) > `* / %` > `+ -` > `&` (concat) > comparison (`= <> < > <= >=`) > `NOT` > `AND` > `OR` > `XOR`, per Emuera's `OperatorCode.cs`.

#### Scenario: Precedence respected
- **WHEN** parsing "1 + 2 * 3"
- **THEN** AST: Add(1, Mul(2, 3)) = 7

#### Scenario: Power right-associative
- **WHEN** parsing "2 ^ 3 ^ 2"
- **THEN** AST: Pow(2, Pow(3, 2)) = 512

#### Scenario: Concat lower than arithmetic
- **WHEN** parsing "\"A\" & 1 + 2"
- **THEN** AST: Concat("A", Add(1, 2)) = "A3"

### Requirement: Function call parsing
The parser SHALL parse built-in function calls (ABS, MAX, MIN, RND, STR, VAL, etc.) and user-defined functions with argument lists, per `Function/Creator.cs` function table.

#### Scenario: Built-in function call
- **WHEN** parsing "ABS(-5)"
- **THEN** AST: Call("ABS", [Int(-5)])

#### Scenario: Multi-arg function
- **WHEN** parsing "MAX(1, 2, 3)"
- **THEN** AST: Call("MAX", [1, 2, 3])

#### Scenario: Nested function calls
- **WHEN** parsing "STR(VAL(\"123\") + 1)"
- **THEN** AST: Call("STR", [Add(Call("VAL", ["123"]), 1)])

### Requirement: Variable reference parsing
The parser SHALL parse variable references: simple (A), array (ARR[0]), character (BASE:NAME:VAR), global (GBL_VAR), with correct AST nodes.

#### Scenario: Simple variable
- **WHEN** parsing "MONEY"
- **THEN** AST: VarRef(VariableCode.MONEY)

#### Scenario: Array element
- **WHEN** parsing "ITEMS[5]"
- **THEN** AST: ArrayRef("ITEMS", [Int(5)])

#### Scenario: Character variable
- **WHEN** parsing "BASE:Yukari:HP"
- **THEN** AST: CharaVarRef("Yukari", "HP")

### Requirement: Parentheses grouping
The parser SHALL handle parentheses for explicit grouping, overriding precedence.

#### Scenario: Parentheses override precedence
- **WHEN** parsing "(1 + 2) * 3"
- **THEN** AST: Mul(Add(1, 2), 3) = 9

### Requirement: Unary operators
The parser SHALL handle unary `-` (negate) and `NOT` with correct precedence.

#### Scenario: Unary minus
- **WHEN** parsing "-5 + 3"
- **THEN** AST: Add(Neg(5), 3) = -2

#### Scenario: NOT operator
- **WHEN** parsing "NOT (A = 0)"
- **THEN** AST: Not(Eq(VarRef(A), 0))