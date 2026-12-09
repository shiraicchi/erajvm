# Spec Delta

## Purpose

Implements the Emuera console model: scrollback buffer of styled lines, per-line segments (text, images, buttons), automatic `[N]` button generation, text wrapping with alignment, and line lifecycle (buttons live only since last input), matching `EmueraConsole.cs`, `PrintStringBuffer.cs`, `ButtonStringCreator.cs`, `ConsoleDisplayLine.cs`, `console.rs`, `tty.rs`.

## ADDED Requirements

### Requirement: Console buffer with scrollback
The frontend SHALL maintain a scrollback buffer of console lines, with configurable max lines (default 10000), supporting append, clear, and scroll operations.

#### Scenario: Line appended to buffer
- **WHEN** PRINT outputs "Hello"
- **THEN** buffer adds line with "Hello" segment; scrollback preserved

#### Scenario: Buffer truncates at max
- **WHEN** buffer at maxLines and new line added
- **THEN** oldest line removed; new line appended

### Requirement: Styled segments per line
Each console line SHALL contain a list of segments: `TextSegment(style, text)`, `ImageSegment(sprite)`, `ButtonSegment(id, label, target)`, `ShapeSegment(rect, color)`.

#### Scenario: Mixed segment line
- **WHEN** HTML_PRINT outputs "<DIV>Text<IMG=1></DIV>"
- **THEN** line has TextSegment + ImageSegment

### Requirement: Automatic [N] button generation
The frontend SHALL auto-generate `[1]` `[2]` ... buttons for menu options (PRINTBUTTON, SELECT case), positioned per Emuera's two-column layout rules, matching `ButtonStringCreator.cs`.

#### Scenario: Buttons created for menu
- **WHEN** PRINTBUTTON "Option A" "JUMP @A" executed 3 times
- **THEN** line shows "[1] Option A  [2] Option B  [3] Option C" with clickable buttons

#### Scenario: Buttons cleared after input
- **WHEN** user clicks button or types input
- **THEN** all auto-buttons since last input cleared; new buttons start at [1]

### Requirement: Text wrapping and alignment
The frontend SHALL wrap text at console width (configurable, default 80 half-width chars), with alignment (left, center, right) per line/style, matching Emuera's two-column width rules (half-width=1, full-width=2).

#### Scenario: Long line wraps
- **WHEN** line exceeds console width
- **THEN** wraps to next line; continuation indented per Emuera rules

#### Scenario: Full-width char counting
- **WHEN** line contains Japanese chars
- **THEN** each counts as width 2 for wrapping

### Requirement: Line height and spacing
Lines SHALL have configurable line height, paragraph spacing, and image inline layout (baseline alignment).

#### Scenario: Image inline with text
- **WHEN** ImageSegment in line
- **THEN** image baseline aligned with text; line height = max(text, image)