package dev.droidtop.library.consoles

/**
 * The files this library reads, asked of the program: list a folder, say whether a path is a file or a folder, read
 * a file. Paths are plain strings with `/` between names (Windows accepts `/` too). A program answers with its own
 * file access; on the JVM and Android, [JavaFileConsoleFiles] (jvmMain) is the answer.
 */
interface ConsoleFiles {
    /** The entries directly inside [folder], in no particular order; null when [folder] cannot be listed. */
    fun list(folder: String): List<ConsoleFileEntry>?

    /** Whether [path] is an existing ordinary file. */
    fun isFile(path: String): Boolean

    /** Whether [path] is an existing folder. */
    fun isDirectory(path: String): Boolean

    /** The whole of [path] as UTF-8 text. Throws when it cannot be read. */
    fun readText(path: String): String

    /** Reads [path] from start to end, handing each piece to [chunk] (the buffer and how many of its bytes are read). */
    fun read(path: String, chunk: (buffer: ByteArray, count: Int) -> Unit)
}

/** One entry of a folder: its [name], its whole [path] and whether it is a folder. */
data class ConsoleFileEntry(val name: String, val path: String, val isDirectory: Boolean)

/** Path text, the same on every platform. */
object ConsolePaths {
    /** [name] inside [folder]: `folder/name`, with one `/` between them (`/` alone stays `/name`). */
    fun join(folder: String, name: String): String = folder.trimEnd('/') + "/" + name

    /** Whether [path] names a place from the top of a file system: `/x`, `\x`, or a drive (`C:\x`, `C:/x`). */
    fun isAbsolute(path: String): Boolean =
        path.startsWith("/") || path.startsWith("\\") ||
            (path.length >= 3 && path[0].isLetter() && path[1] == ':' && (path[2] == '/' || path[2] == '\\'))
}
