// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import java.io.File
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment

private const val AUTHORITY = "fake.documents"

/** Stands in for the documents of the system file picker: each URI is a file in a folder of the test. */
class FakeDocumentsProvider : ContentProvider() {
    override fun onCreate() = true

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor =
        ParcelFileDescriptor.open(FakeDocuments.file(uri), ParcelFileDescriptor.parseMode(mode))

    override fun query(
        uri: Uri,
        projection: Array<String>?,
        selection: String?,
        selectionArgs: Array<String>?,
        sortOrder: String?
    ): Cursor = MatrixCursor(arrayOf(OpenableColumns.DISPLAY_NAME)).apply { addRow(arrayOf(uri.lastPathSegment)) }

    override fun getType(uri: Uri): String? = null

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?) = 0

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?) = 0
}

object FakeDocuments {
    private val folder get() = File(RuntimeEnvironment.getApplication().filesDir, AUTHORITY).apply { mkdirs() }

    fun file(uri: Uri) = File(folder, uri.lastPathSegment!!)

    /** Makes the provider answer; once per test. */
    fun install() {
        Robolectric.buildContentProvider(FakeDocumentsProvider::class.java).create(AUTHORITY)
    }

    fun uri(name: String): Uri = Uri.parse("content://$AUTHORITY/$name")

    /** A document that already holds [text]. */
    fun holding(name: String, text: String): Uri = uri(name).also { file(it).writeText(text) }
}
