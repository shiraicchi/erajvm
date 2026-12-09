# Spec Delta

## Purpose

Handles Emuera input requests: INPUT (blocking line input), TINPUT (timed input), ONEINPUT (single key), MENU (button menu), NUMINPUT (numeric), with timeout handling and key/mouse processing, matching `Runtime/InputRequest.cs`, `EmueraConsole.cs` input handling, and emuera-tty's `frontend.rs`.

## ADDED Requirements

### Requirement: Input request types
The frontend SHALL support all Emuera input request types: `InputRequest` (base), `LineInputRequest` (INPUT), `TimedInputRequest` (TINPUT), `OneKeyInputRequest` (ONEINPUT), `MenuInputRequest` (MENU/PRINTBUTTON), `NumberInputRequest` (NUMINPUT).

#### Scenario: LINE INPUT blocks until Enter
- **WHEN** VM executes INPUT VAR
- **WHEN** frontend shows input prompt; waits for Enter
- **THEN** returns entered string to VM

#### Scenario: TINPUT times out
- **WHEN** TINPUT 5 VAR (5 sec timeout)
- **WHEN** no input for 5 seconds
- **THEN** returns empty/default; VM continues

#### Scenario: ONEINPUT returns single key
- **WHEN** ONEINPUT VAR
- **WHEN** user presses any key
- **THEN** returns key code immediately

#### Scenario: MENU returns button index
- **WHEN** PRINTBUTTON creates menu, MENU VAR
- **WHEN** user clicks button [2]
- **THEN** returns 2 to VM

### Requirement: Input timeout handling
The frontend SHALL manage timers for TINPUT and input request timeouts (configurable), cancelling on any input event.

#### Scenario: TINPUT cancelled by key press
- **WHEN** TINPUT 10 VAR, user presses key at 3s
- **THEN** timer cancelled; key processed as input

### Requirement: Key and mouse event processing
The frontend SHALL translate libGDX key/mouse events to Emuera input: character keys, function keys, arrows, Enter, Escape, mouse clicks on buttons/links.

#### Scenario: Mouse click on button
- **WHEN** user clicks [2] button
- **THEN** MENU input returns 2

#### Scenario: Mouse click on HTML link
- **WHEN** user clicks <A HREF="JUMP @X">Link</A>
- **THEN** triggers JUMP @X

### Requirement: Input history and completion
The frontend SHALL support input history (up/down arrows) and tab completion for INPUT line, per Emuera's console behavior.

#### Scenario: Up arrow shows previous input
- **WHEN** at INPUT prompt, press Up
- **THEN** shows last entered line

### Requirement: Input request cancellation
The frontend SHALL support cancelling pending input (e.g., on QUIT, error, or system menu open).

#### Scenario: QUIT cancels input
- **WHEN** INPUT pending, QUIT executed
- **THEN** input request cancelled; VM terminates