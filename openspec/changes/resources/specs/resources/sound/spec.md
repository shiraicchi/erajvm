# Spec Delta

## Purpose

Loads and plays sound resources: BGM (streaming music) and SE (sound effects) with volume, loop, fade, and channel management, matching `Sound.NAudio.cs` and `sound.rs`.

## ADDED Requirements

### Requirement: Sound loading from CSV
The system SHALL load SOUND.CSV mapping ID → file path (BGM/SE), load via libGDX `Music` (streaming) or `Sound` (short effects), and cache.

#### Scenario: BGM loaded as Music
- **WHEN** SOUND.CSV has "1,bgm.ogg" (type BGM)
- **THEN** Music instance created; streaming from disk

#### Scenario: SE loaded as Sound
- **WHEN** SOUND.CSV has "10,se.wav" (type SE)
- **THEN** Sound instance created; fully in memory

### Requirement: Playback control
The system SHALL support: `play(id)`, `stop(id)`, `stopAll()`, `setVolume(id, 0-1)`, `setLoop(id, bool)`, `fadeIn/out(id, duration)`.

#### Scenario: BGM loops
- **WHEN** PLAYBGM 1 (loop=true)
- **THEN** Music loops until stop

#### Scenario: SE plays once
- **WHEN** PLAYSE 10
- **THEN** Sound plays once; auto-stops

#### Scenario: Volume per channel
- **WHEN** SETBGMVOLUME 50
- **THEN** BGM channel volume = 0.5

#### Scenario: Fade in/out
- **WHEN** FADEBGM 1, 2000 (2 sec fade in)
- **THEN** volume ramps 0→1 over 2 seconds

### Requirement: Multiple simultaneous SE
The system SHALL support multiple concurrent SE playback (separate channels/voices), with configurable max voices.

#### Scenario: Multiple SE overlap
- **WHEN** PLAYSE 10, PLAYSE 11 rapidly
- **THEN** both play simultaneously

### Requirement: Sound disposal
All Music/Sound instances SHALL be disposed on exit.

#### Scenario: Clean disposal
- **WHEN** application exits
- **THEN** all Music.stop(), Sound.dispose() called