package dev.droidtop.library.consoles

/**
 * gamelist.xml: the interchange format every third-party scraper in this ecosystem writes (Skraper, Skyscraper, ARRM,
 * the EmulationStation family, ES-DE itself). A program ingests their output instead of owning scraper credentials
 * (droidtop docs/SPEC.md 7b, ES-DE data-level sync).
 *
 * Field set transcribed from ES-DE's MetaData.cpp GAME_METADATA table (name/desc/rating/releasedate/developer/
 * publisher/genre/players/favorite/completed), plus the classic EmulationStation media tags (`image`/`video`) that
 * ES-DE itself no longer writes but every external scraper still does. `<path>` is relative to the gamelist's own
 * folder (ES-DE's GamelistFileParser.cpp resolves it against the system's start path). ES-DE's own "unset" defaults
 * ("unknown", rating 0, the 1970 epoch date) are treated as absent, not imported as data.
 */
object GamelistXml {
    /** The file name of a system folder's gamelist. */
    const val FILE_NAME = "gamelist.xml"

    data class Entry(
        val path: String,
        val name: String?,
        val description: String?,
        val rating: Float?,
        val releaseDate: String?,
        val developer: String?,
        val publisher: String?,
        val genre: String?,
        val players: String?,
        val favorite: Boolean,
        val completed: Boolean,
        val imagePath: String?,
        val videoPath: String?,
    )

    /**
     * The XML events the reader needs, in the shape of an XML pull parser (`org.xmlpull.v1.XmlPullParser`'s
     * `next()`): [eventType] is one of [START_DOCUMENT], [END_DOCUMENT], [START_TAG], [END_TAG], [TEXT], with the
     * same numbers as XmlPullParser, so an Android program wraps its platform parser in a few lines. Text is
     * reported with entities and CDATA already resolved, adjacent pieces as one event.
     */
    interface Events {
        val eventType: Int
        val name: String?
        val text: String?
        fun next(): Int
    }

    const val START_DOCUMENT = 0
    const val END_DOCUMENT = 1
    const val START_TAG = 2
    const val END_TAG = 3
    const val TEXT = 4

    /** The games in a gamelist whose text is [xml], in file order, read by this library's own XML reader. */
    fun parseText(xml: String): List<Entry> = read(XmlText(xml))

    /** The games [events] report, in order. A `<game>` without a `<path>` is not a game. */
    fun read(events: Events): List<Entry> {
        val entries = mutableListOf<Entry>()
        var inGame = false
        var tag: String? = null
        val fields = mutableMapOf<String, String>()
        var event = events.eventType
        while (event != END_DOCUMENT) {
            when (event) {
                START_TAG -> {
                    if (events.name == "game") {
                        inGame = true
                        fields.clear()
                    } else if (inGame) {
                        tag = events.name
                    }
                }
                TEXT -> {
                    val current = tag
                    if (inGame && current != null) {
                        val text = events.text
                        if (!text.isNullOrBlank()) fields[current] = (fields[current] ?: "") + text
                    }
                }
                END_TAG -> {
                    when {
                        events.name == "game" -> {
                            inGame = false
                            fields["path"]?.let { entries += toEntry(it, fields) }
                        }
                        inGame -> tag = null
                    }
                }
            }
            event = events.next()
        }
        return entries
    }

    /** A gamelist-relative path (`./Game.chd`, `media/x.png`) as a path inside [systemFolder]; an absolute one as it is. */
    fun resolvePath(systemFolder: String, raw: String): String {
        val cleaned = raw.trim().removePrefix("./")
        return if (ConsolePaths.isAbsolute(cleaned)) cleaned else ConsolePaths.join(systemFolder, cleaned)
    }

    private fun toEntry(path: String, fields: Map<String, String>): Entry {
        fun value(key: String): String? = fields[key]?.trim()?.takeIf { it.isNotBlank() && it != "unknown" }
        val rating = value("rating")?.toFloatOrNull()?.takeIf { it.isFinite() && it > 0f }
        val releaseDate = value("releasedate")?.takeIf { !it.startsWith("19700101") }
        return Entry(
            path = path.trim(),
            name = value("name"),
            description = value("desc"),
            rating = rating,
            releaseDate = releaseDate,
            developer = value("developer"),
            publisher = value("publisher"),
            genre = value("genre"),
            players = value("players"),
            favorite = value("favorite")?.equals("true", ignoreCase = true) == true,
            completed = value("completed")?.equals("true", ignoreCase = true) == true,
            imagePath = value("image"),
            videoPath = value("video"),
        )
    }
}
