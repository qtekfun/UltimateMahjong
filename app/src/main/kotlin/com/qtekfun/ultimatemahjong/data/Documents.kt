// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream

private const val CHUNK = 64 * 1024

/** What reading a document gave. */
sealed interface ReadResult {
    data class Text(val text: String) : ReadResult

    /** Longer than the limit asked for. */
    data object TooLarge : ReadResult

    data object Unreadable : ReadResult
}

/**
 * The documents the player picks with the system file picker. Another app answers for them, so anything may go wrong,
 * and none of it may crash this one. Slow: not for the main thread.
 */
class Documents(private val resolver: ContentResolver) {
    /** The document as UTF-8 text, reading no more than [limit] bytes of it, however long it says it is. */
    fun read(uri: Uri, limit: Int): ReadResult = attempt {
        resolver.openInputStream(uri)?.use { read(it, limit) }
    } ?: ReadResult.Unreadable

    private fun read(stream: InputStream, limit: Int): ReadResult {
        val bytes = ByteArrayOutputStream()
        val chunk = ByteArray(CHUNK)
        var count = stream.read(chunk)
        while (count >= 0 && bytes.size() <= limit) {
            bytes.write(chunk, 0, count)
            count = stream.read(chunk)
        }
        return if (bytes.size() > limit) ReadResult.TooLarge else ReadResult.Text(bytes.toString("UTF-8"))
    }

    /** Writes [text] over whatever the document held. False if it could not be written. */
    fun write(uri: Uri, text: String): Boolean = attempt {
        // "wt" truncates: without it, a shorter file would keep the end of a longer one.
        resolver.openOutputStream(uri, "wt")?.use { it.write(text.encodeToByteArray()) } != null
    } ?: false

    /** The file name of the document, or null if its provider does not say. */
    fun name(uri: Uri): String? = attempt {
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    }

    private fun <T> attempt(block: () -> T): T? = try {
        block()
    } catch (_: IOException) {
        null
    } catch (_: SecurityException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    } catch (_: IllegalStateException) {
        null
    } catch (_: UnsupportedOperationException) {
        null
    }
}
