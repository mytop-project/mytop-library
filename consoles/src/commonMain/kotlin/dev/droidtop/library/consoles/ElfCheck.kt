package dev.droidtop.library.consoles

/** Whether an emulator core file (a libretro `.so`) is a whole ELF library, as far as its header can say. */
object ElfCheck {
    /**
     * Whether [header] (at least the first 64 bytes) and [size] make a whole ELF file: the magic, and a section header
     * table that ends inside the file (ELF64 e_shoff at 0x28, e_shentsize 0x3A, e_shnum 0x3C; ELF32 at 0x20, 0x2E,
     * 0x30). An interrupted download keeps the header and loses the table at the end, and RetroArch cannot load it.
     */
    fun whole(header: ByteArray, size: Long): Boolean {
        if (header.size < 52 || header[0] != 0x7F.toByte() || header[1] != 'E'.code.toByte() ||
            header[2] != 'L'.code.toByte() || header[3] != 'F'.code.toByte()
        ) return false
        fun le(offset: Int, bytes: Int): Long = (0 until bytes).fold(0L) { acc, i -> acc or ((header[offset + i].toLong() and 0xFF) shl (8 * i)) }
        val (shoff, entsize, count) = when (header[4].toInt()) {
            2 -> if (header.size < 64) return false else Triple(le(0x28, 8), le(0x3A, 2), le(0x3C, 2))
            1 -> Triple(le(0x20, 4), le(0x2E, 2), le(0x30, 2))
            else -> return false
        }
        return shoff == 0L || size >= shoff + entsize * count
    }
}
