# Spec Delta

## Purpose

Provides compiled regex pattern caching for performance and compatibility, matching Emuera.EM's `Runtime/Utils/RegexFactory.cs` and emuera-tty's `regex.rs`, ensuring identical regex behavior (ECMAScript-compatible) and cache semantics.

## ADDED Requirements

### Requirement: Pattern compilation cache
The VM SHALL cache compiled regex patterns keyed by pattern string and options (IgnoreCase, Multiline, etc.), returning cached instance on repeated use, per `RegexFactory.cs` pattern dictionary.

#### Scenario: Repeated pattern returns cached instance
- **WHEN** script uses same regex pattern twice
- **THEN** second use returns cached compiled pattern; no recompilation

#### Scenario: Different options create separate cache entries
- **WHEN** pattern "test" used with IgnoreCase then without
- **THEN** two separate cached patterns stored

### Requirement: ECMAScript-compatible regex engine
The VM SHALL use a regex engine compatible with Emuera's .NET Regex (ECMAScript mode), supporting Emuera-era syntax: character classes, quantifiers, groups, backreferences, lookahead/lookbehind (where .NET supports), per `RegexFactory.cs` options.

#### Scenario: Basic pattern matching works
- **WHEN** pattern "\\d+" matches "123"
- **THEN** returns match success with correct capture groups

#### Scenario: Backreferences work
- **WHEN** pattern "(\\w+)\\s+\\1" matches "hello hello"
- **THEN** returns match with group 1 = "hello"

#### Scenario: Case-insensitive option works
- **WHEN** pattern "TEST" with IgnoreCase matches "test"
- **THEN** returns match success

### Requirement: Cache eviction/size limit
The VM SHALL limit cache size (matching Emuera's practical bounds) and evict LRU entries when limit exceeded, preventing unbounded memory growth from dynamic patterns.

#### Scenario: Cache evicts LRU on overflow
- **WHEN** cache at max size and new pattern compiled
- **THEN** least-recently-used pattern evicted; new pattern cached

### Requirement: Regex escape/unescape utilities
The VM SHALL provide `RegexEscape(string)` and `RegexUnescape(string)` matching .NET `Regex.Escape/Unescape` for dynamic pattern construction in scripts.

#### Scenario: Escape converts metacharacters
- **WHEN** RegexEscape("test.txt") called
- **THEN** returns "test\\.txt"

#### Scenario: Unescape reverses escape
- **WHEN** RegexUnescape("test\\.txt") called
- **THEN** returns "test.txt"