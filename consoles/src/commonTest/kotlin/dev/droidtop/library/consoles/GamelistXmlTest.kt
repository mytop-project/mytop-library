package dev.droidtop.library.consoles

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Moved from droidtop's library-core GamelistXmlTest, reading through this library's own XML reader. */
class GamelistXmlTest {
    @Test
    fun fileImportKeepsGameOrderAndInterpretsGamelistMetadata() {
        val xml = """
            <?xml version="1.0"?>
            <!-- written by a scraper -->
            <gameList>
              <folder><path>./Extras</path><name>Extras</name></folder>
              <game id="1" source="Scraper &gt; x">
                <path> ./First.chd </path>
                <name> First &amp; Second </name>
                <desc><![CDATA[Arcade <classic>]]></desc>
                <rating>0.75</rating>
                <releasedate>19930101T000000</releasedate>
                <developer>Studio</developer>
                <publisher>Label</publisher>
                <genre>Action</genre>
                <players>1-2</players>
                <favorite>TRUE</favorite>
                <completed>true</completed>
                <image> ./media/first.png </image>
                <video>./media/first.mp4</video>
                <marquee/>
              </game>
              <game><name>Missing path</name></game>
              <game>
                <path>./Second.chd</path>
                <name>unknown</name>
                <rating>0</rating>
                <releasedate>19700101T000000</releasedate>
                <favorite>yes</favorite>
                <image> </image>
              </game>
            </gameList>
        """.trimIndent()

        val entries = GamelistXml.parseText(xml)

        assertEquals(
            listOf(
                GamelistXml.Entry(
                    path = "./First.chd", name = "First & Second", description = "Arcade <classic>", rating = 0.75f,
                    releaseDate = "19930101T000000", developer = "Studio", publisher = "Label", genre = "Action",
                    players = "1-2", favorite = true, completed = true, imagePath = "./media/first.png",
                    videoPath = "./media/first.mp4",
                ),
                GamelistXml.Entry(
                    path = "./Second.chd", name = null, description = null, rating = null, releaseDate = null,
                    developer = null, publisher = null, genre = null, players = null, favorite = false,
                    completed = false, imagePath = null, videoPath = null,
                ),
            ),
            entries,
        )
        assertEquals("/roms/psx/First.chd", GamelistXml.resolvePath("/roms/psx", entries.first().path))
        assertEquals("/elsewhere/x.chd", GamelistXml.resolvePath("/roms/psx", " /elsewhere/x.chd"))
    }

    @Test
    fun nonFiniteRatingsAreIgnoredAndAValidRatingStillImports() {
        val xml = "<gameList>" + listOf("Infinity", "1e999", "NaN", "0.75").mapIndexed { index, rating ->
            "<game><path>Game$index.chd</path><rating>$rating</rating></game>"
        }.joinToString("") + "</gameList>"

        assertEquals(listOf(null, null, null, 0.75f), GamelistXml.parseText(xml).map { it.rating })
    }

    @Test
    fun characterReferencesAndUnknownEntitiesAreReadAsWritten() {
        val xml = "<gameList><game><path>a.zip</path><name>Pok&#233;mon &#x2605; &nbsp;</name></game></gameList>"
        assertEquals("Pok\u00e9mon \u2605 &nbsp;", GamelistXml.parseText(xml).single().name)
    }

    @Test
    fun aDocumentWhoseTagsDoNotNestIsRefused() {
        assertFailsWith<IllegalArgumentException> { GamelistXml.parseText("<gameList><game><path>a.chd</path></game><game></gameList>") }
        assertFailsWith<IllegalArgumentException> { GamelistXml.parseText("<gameList><game><path>a.chd</path></game>") }
        assertFailsWith<IllegalArgumentException> { GamelistXml.parseText("<gameList><game") }
    }
}
