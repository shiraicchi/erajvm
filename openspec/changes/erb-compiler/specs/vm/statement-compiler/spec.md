# Spec Delta

## Purpose

Compiles parsed eraBasic statements (logical lines with command + arguments) into the flat instruction vector. Handles all control-flow constructs (IF/ELSE/ENDIF, FOR/NEXT, WHILE/WEND, REPEAT/REND, CALL/RETURN, TRY/CATCH/ENDCATCH, JUMP), VM I/O (PRINT/PRINTBUTTON/HTML_PRINT, SAVEDATA/LOADDATA, GETTIME, INPUT/TINPUT/ONEINPUT/MENUINPUT/NUMINPUT), character management (CHARA_ADD/CHARA_DEL), and QUIT.

## ADDED Requirements

### Requirement: Assignment statements compile to ASSIGN opcode
The compiler SHALL emit `Instruction.Assign` for `SET` and bare assignments, evaluating the RHS expression and storing to the LHS variable target.

#### Scenario: Simple assignment
- **WHEN** compiling `SET A, 5`
- **THEN** `Instruction.Assign` targets `A`'s cell with `Operand.Const(5)`

#### Scenario: Assignment with expression
- **WHEN** compiling `SET X, Y + Z`
- **THEN** RHS compiles via `expression-compiler`, result stored to `X`

### Requirement: IF/ELSE/ENDIF compiles to conditional branches
The compiler SHALL emit `Instruction.If` (branch on false to else/endif label) and `Instruction.Jump` (skip else block) with labels matching the parser's `LabelDictionary`.

#### Scenario: IF without ELSE
- **WHEN** compiling `IF A > 0 ... ENDIF`
- **THEN** `Instruction.If` jumps to endif label when condition is false

#### Scenario: IF with ELSE
- **WHEN** compiling `IF A > 0 ... ELSE ... ENDIF`
- **THEN** `Instruction.If` jumps to else label; `Instruction.Jump` at end of if-block skips else-block

#### Scenario: Nested IF
- **WHEN** compiling `IF A ... IF B ... ENDIF ... ENDIF`
- **THEN** each level gets unique labels; branches target correct level

### Requirement: FOR/NEXT compiles to FOR/NEXT opcode pair
The compiler SHALL emit `Instruction.For` (initialize counter, evaluate end/step once into cache cells) and `Instruction.Next` (increment counter, range test, branch back to body label).

#### Scenario: Standard FOR loop
- **WHEN** compiling `FOR I, 1, 10 ... NEXT`
- **THEN** `For` initializes `I=1`, caches `end=10`, `step=1`; `Next` increments and loops while `I < 10`

#### Scenario: FOR with negative step
- **WHEN** compiling `FOR I, 10, 1, -1 ... NEXT`
- **THEN** `step=-1` cached; loop condition is `I > 1`

#### Scenario: FOR with zero step never enters body
- **WHEN** compiling `FOR I, 1, 10, 0 ... NEXT`
- **THEN** loop body is skipped entirely (Emuera semantics)

### Requirement: WHILE/WEND compiles to WHILE opcode
The compiler SHALL emit `Instruction.While` (evaluate condition, branch to end label on false) with a `Jump` back to condition at block end.

#### Scenario: WHILE loop
- **WHEN** compiling `WHILE A < 5 ... WEND`
- **THEN** `While` checks condition each iteration; `Jump` at WEND returns to check

### Requirement: REPEAT/REND compiles to FOR/NEXT with COUNT
The compiler SHALL emit `Instruction.For` using `COUNT` as implicit counter, `Instruction.Next` stepping `COUNT`.

#### Scenario: REPEAT loop
- **WHEN** compiling `REPEAT 3 ... REND`
- **THEN** loop runs exactly 3 times with `COUNT` = 1, 2, 3

