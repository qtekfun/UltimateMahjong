// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

import java.io.File

/** The folder under the cache that the file provider shows. It must match `res/xml/export_paths.xml`. */
private const val EXPORT_FOLDER = "exports"

/**
 * The file being exported, written here before the player says where it goes. Being on disk, it is still there if the
 * system closes the app while the file picker is open. Only one is kept.
 */
class ExportCache(cacheDir: File) {
    private val folder = File(cacheDir, EXPORT_FOLDER)

    fun put(export: ExportFile): File {
        folder.mkdirs()
        folder.listFiles()?.forEach { it.delete() }
        return File(folder, export.name).also { it.writeText(export.text) }
    }

    /** The file called [name], or null if the system has cleared the cache. */
    fun find(name: String): File? = File(folder, File(name).name).takeIf { it.isFile }
}
