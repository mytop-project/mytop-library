package dev.droidtop.library.consoles

/**
 * How a program's editable platform store takes in the platforms database's built-ins: on a fresh store every one;
 * afterwards only platforms a later database refresh adds, once each. The ids already offered are remembered, so a
 * built-in the person deleted stays deleted, and a row they edited is never overwritten by a refresh.
 */
object BuiltInPlatforms {
    /** What to do: [insert] these rows, then remember [offered] (null: nothing new to remember). */
    class Seed(val insert: List<ConsoleSystemDef>, val offered: Set<String>?)

    /**
     * [builtIns] is the platforms database; [offered] the ids remembered from earlier seeds (null when the store has
     * never been seeded by this rule); [existingIds] the ids the store holds now. A store that predates the record but
     * already has rows counts everything built in as offered (some of it may have been deleted on purpose).
     */
    fun seed(builtIns: List<ConsoleSystemDef>, offered: Set<String>?, existingIds: Set<String>): Seed {
        if (offered == null) {
            return Seed(if (existingIds.isEmpty()) builtIns else emptyList(), builtIns.mapTo(HashSet()) { it.id })
        }
        val fresh = builtIns.filter { it.id !in offered }
        if (fresh.isEmpty()) return Seed(emptyList(), null)
        return Seed(fresh.filter { it.id !in existingIds }, offered + fresh.map { it.id })
    }
}
