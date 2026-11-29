// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.io

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

internal const val EXPORT_MIME_TYPE = "application/json"

/**
 * The share sheet for [file]. The app that receives it may read this one file and nothing else, and no permission is
 * needed.
 */
internal fun shareIntent(context: Context, file: File): Intent {
    // The authority of the file provider in the manifest.
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.exports", file)
    val send = Intent(Intent.ACTION_SEND)
        .setType(EXPORT_MIME_TYPE)
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    // The grant covers the clip data, which is how it reaches the chosen app.
    send.clipData = ClipData.newRawUri(file.name, uri)
    return Intent.createChooser(send, null).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
}
