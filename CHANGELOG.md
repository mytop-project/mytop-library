# Changelog

All notable changes to mytop-library. Versions follow [Semantic Versioning](https://semver.org/)
(in 0.x, only a new minor version may break the API; CI enforces it).

## [0.1.1]

### Added
- `:consoles` (mytop-project/tracker#1002, Design B step B1): the pure retro-systems logic of droidtop's
  `:library-core` `consoles/` and `imports/GamelistXmlReader`, as common Kotlin for the JVM and Kotlin/Native:
  `ConsoleSystemDef`, `PlatformsDatabaseFile`, `BiosDatabaseFile`, `BiosCheck`, `Md5`, `SystemFolderWalk` with
  `SystemFolderRules`, `EmulatorPrecedence` with `EmulatorKey`, `EmulatorPick` and `EmulatorSource`, `BuiltInPlatforms`,
  `ElfCheck`, `GamelistXml` (with its own small XML reader) and `ConsoleFiles` (`JavaFileConsoleFiles` on the JVM).
  Tests moved with them.

### Changed
- Release qualified unstable, testing and stable source from their matching branches; preserve existing version tags.

## [0.1.0]

### Added
- The Gradle build, tests and public-API check (`apiCheck`), the same as mytop-input's.
- `:systems`: `SystemID` (the ROM-detection system ids and their mapping to ES-DE's console ids), `MagicNumber`,
  `ScreenScraperSystemIds` and `TheGamesDbSystemIds` (the scraper services' numeric id for each system), moved unchanged from
  droidtop's `:library-core` (packages `dev.droidtop.library.romdetect` and `.scraper`). Plain JVM. Two test classes moved with them.
- `:language`: `GameLanguage` (a game's languages and their locale matching), moved unchanged from `:library-core`
  (package `dev.droidtop.library`), with `GameLanguageTest`.
