package dev.droidtop.library.consoles

import java.io.File

/** [ConsoleFiles] over `java.io.File`: the answer on the JVM and on Android. */
object JavaFileConsoleFiles : ConsoleFiles {
    override fun list(folder: String): List<ConsoleFileEntry>? =
        File(folder).listFiles()?.map { ConsoleFileEntry(it.name, it.path, it.isDirectory) }

    override fun isFile(path: String): Boolean = File(path).isFile

    override fun isDirectory(path: String): Boolean = File(path).isDirectory

    override fun readText(path: String): String = File(path).readText()

    override fun read(path: String, chunk: (buffer: ByteArray, count: Int) -> Unit) {
        File(path).inputStream().use { input ->
            val buffer = ByteArray(1 shl 16)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                chunk(buffer, count)
            }
        }
    }
}
