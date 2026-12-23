# mytop-library

Shared code for droidtop, Pythia, Enginehost and droidtop-agent: the library's record model, ids and the store-id grammar, the same-game and cross-device keys, merge rules, the change log, and the library index.

One of the shared libraries of mytop-project/tracker#867, in the split the owner approved on 2026-11-21
(mytop-project/tracker#960, step 1.0). Where its code comes from: split out of mytop-games.

**Shared code with versions, not releases** (owner, 2026-11-21: "these libraries aren't standalone… They're shared
code", then "we still make pinned versions, we just don't make releases. We can build them for testing and stuff, we
wanna be able to use versioning"). Programs pin a version tag (vX.Y.Z). CI here builds and tests the library and
builds the programs that pin it against each change; it publishes no releases or release builds.

- **Platform-neutral:** no Android-only code; an Android adapter, where one is needed, is a separate, marked module.
  The programs also target mobile Linux.
- **Replace in place:** code moves here in the change that deletes the copy it replaces in a program.
- Licence: GPL-3.0 (see `LICENSE`).

| Module | Holds |
|---|---|
| [`:systems`](systems) | `SystemID` and its ES-DE mapping, `MagicNumber`, and the ScreenScraper and TheGamesDB system-id tables. Plain JVM |
| [`:language`](language) | `GameLanguage`. Plain JVM |
| [`:consoles`](consoles) | Retro systems: `ConsoleSystemDef`, the platforms and BIOS database formats (`PlatformsDatabaseFile`, `BiosDatabaseFile`), the BIOS check (`BiosCheck`, `Md5`), the system-folder walk (`SystemFolderWalk`), the emulator precedence rule (`EmulatorPrecedence`), built-in platform seeding (`BuiltInPlatforms`), the core-file check (`ElfCheck`) and the gamelist.xml reader (`GamelistXml`). File access is the program's, through `ConsoleFiles` (`JavaFileConsoleFiles` on the JVM). Common Kotlin: JVM and Kotlin/Native (linuxX64, linuxArm64, mingwX64) |

The record model, store-id grammar and merge rules are still in droidtop's `:library-core` (the library-split session's
audit lists them); they move here next.

## Build and test

```bash
./gradlew check
scripts/check-api-compat.sh
```

Public API compatibility works as in mytop-input: `<module>/api/<module>.api` is checked in, `./gradlew apiDump` rewrites it.
