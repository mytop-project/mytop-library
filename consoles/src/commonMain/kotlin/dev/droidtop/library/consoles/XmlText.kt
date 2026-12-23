package dev.droidtop.library.consoles

/**
 * A small XML reader over a whole document's text, reporting [GamelistXml.Events]: start and end tags (an empty
 * element `<a/>` as both), and text with the five named entities, numeric character references and CDATA resolved,
 * adjacent pieces merged into one event as an XML pull parser's `next()` does. The prolog, comments, processing
 * instructions and a DOCTYPE are skipped; attributes are read past and not reported. It checks that tags nest and
 * close (an end tag that is not the open element's, or an element left open at the end, throws
 * [IllegalArgumentException], as a pull parser refuses such a document) and validates nothing else: it is for
 * gamelist.xml and documents like it, on platforms with no XML parser of their own.
 */
internal class XmlText(private val xml: String) : GamelistXml.Events {
    private var pos = 0
    private var pendingEnd: String? = null
    private val open = ArrayDeque<String>()

    override var eventType: Int = GamelistXml.START_DOCUMENT
        private set
    override var name: String? = null
        private set
    override var text: String? = null
        private set

    override fun next(): Int {
        name = null
        text = null
        pendingEnd?.let { end ->
            pendingEnd = null
            name = end
            eventType = GamelistXml.END_TAG
            return eventType
        }
        val content = StringBuilder()
        var sawText = false
        while (pos < xml.length) {
            when {
                xml.startsWith("<![CDATA[", pos) -> {
                    val end = xml.indexOf("]]>", pos + 9).let { if (it < 0) xml.length else it }
                    content.append(xml, pos + 9, end)
                    pos = minOf(xml.length, end + 3)
                    sawText = true
                }
                xml[pos] == '<' -> {
                    if (sawText) break
                    when {
                        xml.startsWith("<!--", pos) -> pos = skipPast("-->", pos + 4)
                        xml.startsWith("<?", pos) -> pos = skipPast("?>", pos + 2)
                        xml.startsWith("<!", pos) -> pos = skipDeclaration(pos + 2)
                        xml.startsWith("</", pos) -> {
                            val close = xml.indexOf('>', pos).let { if (it < 0) xml.length else it }
                            val endName = xml.substring(pos + 2, close).trim()
                            require(close < xml.length) { "Unterminated end tag </$endName" }
                            val expected = open.removeLastOrNull()
                            require(endName == expected) {
                                if (expected == null) "End tag </$endName> with no open element" else "End tag </$endName> where </$expected> was expected"
                            }
                            name = endName
                            pos = close + 1
                            eventType = GamelistXml.END_TAG
                            return eventType
                        }
                        else -> return startTag()
                    }
                }
                xml[pos] == '&' -> {
                    pos = appendReference(content, pos)
                    sawText = true
                }
                else -> {
                    val next = nextMarkup(pos)
                    content.append(xml, pos, next)
                    pos = next
                    sawText = true
                }
            }
        }
        if (sawText) {
            text = content.toString()
            eventType = GamelistXml.TEXT
            return eventType
        }
        open.lastOrNull()?.let { throw IllegalArgumentException("Element <$it> is not closed") }
        eventType = GamelistXml.END_DOCUMENT
        return eventType
    }

    private fun startTag(): Int {
        var i = pos + 1
        while (i < xml.length && !xml[i].isWhitespace() && xml[i] != '/' && xml[i] != '>') i++
        val tagName = xml.substring(pos + 1, i)
        // Past the attributes: a '>' inside a quoted value does not end the tag.
        var quote: Char? = null
        while (i < xml.length) {
            val ch = xml[i]
            if (quote != null) {
                if (ch == quote) quote = null
            } else if (ch == '"' || ch == '\'') {
                quote = ch
            } else if (ch == '>') {
                break
            }
            i++
        }
        require(i < xml.length) { "Unterminated tag <$tagName" }
        val selfClosing = xml[i - 1] == '/'
        pos = i + 1
        name = tagName
        if (selfClosing) pendingEnd = tagName else open.addLast(tagName)
        eventType = GamelistXml.START_TAG
        return eventType
    }

    private fun nextMarkup(from: Int): Int {
        var i = from
        while (i < xml.length && xml[i] != '<' && xml[i] != '&') i++
        return i
    }

    private fun skipPast(end: String, from: Int): Int = xml.indexOf(end, from).let { if (it < 0) xml.length else it + end.length }

    /** Past a `<!DOCTYPE ...>` (with an internal subset in brackets) or any other `<!...>` declaration. */
    private fun skipDeclaration(from: Int): Int {
        var depth = 0
        var i = from
        while (i < xml.length) {
            when (xml[i]) {
                '[' -> depth++
                ']' -> depth--
                '>' -> if (depth <= 0) return i + 1
            }
            i++
        }
        return xml.length
    }

    /** Appends the character [from]'s reference stands for; an unknown or broken one is kept as written. */
    private fun appendReference(out: StringBuilder, from: Int): Int {
        val semicolon = xml.indexOf(';', from)
        if (semicolon < 0 || semicolon - from > 12) {
            out.append('&')
            return from + 1
        }
        val ref = xml.substring(from + 1, semicolon)
        val resolved: String? = when {
            ref == "amp" -> "&"
            ref == "lt" -> "<"
            ref == "gt" -> ">"
            ref == "quot" -> "\""
            ref == "apos" -> "'"
            ref.startsWith("#x") || ref.startsWith("#X") -> ref.substring(2).toIntOrNull(16)?.let(::codePointText)
            ref.startsWith("#") -> ref.substring(1).toIntOrNull()?.let(::codePointText)
            else -> null
        }
        if (resolved == null) {
            out.append(xml, from, semicolon + 1)
        } else {
            out.append(resolved)
        }
        return semicolon + 1
    }

    private fun codePointText(codePoint: Int): String? = when {
        codePoint < 0 || codePoint > 0x10FFFF || codePoint in 0xD800..0xDFFF -> null
        codePoint < 0x10000 -> codePoint.toChar().toString()
        else -> {
            val v = codePoint - 0x10000
            charArrayOf((0xD800 + (v shr 10)).toChar(), (0xDC00 + (v and 0x3FF)).toChar()).concatToString()
        }
    }
}
