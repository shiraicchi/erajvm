# TEMPORARY_DIFFERENCES

Tasks marked `[x]` in `openspec/changes/core-vm-interpreter/tasks.md` whose
behaviour currently stops at a **seam, a stub, or a partial result**. Every entry
here is work that is *done as far as its own task text goes* but is not yet the
full Emuera.EM behaviour its spec scenario asks for.

This file is a progress-tracking list, not a design record. Update it as work
lands: when the real implementation replaces a seam, move the row's remainder
into `doc/differences.md` only if the final behaviour deliberately differs from
Emuera, otherwise delete the row. Rows are removed, not archived, so a clean file
means no known stubs remain.

> Distinct from `doc/differences.md`: that file records *deliberate* differences
> from Emuera with their reasons. This one records *unfinished* behaviour.
> Rows for work not yet started (2.16, 2.17) are listed in advance because their
> task text or their dependencies already settle what they will be.

## How an entry is written

Each row names the task, what exists today (with the seam's location), what is
missing for the spec's THEN clause, and which later task closes it.

| Task | Current state | Missing for the spec | Closed by |
| --- | --- | --- | --- |
| 2.12 | PRINT/PRINTBUTTON/HTML_PRINT evaluate their operands and hand them to a `ConsoleOutput` fun interface (`Vm.kt:47`, `Vm.kt:101`); dispatch at `Vm.kt:263`, `Vm.kt:271`, `Vm.kt:282`. | Nothing consumes it by default — no console model, no styled segments, no buttons that only exist since the last input, no HTML tag parsing (DIV/SPAN/IMG); the spec's THEN asks for parsed-and-rendered tags. | console/frontend change (not in this change's tasks) |
| 2.13 | SAVEDATA/LOADDATA evaluate their operands and call `SaveWrite`/`SaveRead` fun interfaces (`Vm.kt:56`, `Vm.kt:65`; no-op defaults `Vm.kt:102`, `Vm.kt:103`); dispatch at `Vm.kt:290`, `Vm.kt:302`. | No file is written or read by default: no `ERASAV` header, no binary or text format, no byte-compatibility to check against Emuera's output. The spec's THEN asks for Emuera-format serialization to/from the file. | 7.4 (save-format spec: `specs/vm/save-format/spec.md`) |
| 2.14 | GETTIME packs `YYYYMMDDHHMMSSmmm` into one long and writes the target cell (`Vm.kt:314`). | Emuera also sets `RESULT:0` (numeric) and `RESULTS:0` (formatted string); the variable system does not exist yet, so only the packed value lands. | 3.x variable system |
| 2.15 | QUIT returns from the executor with `Execution.quit = true` (`Vm.kt:332`), leaving the run's cells as they were. | No consumer: `Process.SystemProc`'s state machine (return to title, quit the game) is not implemented. | game-flow/system-proc change (not in this change's tasks) |
| 2.16 | Not started — the opcodes exist (`Instruction.CharaAdd`/`CharaDel`, dispatched no further than the "not implemented" error). | The task's own text says "delegate to variable system", which is group 3: no `CharacterData`, no `ADDCHARA`/`DELCHARA` semantics, no NOITEM/`NAME` checks. Will land as a seam like 2.12/2.13, or for real once 3.2/3.4/3.7 do. | 3.7 (variable-system spec) |
| 2.17 | Not started — opcode coverage is hand-built unit tests (`VmStatementTest` etc.), not `TEST.ERB` itself. | Running `sample/ERB/TEST.ERB` needs an ERB loader, `CALL CHECK`/`CALL CHECKS`, and a frontend that can show `OK`/`NG`; none exist yet and no task in this change provides them. | parser-loader change (not in this change's tasks) |
| 2.6 | CALL resolves the name and binds arguments to the callee's leading cells (`Vm.kt:209`). | No ARG/LOCAL_ variables, no type or count check against the callee's declaration, no `#FUNCTION` argument semantics. | 3.x + 4.3 |
| 2.10 | RETURN produces `Execution.lastReturnValue` (`Vm.kt:239`). | Nothing reads it yet — the call-expression that would consume a callee's return value does not exist. | 4.4 |

## Rules for keeping this honest

- A row is added only when a task's `[x]` hides a stub, and it states the task's
  own wording ("stub for now", "delegate to …") where that wording exists.
- A row is deleted when the real implementation lands — it does not move to
  `doc/differences.md` unless the final behaviour deliberately differs.
- Marking a task `[x]` while its row above is unresolved is allowed only when the
  task's own text defers the remainder; the row is the record of that deferral.