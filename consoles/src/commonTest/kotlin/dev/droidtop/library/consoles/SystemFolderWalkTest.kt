package dev.droidtop.library.consoles

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SystemFolderWalkTest {
    private val psx = ConsoleSystemDef("psx", "PlayStation", setOf(".chd"), null)
    private val snes = ConsoleSystemDef("snes", "SNES", setOf(".sfc"), null)
    private val steam = ConsoleSystemDef("steam", "Steam", emptySet(), null, ownedBy = "store")
    private val systems = listOf(psx, snes, steam).associateBy { it.id }
    private val one = byteArrayOf(1)

    private val files = MemoryFiles(
        mapOf(
            "/g/roms/psx/a.chd" to one,
            "/g/snes/b.sfc" to one,
            "/g/.hidden/psx/c.chd" to one,
            "/g/deep/er/psx/d.chd" to one,
            "/g/mine/e.chd" to one,
            "/g/steam/f.exe" to one,
        ),
    )

    private fun rules(assigned: Map<String, String> = emptyMap()) = object : SystemFolderRules {
        override fun skipReason(path: String, name: String) = if (name.startsWith(".")) "it is a hidden folder" else null
        override fun systemFor(path: String, name: String) = systems[name]?.takeIf { it.canResolveFromFolder() }
        override fun assigned() = assigned
    }

    @Test
    fun systemFoldersAreFoundTwoLevelsDownAndAssignedOnesAnywhere() {
        val result = SystemFolderWalk.under(files, "/g", systems, rules(mapOf("/g/mine" to "psx", "/elsewhere/x" to "snes")))
        assertEquals(
            listOf("/g/roms/psx" to psx, "/g/snes" to snes, "/g/mine" to psx),
            result.found,
        )
        assertEquals(listOf("/g/.hidden" to "it is a hidden folder"), result.skipped)
    }

    @Test
    fun aPathIsPlacedInTheSystemFolderTheWalkWouldFind() {
        val rules = rules(mapOf("/g/mine" to "psx"))
        assertEquals(Triple("/g", "/g/roms/psx", psx), SystemFolderWalk.systemFolderFor(files, listOf("/g"), "/g/roms/psx/a.chd", systems, rules))
        assertEquals(Triple("/g", "/g/mine", psx), SystemFolderWalk.systemFolderFor(files, listOf("/g"), "/g/mine/e.chd", systems, rules))
        assertNull(SystemFolderWalk.systemFolderFor(files, listOf("/g"), "/g/.hidden/psx/c.chd", systems, rules))
        assertNull(SystemFolderWalk.systemFolderFor(files, listOf("/g"), "/g/deep/er/psx/d.chd", systems, rules))
        assertNull(SystemFolderWalk.systemFolderFor(files, listOf("/g"), "/other/a.chd", systems, rules))
    }
}
