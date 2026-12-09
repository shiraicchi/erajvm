# Spec Delta

## Purpose

Renders the Emuera settings window (ConfigDialog) with 8 tabs, groups, fields using config/settings-model, handling user input, validation, and config persistence, matching `UI/Framework/Forms/ConfigDialog.cs` + `.Designer.cs` and emuera-tty's `tty/gamecfg.rs`.

## ADDED Requirements

### Requirement: Settings window tabs
The window SHALL render 8 tabs: General, Display, Sound, Input, Game, System, Compatibility, Advanced — with Japanese/English labels.

#### Scenario: Tab switching works
- **WHEN** user clicks "Display" tab
- **THEN** Display tab fields shown; General hidden

### Requirement: Field rendering per input type
Each field SHALL render appropriate widget: slider (int with range), checkbox (bool), dropdown (enum), text field (string/path), file picker (path with browse button), color picker (color).

#### Scenario: Slider for volume
- **WHEN** SOUND_VOLUME field (0-100)
- **THEN** renders horizontal slider; drag updates value live

#### Scenario: Dropdown for font
- **WHEN** FONT_NAME field
- **THEN** renders dropdown with system font list

#### Scenario: File picker for path
- **WHEN** GAME_DATA_PATH field
- **THEN** renders text field + "Browse" button; opens native file dialog

### Requirement: Validation and error display
Fields SHALL validate on change (per field validators); invalid fields highlighted with tooltip/error message.

#### Scenario: Invalid path shows error
- **WHEN** user enters non-existent path
- **THEN** field red border; tooltip "Path does not exist"

### Requirement: Apply/OK/Cancel/Reset buttons
Window SHALL have: OK (save + close), Apply (save, stay open), Cancel (discard, close), Reset (restore defaults).

#### Scenario: Apply saves to config runtime
- **WHEN** user clicks Apply
- **THEN** config runtime updated; observers notified; file written

#### Scenario: Cancel discards changes
- **WHEN** user changes value, clicks Cancel
- **THEN** config runtime unchanged; field shows original value

### Requirement: Settings persistence
On OK/Apply, changed config SHALL be written to user config file (app data dir) with correct encoding.

#### Scenario: Config file written
- **WHEN** OK clicked after changing WINDOW_WIDTH
- **THEN** user config file contains "WINDOW_WIDTH=1024"

### Requirement: Window geometry persistence
Window position/size SHALL be remembered per user (saved in config).

#### Scenario: Window position restored
- **WHEN** settings window reopened
- **THEN** appears at last position/size