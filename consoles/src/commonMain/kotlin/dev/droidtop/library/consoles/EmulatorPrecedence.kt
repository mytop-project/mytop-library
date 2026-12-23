package dev.droidtop.library.consoles

/**
 * Where the emulator that will run a game was chosen. The order here is the order of precedence: a game's own
 * setting beats its system's, which beats the person's global default, which beats the program's own fallback.
 */
enum class EmulatorSource(val label: String) {
    GAME("set for this game"),
    SYSTEM("set for this system"),
    GLOBAL("your default emulator"),
    AUTOMATIC("the first installed emulator that can run it"),
}

/** The emulator that will run ([candidate]) and which level of settings it came from. */
data class EmulatorPick<T>(val candidate: T, val source: EmulatorSource)

/** What the precedence rules read of a program's own emulator type. */
interface EmulatorKey<T> {
    /** The id a system's stored choice names. */
    fun id(candidate: T): String

    /** The name a person sees, which a game's own setting may hold instead of the id. */
    fun name(candidate: T): String

    /** The emulator program (an Android package, a desktop runner) a global default names. */
    fun app(candidate: T): String
}

/**
 * The one rule that decides which emulator runs a game, for the launcher and for every screen that shows or edits
 * the choice, so what the screens say is what a launch does (droidtop docs/SPEC.md, "Launch resolution: keep the
 * default, expose it"; mytop-project/tracker#248).
 *
 * [candidates] are the installed emulators for the game's system, already in the program's preference order. A
 * choice naming something that is not in them (an emulator removed since it was chosen) is skipped and the next level
 * answers, so a stale choice never fails a launch.
 */
object EmulatorPrecedence {
    /**
     * [gameChoice] is the game's own setting, matched against an emulator's id and its name, because ES-DE's
     * `altemulator` holds the name a person typed ("RetroArch"), not an internal id. [systemChoiceId] is the system's
     * stored emulator id. [globalApp] is the global default emulator program: its first candidate wins, so one choice
     * ("RetroArch") applies to every system that program can run.
     */
    fun <T> resolve(
        candidates: List<T>,
        key: EmulatorKey<T>,
        gameChoice: String?,
        systemChoiceId: String?,
        globalApp: String?,
    ): EmulatorPick<T>? {
        matchGameChoice(candidates, key, gameChoice)?.let { return EmulatorPick(it, EmulatorSource.GAME) }
        return resolveWithoutGame(candidates, key, systemChoiceId, globalApp)
    }

    /** The candidate a game's own setting names, or null when it names none that is installed. */
    fun <T> matchGameChoice(candidates: List<T>, key: EmulatorKey<T>, gameChoice: String?): T? {
        val game = gameChoice?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return candidates.firstOrNull { key.id(it).equals(game, ignoreCase = true) || key.name(it).equals(game, ignoreCase = true) }
    }

    /** What applies to a system's games that have no setting of their own. */
    fun <T> resolveWithoutGame(
        candidates: List<T>,
        key: EmulatorKey<T>,
        systemChoiceId: String?,
        globalApp: String?,
    ): EmulatorPick<T>? {
        if (systemChoiceId != null) {
            candidates.firstOrNull { key.id(it) == systemChoiceId }?.let { return EmulatorPick(it, EmulatorSource.SYSTEM) }
        }
        if (globalApp != null) {
            candidates.firstOrNull { key.app(it) == globalApp }?.let { return EmulatorPick(it, EmulatorSource.GLOBAL) }
        }
        return candidates.firstOrNull()?.let { EmulatorPick(it, EmulatorSource.AUTOMATIC) }
    }
}
