# EraJVM

> - Written with an AI (Claude), not audited.
> - It is not affiliated with Emuera, Emuera-EM/EE, eratohoTW or AnonTW.
>   Where behaviour was copied, it was by reading
>   [EvilMask's emuera.em](https://gitlab.com/EvilMask/emuera.em) source for
>   reference; no code from it is included.
>   Porting reference: [emuera-tty](https://github.com/astartes-gaming/emuera-tty),
>   itself a terminal Emuera port/reimplementation — its architecture docs and
>   headless conventions are useful cross-checks, but no code is taken from it either.
> - No game files are included. You need your own copy of the game you want to play.

A from-scratch Kotlin/JVM reimplementation of the **Emuera** ERB engine that
runs era games on the JVM: a desktop GUI frontend (libGDX/LWJGL3) and a
headless mode that prints output to stdout and reads input from stdin.

The goal is script semantics, config handling and save files that behave like
Emuera.EM — a game that runs in Emuera should run here, and saves should be
portable both ways.

## State

**Starting.** EraJVM is an incomplete port: nothing implemented, nothing run,
everything to be done.
