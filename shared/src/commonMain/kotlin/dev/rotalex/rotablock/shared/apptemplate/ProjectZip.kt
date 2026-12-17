package dev.rotalex.rotablock.shared.apptemplate

private fun crc32(bytes: ByteArray): UInt {
    var crc = 0xFFFFFFFFu
    for (b in bytes) {
        crc = crc xor (b.toUInt() and 0xFFu)
        repeat(8) {
            crc = if (crc and 1u != 0u) (crc shr 1) xor 0xEDB88320u else crc shr 1
        }
    }
    return crc xor 0xFFFFFFFFu
}

private fun MutableList<Byte>.u16(value: Int) {
    add((value and 0xFF).toByte())
    add(((value shr 8) and 0xFF).toByte())
}

private fun MutableList<Byte>.u32(value: UInt) {
    add((value.toInt() and 0xFF).toByte())
    add(((value.toInt() shr 8) and 0xFF).toByte())
    add(((value.toInt() shr 16) and 0xFF).toByte())
    add(((value.toInt() shr 24) and 0xFF).toByte())
}

/** The stored (uncompressed) ZIP archive of [files], each path relative to the project root. */
fun zipProject(files: List<TemplateFile>): ByteArray {
    val out = mutableListOf<Byte>()
    val central = mutableListOf<Byte>()
    for (file in files) {
        val nameBytes = file.path.encodeToByteArray()
        val data = file.text.encodeToByteArray()
        val crc = crc32(data)
        val offset = out.size.toUInt()
        out.u32(0x04034b50u)
        out.u16(20)
        out.u16(0x0800)
        out.u16(0)
        out.u16(0)
        out.u16(0)
        out.u32(crc)
        out.u32(data.size.toUInt())
        out.u32(data.size.toUInt())
        out.u16(nameBytes.size)
        out.u16(0)
        out.addAll(nameBytes.toList())
        out.addAll(data.toList())

        central.u32(0x02014b50u)
        central.u16(20)
        central.u16(20)
        central.u16(0x0800)
        central.u16(0)
        central.u16(0)
        central.u16(0)
        central.u32(crc)
        central.u32(data.size.toUInt())
        central.u32(data.size.toUInt())
        central.u16(nameBytes.size)
        central.u16(0)
        central.u16(0)
        central.u16(0)
        central.u16(0)
        central.u32(0u)
        central.u32(offset)
        central.addAll(nameBytes.toList())
    }
    val centralStart = out.size.toUInt()
    out.addAll(central)
    out.u32(0x06054b50u)
    out.u16(0)
    out.u16(0)
    out.u16(files.size)
    out.u16(files.size)
    out.u32(central.size.toUInt())
    out.u32(centralStart)
    out.u16(0)
    return ByteArray(out.size) { index -> out[index] }
}
