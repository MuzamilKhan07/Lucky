package com.jhaiian.lucky.data

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.io.RandomAccessFile

object SubtitleFonts {
    const val MAX_FILES = 20
    const val MAX_BYTES = 20L * 1024 * 1024
    const val DEFAULT_KEY = ""

    private const val SYSTEM_PREFIX = "system:"
    private const val USER_PREFIX = "user:"
    private const val DIRECTORY = "fonts"
    private const val STAGING = ".import"
    private const val TTC_TAG = 0x74746366
    private const val NAME_TAG = 0x6E616D65
    private const val FAMILY_ID = 1
    private const val MAX_TABLES = 128
    private const val MAX_NAME_BYTES = 256
    private const val MAC_PLATFORM = 1
    private const val WINDOWS_PLATFORM = 3
    private const val UNICODE_PLATFORM = 0
    private const val ENGLISH_US = 0x409
    private const val BUFFER_BYTES = 64 * 1024

    private val sfntVersions = setOf(0x00010000, 0x4F54544F, 0x74727565)
    private val supportedPlatforms = setOf(UNICODE_PLATFORM, MAC_PLATFORM, WINDOWS_PLATFORM)
    private val systemDirectories = listOf("/system/fonts", "/product/fonts")
    private val systemFiles = listOf(
        "NotoSerif-Regular.ttf",
        "DroidSansMono.ttf",
        "CutiveMono.ttf",
        "ComingSoon.ttf",
        "DancingScript-Regular.ttf"
    )
    private val fontExtensions = setOf("ttf", "otf", "ttc")
    private val unsafeName = Regex("[^A-Za-z0-9._-]+")

    enum class ImportResult { ADDED, TOO_LARGE, TOO_MANY, UNREADABLE }

    data class Entry(val key: String, val family: String, val file: File, val imported: Boolean)

    private class NameRecord(val platform: Int, val language: Int, val length: Int, val offset: Int)

    fun list(context: Context): List<Entry> {
        val system = systemFiles.mapNotNull { find(context, SYSTEM_PREFIX + it) }
        val imported = fontFiles(userDirectory(context))
            .sortedBy { it.name.lowercase() }
            .mapNotNull { find(context, USER_PREFIX + it.name) }
        return system + imported
    }

    fun find(context: Context, key: String): Entry? {
        val imported = key.startsWith(USER_PREFIX)
        val name = when {
            imported -> key.removePrefix(USER_PREFIX)
            key.startsWith(SYSTEM_PREFIX) -> key.removePrefix(SYSTEM_PREFIX)
            else -> return null
        }
        if (name.isEmpty() || name.startsWith('.') || name.contains('/') || name.contains('\\')) return null
        val file = if (imported) {
            File(userDirectory(context), name)
        } else {
            systemDirectories.map { File(it, name) }.firstOrNull { it.isFile } ?: return null
        }
        if (!file.isFile) return null
        val family = familyOf(file) ?: return null
        return Entry(key, family, file, imported)
    }

    fun import(context: Context, uri: Uri): ImportResult {
        val directory = userDirectory(context)
        val staging = File(directory, STAGING)
        staging.delete()
        val complete = runCatching {
            context.contentResolver.openInputStream(uri)?.use { source ->
                staging.outputStream().use { sink -> copyLimited(source, sink) }
            }
        }.getOrNull()
        if (complete != true) {
            staging.delete()
            return if (complete == false) ImportResult.TOO_LARGE else ImportResult.UNREADABLE
        }
        val family = familyOf(staging)
        if (family == null) {
            staging.delete()
            return ImportResult.UNREADABLE
        }
        val target = File(directory, unsafeName.replace(family, "_").take(60) + "." + extensionOf(staging))
        if (fontFiles(directory).count { it.name != target.name } >= MAX_FILES) {
            staging.delete()
            return ImportResult.TOO_MANY
        }
        target.delete()
        if (!staging.renameTo(target)) {
            staging.delete()
            return ImportResult.UNREADABLE
        }
        return ImportResult.ADDED
    }

    fun remove(context: Context, key: String) {
        val entry = find(context, key) ?: return
        if (entry.imported) entry.file.delete()
    }

    private fun userDirectory(context: Context): File =
        File(context.filesDir, DIRECTORY).also { it.mkdirs() }

    private fun fontFiles(directory: File): List<File> =
        directory.listFiles().orEmpty().filter { it.isFile && !it.name.startsWith('.') && it.extension.lowercase() in fontExtensions }

    private fun copyLimited(source: InputStream, sink: OutputStream): Boolean {
        val buffer = ByteArray(BUFFER_BYTES)
        var total = 0L
        while (true) {
            val read = source.read(buffer)
            if (read < 0) return true
            total += read
            if (total > MAX_BYTES) return false
            sink.write(buffer, 0, read)
        }
    }

    private fun extensionOf(file: File): String =
        when (runCatching { RandomAccessFile(file, "r").use { it.readInt() } }.getOrNull()) {
            0x4F54544F -> "otf"
            TTC_TAG -> "ttc"
            else -> "ttf"
        }

    private fun familyOf(file: File): String? =
        runCatching { RandomAccessFile(file, "r").use { readFamily(it) } }.getOrNull()

    private fun readFamily(source: RandomAccessFile): String? {
        val first = source.readInt()
        if (first != TTC_TAG && first !in sfntVersions) return null
        val base = if (first == TTC_TAG) {
            source.skipBytes(4)
            if (source.readInt() < 1) return null
            source.readInt().toLong() and 0xFFFFFFFFL
        } else {
            0L
        }
        source.seek(base + 4)
        val tables = source.readUnsignedShort()
        if (tables !in 1..MAX_TABLES) return null
        source.seek(base + 12)
        var nameOffset = -1L
        repeat(tables) {
            val tag = source.readInt()
            source.skipBytes(4)
            val offset = source.readInt().toLong() and 0xFFFFFFFFL
            source.skipBytes(4)
            if (tag == NAME_TAG) nameOffset = offset
        }
        if (nameOffset < 0) return null
        source.seek(nameOffset + 2)
        val count = source.readUnsignedShort()
        val storage = nameOffset + source.readUnsignedShort()
        val records = ArrayList<NameRecord>()
        repeat(count) {
            val platform = source.readUnsignedShort()
            source.skipBytes(2)
            val language = source.readUnsignedShort()
            val id = source.readUnsignedShort()
            val length = source.readUnsignedShort()
            val offset = source.readUnsignedShort()
            if (id == FAMILY_ID && length in 1..MAX_NAME_BYTES && platform in supportedPlatforms) {
                records += NameRecord(platform, language, length, offset)
            }
        }
        val best = records.maxByOrNull { rank(it) } ?: return null
        source.seek(storage + best.offset)
        val bytes = ByteArray(best.length)
        source.readFully(bytes)
        val charset = if (best.platform == MAC_PLATFORM) Charsets.ISO_8859_1 else Charsets.UTF_16BE
        return String(bytes, charset).trim().takeIf { it.isNotEmpty() }
    }

    private fun rank(record: NameRecord): Int = when {
        record.platform == WINDOWS_PLATFORM && record.language == ENGLISH_US -> 4
        record.platform == WINDOWS_PLATFORM -> 3
        record.platform == UNICODE_PLATFORM -> 2
        record.language == 0 -> 1
        else -> 0
    }
}
