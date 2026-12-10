# Deliberate differences from Emuera.EM / EE

Entries below record where EraJVM deliberately diverges from Emuera's
behaviour, with the reason. As per CLAUDE.md: bug-for-bug only where games
need it; everything else is a fix or an improvement, and saves must stay
byte-compatible both ways.

## vm/variable-system

### A read outside an array returns the type's default instead of erroring

**What differs:** reading past the end of an array (or at a negative index)
yields `0` or `""`, where Emuera raises `IndexOutOfRangeException` — its tokens
index their arrays directly, and its process loop turns that into a script
error. Writes still fail exactly as Emuera's `CheckElement` bounds check does,
so an out-of-range index can never write where it should not.

**Reason:** EraJVM's documented choice on the read side (`VariableEvaluator`'s
`readIndex`, `CharacterVariables.intAt`): a game whose `VariableSize.CSV` sizes
an array differently sees the default rather than an error box, while the write
side stays strict so a bad index is still caught.

**Affected code:** `src/main/kotlin/erajvm/vm/VariableEvaluator.kt` —
`readIndex`, `builtinGetInt1D/2D/3D`, `getString`;
`src/main/kotlin/erajvm/vm/CharacterVariables.kt` — `intAt`, `stringAt`.

**Related test:** `VariableEvaluatorTest.aReadPastTheEndOfABuiltInArrayIsZero`,
`VariableEvaluatorTest.aReadPastTheEndOfACharacterArrayIsZero`,
`CharacterVariablesTest`'s out-of-range read tests.

## vm/regex-cache

### RegexEscape does not escape `]` or `}`

**What differs:** `RegexEscape("a b]{x}")` produces `a\ b]{x}`, whereas
.NET's `System.Text.RegularExpressions.Regex.Escape` would produce
`a\ b\]\{x\}`. Emuera's own `ESCAPE` function (verified against
`sample/ERB/TEST.ERB:14`) does not escape `]` or `}`.

**Reason:** EraJVM mirrors Emuera's actual behaviour, not pure .NET. The
sample game's `CALL CHECKS` expects `a\ b]\{x}`, so escaping `]`/`}`
would make `sample/ERB/TEST.ERB` fail. Java's `Pattern` treats `]` and `}`
as literals outside character classes anyway, so leaving them unescaped
changes nothing in matching.

**Affected code:** `src/main/kotlin/erajvm/vm/RegexCache.kt` —
`RegexEscape`, `RegexUnescape`.

**Related test:** `RegexCacheTest.regexEscapeMatchesDotNet` /
`regexUnescapeReversesEscape`.
