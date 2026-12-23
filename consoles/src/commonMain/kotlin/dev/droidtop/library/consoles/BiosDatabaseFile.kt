package dev.droidtop.library.consoles

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/**
 * Per-system BIOS requirements: the EmuDeck-style "does this system have the firmware it needs" check. The data is
 * `bios-database.json` (mytop-project/droidtop-platforms, generated from Batocera's maintained BIOS registry,
 * batocera-systems: the md5/path data Batocera's own missing-bios checker runs on).
 *
 * A file path in the database is relative to a games root (Batocera's layout, `bios/scph5501.bin`), which matches
 * the ES-DE-style `<gamesRoot>/<system>/` ROM layout: the shared `bios` folder sits beside the system folders.
 */
data class BiosFileSpec(val file: String, val md5: List<String>)

/** What one system needs: its [files] and the system's [name] as the database gives it. */
data class SystemBiosSpec(val systemId: String, val name: String, val files: List<BiosFileSpec>)

/** One checked file: present on disk, and (when hashes are known) whether one matched. */
data class BiosFileStatus(val spec: BiosFileSpec, val present: Boolean, val md5Ok: Boolean?)

/** The format of `bios-database.json`: `{"systems": {"<systemId>": {"name", "files": [{"file", "md5": [...]}]}}}`. */
object BiosDatabaseFile {
    /** Every system in [text] by id, in file order. Throws when the text is not the format or has no system. */
    fun parse(text: String): Map<String, SystemBiosSpec> {
        val root = Json.parseToJsonElement(text).jsonObject.getValue("systems").jsonObject
        val result = LinkedHashMap<String, SystemBiosSpec>()
        for ((systemId, element) in root) {
            val system = element.jsonObject
            val files = system.getValue("files").jsonArray
            val specs = ArrayList<BiosFileSpec>(files.size)
            for (fileElement in files) {
                val entry = fileElement.jsonObject
                val md5s = (entry["md5"] as? JsonArray)?.map { it.stringContent().lowercase() } ?: emptyList()
                specs += BiosFileSpec(entry.requiredString("file"), md5s)
            }
            result[systemId] = SystemBiosSpec(systemId, system.optionalString("name") ?: systemId, specs)
        }
        check(result.isNotEmpty()) { "BIOS database has no systems" }
        return result
    }

    /** The check a program makes before replacing its copy with [text], without keeping anything. Returns the count. */
    fun validate(text: String): Int = parse(text).size

    /**
     * The file names (lower case, without their folder) of every BIOS image in [systems], for any system: a ROM walk
     * never makes one a game, so a PS2 BIOS dropped beside the games is not a game on Home (mytop-project/tracker#665).
     */
    fun fileNames(systems: Map<String, SystemBiosSpec>): Set<String> =
        systems.values.flatMapTo(HashSet()) { system -> system.files.map { it.file.substringAfterLast('/').lowercase() } }
}

/** Checks a system's BIOS files on disk. */
object BiosCheck {
    /**
     * Checks [spec]'s files under [gamesRoot]: present by name, plus an md5 check when the registry knows hashes (BIOS
     * files are small, so hashing them is cheap and catches the classic "right name, wrong dump" failure EmuDeck's own
     * checker exists for).
     */
    fun check(files: ConsoleFiles, gamesRoot: String, spec: SystemBiosSpec): List<BiosFileStatus> = spec.files.map { fileSpec ->
        val onDisk = ConsolePaths.join(gamesRoot, fileSpec.file)
        when {
            !files.isFile(onDisk) -> BiosFileStatus(fileSpec, present = false, md5Ok = null)
            fileSpec.md5.isEmpty() -> BiosFileStatus(fileSpec, present = true, md5Ok = null)
            else -> BiosFileStatus(fileSpec, present = true, md5Ok = md5Of(files, onDisk) in fileSpec.md5)
        }
    }

    /** The md5 of [path] as 32 lower-case hex digits. */
    fun md5Of(files: ConsoleFiles, path: String): String {
        val digest = Md5()
        files.read(path) { buffer, count -> digest.update(buffer, 0, count) }
        return digest.hex()
    }
}
