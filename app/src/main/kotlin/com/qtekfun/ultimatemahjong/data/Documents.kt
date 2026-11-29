// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

import android.content.ContentResolver
import android.net.Uri
import java.io.IOException

/**
 * The documents the player picks with the system file picker. Another app answers for them, so anything may go wrong,
 * and none of it may crash this one. Slow: not for the main thread.
 */
class Documents(private val resolver: ContentResolver) {
    /** Writes [text] over whatever the document held. False if it could not be written. */
    fun write(uri: Uri, text: String): Boolean = attempt {
        // "wt" truncates: without it, a shorter file would keep the end of a longer one.
        resolver.openOutputStream(uri, "wt")?.use { it.write(text.encodeToByteArray()) } != null
    } ?: false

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
