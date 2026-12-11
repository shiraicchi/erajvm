# Spec Delta

## Purpose

Implements emission logic for all ~200 Emuera built-in expression functions, mapping each `FunctionCode` (from `BuiltInFunctionCode.cs`) to compiler behavior. Each function defines how its arguments are evaluated, what opcode/operand sequence is emitted, and what value it produces. This capability is the function-table backend for `expression-compiler` and `statement-compiler` when they encounter a function call.

## ADDED Requirements

### Requirement: Arithmetic functions emit correct operations
The dispatcher SHALL handle arithmetic built-ins by emitting the corresponding binary/unary opcode operands.

#### Scenario: ABS(x) emits absolute value
- **WHEN** compiling `ABS(-5)`
- **THEN** emits call to built-in ABS handler (returns positive value)

#### Scenario: MAX/MIN emit comparison
- **WHEN** compiling `MAX(A, B)`
- **THEN** emits comparison and conditional select

#### Scenario: MOD emits modulo
- **WHEN** compiling `MOD(7, 3)`
- **THEN** emits modulo operation (result 1)

#### Scenario: POW emits power
- **WHEN** compiling `POW(2, 3)`
- **THEN** emits exponentiation (result 8)

#### Scenario: ROUND/FLOOR/CEIL/INT emit rounding
- **WHEN** compiling `ROUND(3.7)`, `FLOOR(3.7)`, `CEIL(3.7)`, `INT(3.7)`
- **THEN** emit respective rounding operations

#### Scenario: SQRT emits square root
- **WHEN** compiling `SQRT(16)`
- **THEN** emits square root (result 4)

#### Scenario: Trigonometric functions (SIN, COS, TAN, ASIN, ACOS, ATAN)
- **WHEN** compiling `SIN(0)`, `COS(0)`, etc.
- **THEN** emit respective trigonometric operations (radians)

#### Scenario: LOG/LN/EXP emit logarithmic/exponential
- **WHEN** compiling `LOG(100)`, `LN(2.718)`, `EXP(1)`
- **THEN** emit respective log/exp operations

### Requirement: Bitwise functions emit bitwise operations
The dispatcher SHALL handle bitwise built-ins.

#### Scenario: AND/OR/XOR/NOT
- **WHEN** compiling `AND(5, 3)`, `OR(5, 3)`, `XOR(5, 3)`, `NOT(5)`
- **THEN** emit bitwise AND/OR/XOR/NOT

#### Scenario: SHL/SHR shift operations
- **WHEN** compiling `SHL(1, 2)`, `SHR(4, 1)`
- **THEN** emit left/right shift

#### Scenario: GETBIT/SETBIT/CLRBIT
- **WHEN** compiling `GETBIT(5, 0)`, `SETBIT(4, 1)`, `CLRBIT(7, 2)`
- **THEN** emit get/set/clear bit operations

#### Scenario: BITCOUNT
- **WHEN** compiling `BITCOUNT(7)`
- **THEN** emits population count (result 3)

### Requirement: String functions emit string operations
The dispatcher SHALL handle string manipulation built-ins, emitting calls to string runtime helpers.

#### Scenario: STRCOUNT/STRFIND
- **WHEN** compiling `STRCOUNT("abcabc", "bc")`, `STRFIND("hello", "ll")`
- **THEN** emit substring count/find (results 2, 3)

#### Scenario: SUBSTRING/MID/LEFT/RIGHT
- **WHEN** compiling `SUBSTRING("abcde", 2, 4)`, `LEFT("abc", 2)`, `RIGHT("abc", 2)`
- **THEN** emit substring extraction (results "bc", "ab", "bc")

#### Scenario: REPLACE
- **WHEN** compiling `REPLACE("a-b-c", "-", "+")`
- **THEN** emits replace all (result "a+b+c")

#### Scenario: TOSTR/TOSTRHEX/TOSTRBIN
- **WHEN** compiling `TOSTR(42, "0000")`, `TOSTRHEX(255, "X4")`
- **THEN** emit formatted number-to-string (results "0042", "00FF")

#### Scenario: STRLENS/STRLENSU (byte/char length)
- **WHEN** compiling `STRLENS("あい")`, `STRLENSU("あい")`
- **THEN** emit byte length (6) / char length (2)

#### Scenario: UPPER/LOWER/PROPER/TRIM/LTRIM/RTRIM
- **WHEN** compiling `UPPER("abc")`, `TRIM("  x  ")`
- **THEN** emit case/trim operations

#### Scenario: ESCAPE (regex escape)
- **WHEN** compiling `ESCAPE("a[b]")`
- **THEN** emits regex-escaped string (result "a\\[b\\]")

