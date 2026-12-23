package dev.droidtop.library.consoles

/**
 * What a program decides about one folder during [SystemFolderWalk]: its own prune rules, the system a folder is,
 * and the folders the person assigned a system to by hand.
 */
interface SystemFolderRules {
    /** Why [path] (a folder named [name]) is not looked into at all, or null when it may be. */
    fun skipReason(path: String, name: String): String?

    /** The system [path] (a folder named [name]) is, or null when it is not a system folder. */
    fun systemFor(path: String, name: String): ConsoleSystemDef?

    /** Every folder the person assigned a system to, by its whole path, and the system id. */
    fun assigned(): Map<String, String>
}

/**
 * Where the console system folders are: the one walk that answers it, for a library scan, a Console systems page,
 * "Scrape all systems" and the orphaned-media check alike (droidtop UI pass 2026-09-24, H6: walks of one level each
 * found nothing in a `<root>/roms/<system>` library).
 */
object SystemFolderWalk {
    /**
     * How deep below a root a system folder is looked for. A real root is often a person's whole library, stores and
     * ROMs side by side, with the ROMs at `<root>/roms/<system>`. Not deeper, deliberately: platform ids are ordinary
     * words (`android`, `pc`, `windows`, `flash`), and a folder three levels down is inside a game, where a subfolder
     * named like a platform would invent a system that does not exist. A folder the person assigned counts wherever
     * it sits.
     */
    const val MAX_DEPTH = 2

    /** The system folders found under one root, and the folders the walk refused, with why. */
    class Result(val found: List<Pair<String, ConsoleSystemDef>>, val skipped: List<Pair<String, String>>)

    /** Every console system folder under [root]. */
    fun under(files: ConsoleFiles, root: String, systemsById: Map<String, ConsoleSystemDef>, rules: SystemFolderRules): Result {
        val skipped = mutableListOf<Pair<String, String>>()
        val found = mutableListOf<Pair<String, ConsoleSystemDef>>()

        fun walk(folder: String, depth: Int) {
            val children = (files.list(folder) ?: emptyList()).filter { it.isDirectory }.sortedBy { it.name }
            for (child in children) {
                val reason = rules.skipReason(child.path, child.name)
                if (reason != null) {
                    skipped += child.path to reason
                    continue
                }
                val system = rules.systemFor(child.path, child.name)
                when {
                    // A system folder's contents are ROMs, so the search stops here and the scan takes over.
                    system != null -> found += child.path to system
                    depth < MAX_DEPTH -> walk(child.path, depth + 1)
                }
            }
        }

        walk(root, 1)
        val rootPrefix = root.trimEnd('/') + "/"
        for ((path, systemId) in rules.assigned()) {
            if (!path.startsWith(rootPrefix)) continue
            if (found.any { (folder, _) -> path == folder || path.startsWith("$folder/") }) continue
            val system = systemsById[systemId]?.takeIf { it.canResolveFromFolder() } ?: continue
            if (files.isDirectory(path)) found += path to system
        }
        return Result(found, skipped)
    }

    /**
     * The system folder a reported [path] is in, as [under] would have found it, without walking: the root above it,
     * the system folder and the system. Only the folders on the way from the root to [path] are asked, by the same
     * rules, so the answer is the walk's for this path. Null when the walk would not read [path] as part of a system.
     */
    fun systemFolderFor(
        files: ConsoleFiles,
        roots: List<String>,
        path: String,
        systemsById: Map<String, ConsoleSystemDef>,
        rules: SystemFolderRules,
    ): Triple<String, String, ConsoleSystemDef>? {
        val root = roots.filter { path.startsWith(it.trimEnd('/') + "/") }.maxByOrNull { it.length } ?: return null
        val names = path.removePrefix(root.trimEnd('/') + "/").split('/')
        var folder = root
        for ((index, name) in names.withIndex()) {
            if (index >= MAX_DEPTH) break
            folder = ConsolePaths.join(folder, name)
            // The path itself is a file when it is the last name: only folders can be system folders.
            if (index == names.size - 1 && !files.isDirectory(path)) break
            if (rules.skipReason(folder, name) != null) return null
            val system = rules.systemFor(folder, name)
            if (system != null) return Triple(root, folder, system)
        }
        for ((assigned, systemId) in rules.assigned()) {
            if (path != assigned && !path.startsWith("$assigned/")) continue
            val system = systemsById[systemId]?.takeIf { it.canResolveFromFolder() } ?: continue
            return Triple(root, assigned, system)
        }
        return null
    }
}