### Requirement: CALL/RETURN compiles to CALL/RETURN opcodes
The compiler SHALL emit `Instruction.Call` for `CALL` (push frame, bind args, jump to callee) and `Instruction.Return` for `RETURN` (pop frame, propagate return value to caller's target cell).

#### Scenario: CALL with return value capture
- **WHEN** compiling `SET X, CALL MYFUNC(1)`
- **THEN** `Call` targets `MYFUNC`, return stored in `X` via `returnTargetCell`

#### Scenario: RETURN with value
- **WHEN** compiling `RETURN 42`
- **THEN** `Return` carries `Operand.Const(42)`; caller receives in target cell

#### Scenario: RETURN without value
- **WHEN** compiling `RETURN`
- **THEN** `Return` has no value operand; caller receives `0` (Emuera semantics)

### Requirement: TRY/CATCH/ENDCATCH compiles to TRY/CATCH opcodes
The compiler SHALL emit `Instruction.Try` (push handler with catch/end labels) and `Instruction.Catch` (handler entry, skipped on success).

#### Scenario: TRY block with CATCH
- **WHEN** compiling `TRY ... CATCH ... ENDCATCH`
- **THEN** `Try` records catch/end labels; failed `Call` inside jumps to catch label

### Requirement: JUMP compiles to JUMP opcode
The compiler SHALL emit `Instruction.Jump` to the target label.

#### Scenario: Unconditional jump
- **WHEN** compiling `JUMP @LABEL`
- **THEN** `Jump` targets the label's word offset

### Requirement: PRINT/PRINTBUTTON/HTML_PRINT compile to output opcodes
The compiler SHALL emit `Instruction.Print`, `Instruction.PrintButton`, `Instruction.HtmlPrint` with evaluated argument operands.

#### Scenario: PRINT with multiple args
- **WHEN** compiling `PRINT "A=", A`
- **THEN** `Print` carries two evaluated operands

#### Scenario: PRINTBUTTON with label and value
- **WHEN** compiling `PRINTBUTTON "OK", @OK`
- **THEN** `PrintButton` carries label and target operands

#### Scenario: HTML_PRINT with text
- **WHEN** compiling `HTML_PRINT "<b>bold</b>"`
- **THEN** `HtmlPrint` carries evaluated text operand

### Requirement: SAVEDATA/LOADDATA compile to storage opcodes
The compiler SHALL emit `Instruction.SaveData` (fileName + value operands) and `Instruction.LoadData` (fileName + target cell).

#### Scenario: SAVEDATA
- **WHEN** compiling `SAVEDATA "slot", A, B`
- **THEN** `SaveData` carries fileName and two value operands

#### Scenario: LOADDATA
- **WHEN** compiling `LOADDATA "slot", X`
- **THEN** `LoadData` carries fileName and target cell `X`

### Requirement: GETTIME compiles to GETTIME opcode
The compiler SHALL emit `Instruction.GetTime` targeting the timestamp cell.

#### Scenario: GETTIME
- **WHEN** compiling `GETTIME T`
- **THEN** `GetTime` targets `T`'s cell

### Requirement: INPUT variants compile to input opcodes
The compiler SHALL emit `Instruction.Input`, `Instruction.TInput`, `Instruction.OneInput`, `Instruction.MenuInput`, `Instruction.NumInput` with correct operands (target, prompt, timeout, min, max).

#### Scenario: INPUT
- **WHEN** compiling `INPUT "Name?", NAME`
- **THEN** `Input` targets `NAME`, carries prompt operand

#### Scenario: TINPUT with timeout
- **WHEN** compiling `TINPUT 5, "Quick?", X`
- **THEN** `TInput` targets `X`, carries prompt and timeout=5

#### Scenario: ONEINPUT
- **WHEN** compiling `ONEINPUT KEY`
- **THEN** `OneInput` targets `KEY`

#### Scenario: MENUINPUT
- **WHEN** compiling `MENUINPUT CHOICE`
- **THEN** `MenuInput` targets `CHOICE`

#### Scenario: NUMINPUT with range
- **WHEN** compiling `NUMINPUT 1, 10, NUM`
- **THEN** `NumInput` targets `NUM`, carries min=1, max=10

### Requirement: CHARA_ADD/CHARA_DEL compile to chara opcodes
The compiler SHALL emit `Instruction.CharaAdd` (templateNo → target cell) and `Instruction.CharaDel` (charaNo).

#### Scenario: CHARA_ADD
- **WHEN** compiling `CHARA_ADD 3, NEW`
- **THEN** `CharaAdd` carries template=3, target=`NEW`

#### Scenario: CHARA_DEL
- **WHEN** compiling `CHARA_DEL 5`
- **THEN** `CharaDel` carries charaNo=5

### Requirement: QUIT compiles to QUIT opcode
The compiler SHALL emit `Instruction.Quit` (no operands) which signals `Execution.quit = true`.

#### Scenario: QUIT statement
- **WHEN** compiling `QUIT`
- **THEN** `Quit` instruction emitted; VM returns `Execution(quit=true)`

### Requirement: Labels emit as label markers for branch targets
The compiler SHALL call `FunctionBuilder.markLabel(name)` at each label position so `Jump`/`If`/`For`/`While`/`Try` operands resolve to correct word offsets.

#### Scenario: Label at function entry
- **WHEN** compiling `@FUNC ...`
- **THEN** `markLabel("FUNC")` called before first instruction

#### Scenario: Label inside function
- **WHEN** compiling `... @LOOP ... JUMP @LOOP`
- **THEN** `markLabel("LOOP")` at loop start; `Jump` targets that offset