#### Scenario: SPLIT/JOIN
- **WHEN** compiling `SPLIT("a,b,c", ",")`, `JOIN(arr, "|")`
- **THEN** emit split string to array / join array to string

### Requirement: Random/RNG functions
The dispatcher SHALL handle RNG built-ins using the VM's `MTRandom` (SFMT).

#### Scenario: RAND(max)
- **WHEN** compiling `RAND(10)`
- **THEN** emits `MTRandom.NextInt(10)` call (0-9)

#### Scenario: RANDOMIZE
- **WHEN** compiling `RANDOMIZE 123`
- **THEN** emits seed call to `MTRandom`

### Requirement: Date/Time functions
The dispatcher SHALL handle date/time built-ins.

#### Scenario: GETTIME/GETTIME2
- **WHEN** compiling `GETTIME T`
- **THEN** emits current timestamp in YYYYMMDDHHMMSSmmm format

#### Scenario: DATEFMT/TIMEFMT
- **WHEN** compiling `DATEFMT("YYYY/MM/DD", T)`
- **THEN** emits formatted date string

### Requirement: DataTable functions (MAP_*, DT_*)
The dispatcher SHALL handle DataTable built-ins by emitting calls to the DataTable runtime (stubbed until DataTable is implemented).

#### Scenario: MAP_* functions
- **WHEN** compiling `MAP_GET("table", "key")`
- **THEN** emits DataTable lookup call

#### Scenario: DT_* functions
- **WHEN** compiling `DT_GET("table", 0, "col")`
- **THEN** emits DataTable row/column access

### Requirement: XML functions (XML_*)
The dispatcher SHALL handle XML built-ins by emitting calls to the XML runtime (stubbed until XML is implemented).

#### Scenario: XML_* functions
- **WHEN** compiling `XML_GET(xml, "path")`
- **THEN** emits XML XPath query call

### Requirement: Character/Party functions
The dispatcher SHALL handle character/party query built-ins.

#### Scenario: CHARDATA/ITEMDATA/SKILLDATA
- **WHEN** compiling `CHARDATA("name")`
- **THEN** emits CSV name table lookup call

#### Scenario: CHARANUM/CHARANUM2
- **WHEN** compiling `CHARANUM`
- **THEN** emits current character count

### Requirement: System/Info functions
The dispatcher SHALL handle system info built-ins.

#### Scenario: VERSION/EMUERA_VERSION
- **WHEN** compiling `VERSION`
- **THEN** emits EraJVM version string

#### Scenario: GAMEBASE_* functions
- **WHEN** compiling `GAMEBASE_TITLE`
- **THEN** emits game metadata from `GameBase`

#### Scenario: LINECOUNT/__LINE__/__FUNCTION__/__FILE__
- **WHEN** compiling `__LINE__`
- **THEN** emits current line/function/file context

### Requirement: Array operation functions (ARRAYSIZE, ARRAYCLEAR, etc.)
The dispatcher SHALL handle array manipulation built-ins.

#### Scenario: ARRAYSIZE
- **WHEN** compiling `ARRAYSIZE(ARR)`
- **THEN** emits array length query

#### Scenario: ARRAYCLEAR
- **WHEN** compiling `ARRAYCLEAR ARR`
- **THEN** emits array clear (fill with 0/"")

#### Scenario: ARRAYINSERT/ARRAYDELETE
- **WHEN** compiling `ARRAYINSERT ARR, 2, VAL`
- **THEN** emits array insert/delete at index

### Requirement: Math constants (PI, E, etc.)
The dispatcher SHALL emit constant values for math constants.

#### Scenario: PI/E
- **WHEN** compiling `PI`, `E`
- **THEN** emit `Operand.Const(3.14159...)`, `Operand.Const(2.71828...)`

### Requirement: Function arity and argument validation
The dispatcher SHALL enforce each function's expected argument count and types per `FunctionArgType` (INT, STR, VAR, ARRAY, LABEL, FORM, EXPR, FUNCTION, CHARA, EVENT), emitting compile-time errors for mismatches.

#### Scenario: Wrong argument count
- **WHEN** compiling `ABS()` or `ABS(1, 2)`
- **THEN** compiler reports arity error

#### Scenario: Wrong argument type
- **WHEN** compiling `ABS("text")`
- **THEN** compiler reports type mismatch (INT expected)

### Requirement: Function side-effect ordering
The dispatcher SHALL preserve Emuera's argument evaluation order (left-to-right) and side-effect semantics for functions that mutate state (`RANDOMIZE`, `ARRAYCLEAR`, `CHARA_ADD`, etc.).

#### Scenario: RANDOMIZE then RAND
- **WHEN** compiling `RANDOMIZE 1; RAND(10)`
- **THEN** seed is set before RAND call