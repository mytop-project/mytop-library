package dev.droidtop.library.consoles

/**
 * One console platform: what the platforms database ([PlatformsDatabaseFile], `platforms-database.json` in
 * mytop-project/droidtop-platforms) says about it, and what a program's own platform store keeps.
 *
 * The data is generated from the open-source ES-DE project's own es_systems.xml (MIT-licensed) -- system id,
 * display name and accepted ROM extensions are ES-DE's real data, not hand-typed. [retroArchCore], where present,
 * is parsed from that file's first `%CORE_RETROARCH%/<core>_libretro.so` command entry: ES-DE's own name for the
 * Linux build of that libretro core, usually (not always) the base name RetroArch Android ships as
 * `<core>_libretro_android.so`. Many systems have none: they are standalone-emulator-only (MAME, Dolphin, PCSX2...).
 */
data class ConsoleSystemDef(
    val id: String,
    val displayName: String,
    val extensions: Set<String>,
    val retroArchCore: String?,
    /** Discovery integration which owns this platform, when applicable. */
    val ownedBy: String? = null,
)

/** Store libraries come from their integration, never folder-name inference. */
fun ConsoleSystemDef.canResolveFromFolder(): Boolean = !ownedBy.equals("store", ignoreCase = true)
