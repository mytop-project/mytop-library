package dev.droidtop.library.consoles

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject

/**
 * The format of `platforms-database.json` (mytop-project/droidtop-platforms, generated from ES-DE's es_systems.xml;
 * droidtop docs/SPEC.md 7e2): `{"platforms": [{"id", "name", "extensions": [...], "retroArchCore", "ownedBy"}]}`.
 * Reading only: where the file comes from (a bundled seed, a refreshed copy) and caching are the program's.
 */
object PlatformsDatabaseFile {
    /** The platforms in [text], in file order. Throws when the text is not the format or has no platform. */
    fun parse(text: String): List<ConsoleSystemDef> {
        val platforms = Json.parseToJsonElement(text).jsonObject.getValue("platforms").jsonArray
        val result = ArrayList<ConsoleSystemDef>(platforms.size)
        for (element in platforms) {
            val platform = element.jsonObject
            val id = platform.requiredString("id")
            val extensions = (platform["extensions"] as? JsonArray)?.let { array ->
                buildSet { for (value in array) add(value.stringContent().lowercase()) }
            } ?: emptySet()
            result += ConsoleSystemDef(
                id = id,
                displayName = platform.optionalString("name") ?: id,
                extensions = extensions,
                retroArchCore = platform.optionalString("retroArchCore")?.ifEmpty { null },
                ownedBy = platform.optionalString("ownedBy")?.ifEmpty { null },
            )
        }
        check(result.isNotEmpty()) { "Platforms database has no platforms" }
        return result
    }

    /** The check a program makes before replacing its copy with [text], without keeping anything. Returns the count. */
    fun validate(text: String): Int = parse(text).size
}

// The JSON reading rules every database of this module shares: a string field may also be a number or a boolean
// (read as its text); an absent field or JSON null is no value.

internal fun kotlinx.serialization.json.JsonElement.stringContent(): String =
    (this as? JsonPrimitive)?.takeIf { it !is kotlinx.serialization.json.JsonNull }?.content
        ?: throw IllegalArgumentException("Expected a string, found $this")

internal fun JsonObject.requiredString(key: String): String =
    (this[key] ?: throw IllegalArgumentException("No value for $key")).stringContent()

internal fun JsonObject.optionalString(key: String): String? =
    (this[key] as? JsonPrimitive)?.takeIf { it !is kotlinx.serialization.json.JsonNull }?.content
