package dev.droidtop.library.consoles

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Game choice, then system choice, then the global default program, then the first installed candidate. */
class EmulatorPrecedenceTest {
    private data class Emu(val id: String, val name: String, val app: String)

    private val key = object : EmulatorKey<Emu> {
        override fun id(candidate: Emu) = candidate.id
        override fun name(candidate: Emu) = candidate.name
        override fun app(candidate: Emu) = candidate.app
    }
    private val standalone = Emu("sys-standalone", "Standalone Emu", "org.example.standalone")
    private val retro = Emu("retroarch-sys", "RetroArch", "com.retroarch")
    private val other = Emu("sys-other", "Other Emu", "org.example.other")
    private val candidates = listOf(standalone, retro, other)

    @Test
    fun eachLevelAnswersInOrder() {
        assertNull(EmulatorPrecedence.resolve(emptyList(), key, "RetroArch", "x", "com.retroarch"))
        assertEquals(EmulatorPick(standalone, EmulatorSource.AUTOMATIC), EmulatorPrecedence.resolve(candidates, key, null, null, null))
        assertEquals(EmulatorPick(retro, EmulatorSource.GLOBAL), EmulatorPrecedence.resolve(candidates, key, null, null, "com.retroarch"))
        assertEquals(EmulatorPick(standalone, EmulatorSource.AUTOMATIC), EmulatorPrecedence.resolve(candidates, key, null, null, "not.installed"))
        assertEquals(EmulatorPick(other, EmulatorSource.SYSTEM), EmulatorPrecedence.resolve(candidates, key, null, "sys-other", "com.retroarch"))
        assertEquals(EmulatorPick(retro, EmulatorSource.GLOBAL), EmulatorPrecedence.resolve(candidates, key, null, "uninstalled", "com.retroarch"))
        // A game's choice may be the name a person typed, in any case.
        assertEquals(EmulatorPick(retro, EmulatorSource.GAME), EmulatorPrecedence.resolve(candidates, key, " retroarch ", "sys-other", null))
        assertEquals(EmulatorPick(other, EmulatorSource.SYSTEM), EmulatorPrecedence.resolve(candidates, key, "Gone Emu", "sys-other", null))
    }

    @Test
    fun aWholeCoreIsOneWhoseSectionTableEndsInsideTheFile() {
        val header = ByteArray(64).also {
            it[0] = 0x7F; it[1] = 'E'.code.toByte(); it[2] = 'L'.code.toByte(); it[3] = 'F'.code.toByte(); it[4] = 2
            it[0x29] = 0x10 // e_shoff = 0x1000
            it[0x3A] = 64 // e_shentsize
            it[0x3C] = 10 // e_shnum
        }
        assertTrue(ElfCheck.whole(header, 0x1000L + 640))
        assertFalse(ElfCheck.whole(header, 0x1000L))
        assertFalse(ElfCheck.whole("PK".encodeToByteArray() + ByteArray(62), 1_000_000))
    }

    @Test
    fun builtInsAreOfferedOnceSoADeletedOneStaysDeleted() {
        fun def(id: String) = ConsoleSystemDef(id, id, emptySet(), null)
        val builtIns = listOf(def("a"), def("b"))
        val fresh = BuiltInPlatforms.seed(builtIns, null, emptySet())
        assertEquals(listOf("a", "b"), fresh.insert.map { it.id })
        assertEquals(setOf("a", "b"), fresh.offered)
        val older = BuiltInPlatforms.seed(builtIns, null, setOf("a"))
        assertEquals(emptyList(), older.insert)
        assertEquals(setOf("a", "b"), older.offered)
        val nothingNew = BuiltInPlatforms.seed(builtIns, setOf("a", "b"), setOf("a"))
        assertEquals(emptyList(), nothingNew.insert)
        assertNull(nothingNew.offered)
        val refreshed = BuiltInPlatforms.seed(builtIns + def("c") + def("d"), setOf("a", "b"), setOf("a", "d"))
        assertEquals(listOf("c"), refreshed.insert.map { it.id })
        assertEquals(setOf("a", "b", "c", "d"), refreshed.offered)
    }
}
