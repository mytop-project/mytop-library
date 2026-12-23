package dev.droidtop.library.consoles

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DatabasesTest {
    @Test
    fun platformsAreReadInFileOrderWithLowerCaseExtensions() {
        val platforms = PlatformsDatabaseFile.parse(
            """{"platforms": [
                {"id": "psx", "name": "Sony PlayStation", "extensions": [".CHD", ".cue"], "retroArchCore": "swanstation"},
                {"id": "steam", "ownedBy": "store", "retroArchCore": ""}
            ]}""",
        )
        assertEquals(listOf("psx", "steam"), platforms.map { it.id })
        assertEquals(setOf(".chd", ".cue"), platforms[0].extensions)
        assertEquals("swanstation", platforms[0].retroArchCore)
        assertEquals("steam", platforms[1].displayName)
        assertNull(platforms[1].retroArchCore)
        assertFalse(platforms[1].canResolveFromFolder())
        assertFailsWith<IllegalStateException> { PlatformsDatabaseFile.parse("""{"platforms": []}""") }
    }

    @Test
    fun aStoreOwnedPlatformNeverResolvesFromAFolderWhateverTheCase() {
        fun def(ownedBy: String?) = ConsoleSystemDef("x", "X", setOf("x"), null, ownedBy)
        assertTrue(def(null).canResolveFromFolder())
        assertTrue(def("other").canResolveFromFolder())
        assertFalse(def("store").canResolveFromFolder())
        assertFalse(def("STORE").canResolveFromFolder())
    }

    @Test
    fun md5MatchesTheRfcVectors() {
        fun md5(text: String) = Md5().apply { update(text.encodeToByteArray()) }.hex()
        assertEquals("d41d8cd98f00b204e9800998ecf8427e", md5(""))
        assertEquals("900150983cd24fb0d6963f7d28e17f72", md5("abc"))
        assertEquals(
            "57edf4a22be3c955ac49da2e2107b67a",
            md5("12345678901234567890123456789012345678901234567890123456789012345678901234567890"),
        )
    }

    @Test
    fun biosFilesAreCheckedByNameAndByChecksum() {
        val bios = BiosDatabaseFile.parse(
            """{"systems": {"psx": {"name": "PlayStation", "files": [
                {"file": "bios/scph5501.bin", "md5": ["900150983CD24FB0D6963F7D28E17F72"]},
                {"file": "bios/wrong.bin", "md5": ["00000000000000000000000000000000"]},
                {"file": "bios/any.bin"},
                {"file": "bios/missing.bin", "md5": []}
            ]}}}""",
        )
        assertEquals(setOf("scph5501.bin", "wrong.bin", "any.bin", "missing.bin"), BiosDatabaseFile.fileNames(bios))
        val files = MemoryFiles(
            mapOf(
                "/games/bios/scph5501.bin" to "abc".encodeToByteArray(),
                "/games/bios/wrong.bin" to "abc".encodeToByteArray(),
                "/games/bios/any.bin" to ByteArray(3),
            ),
        )
        val status = BiosCheck.check(files, "/games/", bios.getValue("psx"))
        assertEquals(listOf(true, true, true, false), status.map { it.present })
        assertEquals(listOf(true, false, null, null), status.map { it.md5Ok })
    }
}
