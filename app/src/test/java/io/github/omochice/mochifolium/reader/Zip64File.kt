package io.github.omochice.mochifolium.reader

import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.CRC32

/**
 * Writes a ZIP file that keeps the sizes of each file in a ZIP64 field.
 *
 * ZipOutputStream only does so for files of more than 4 GB, while other tools do it for any file.
 *
 * @param files the text of each file by its path.
 */
internal fun zip64FileOf(files: Map<String, String>): ByteArray {
    val body = ByteArrayOutputStream()
    val directory = ByteArrayOutputStream()
    files.forEach { (path, text) ->
        val name = path.toByteArray()
        val content = text.toByteArray()
        val offset = body.size()
        val description = describe(name, content)
        body.write(littleEndian(4) { putInt(LOCAL_HEADER) })
        body.write(description)
        body.write(name)
        body.write(sizesInZip64(content))
        body.write(content)
        directory.write(littleEndian(6) { putInt(DIRECTORY_HEADER).putShort(ZIP64_VERSION) })
        directory.write(description)
        directory.write(littleEndian(14) { putInt(10, offset) })
        directory.write(name)
        directory.write(sizesInZip64(content))
    }
    val end =
        littleEndian(22) {
            putInt(DIRECTORY_END).putInt(0)
            putShort(files.size.toShort()).putShort(files.size.toShort())
            putInt(directory.size()).putInt(body.size())
        }
    return body.toByteArray() + directory.toByteArray() + end
}

// What the header of a file and its entry in the directory have in common.
private fun describe(name: ByteArray, content: ByteArray): ByteArray =
    littleEndian(26) {
        putShort(ZIP64_VERSION).putShort(0).putShort(STORED).putInt(0)
        putInt(CRC32().apply { update(content) }.value.toInt())
        putInt(SEE_ZIP64).putInt(SEE_ZIP64)
        putShort(name.size.toShort()).putShort(ZIP64_FIELD_SIZE)
    }

private fun sizesInZip64(content: ByteArray): ByteArray =
    littleEndian(ZIP64_FIELD_SIZE.toInt()) {
        putShort(1).putShort(16)
        putLong(content.size.toLong()).putLong(content.size.toLong())
    }

private fun littleEndian(size: Int, write: ByteBuffer.() -> Unit): ByteArray =
    ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN).apply(write).array()

private const val LOCAL_HEADER = 0x04034b50
private const val DIRECTORY_HEADER = 0x02014b50
private const val DIRECTORY_END = 0x06054b50
private const val ZIP64_VERSION: Short = 45
private const val ZIP64_FIELD_SIZE: Short = 20
private const val SEE_ZIP64 = -1
private const val STORED: Short = 0
