package dev.droidtop.library.consoles

/** An in-memory [ConsoleFiles] for the tests: [files] by whole path; every folder above a file exists. */
class MemoryFiles(private val files: Map<String, ByteArray>, extraFolders: Set<String> = emptySet()) : ConsoleFiles {
    private val folders: Set<String> = buildSet {
        addAll(extraFolders)
        for (path in files.keys + extraFolders) {
            var parent = path.substringBeforeLast('/', "")
            while (parent.isNotEmpty()) {
                add(parent)
                parent = parent.substringBeforeLast('/', "")
            }
        }
    }

    override fun list(folder: String): List<ConsoleFileEntry>? {
        if (folder !in folders) return null
        val prefix = "$folder/"
        return (files.keys + folders).filter { it.startsWith(prefix) && '/' !in it.removePrefix(prefix) }
            .map { ConsoleFileEntry(it.removePrefix(prefix), it, it in folders) }
    }

    override fun isFile(path: String): Boolean = path in files

    override fun isDirectory(path: String): Boolean = path in folders

    override fun readText(path: String): String = files.getValue(path).decodeToString()

    override fun read(path: String, chunk: (buffer: ByteArray, count: Int) -> Unit) {
        val bytes = files.getValue(path)
        // Two pieces, so a reader that keeps only the last piece is caught.
        val half = bytes.size / 2
        chunk(bytes.copyOfRange(0, half), half)
        chunk(bytes.copyOfRange(half, bytes.size), bytes.size - half)
    }
}
