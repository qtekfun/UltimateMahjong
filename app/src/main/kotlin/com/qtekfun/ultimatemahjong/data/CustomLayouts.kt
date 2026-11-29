// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.qtekfun.ultimatemahjong.engine.format.LayoutDocument
import com.qtekfun.ultimatemahjong.engine.format.LayoutJson
import com.qtekfun.ultimatemahjong.engine.format.toTriples
import com.qtekfun.ultimatemahjong.engine.format.validation.KmahjonggImport
import com.qtekfun.ultimatemahjong.engine.format.validation.LayoutImport
import com.qtekfun.ultimatemahjong.engine.format.validation.LayoutImportResult
import com.qtekfun.ultimatemahjong.engine.model.Layout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/** What the layout of a game starts with when it is one the player imported, as in level files (design §7.1). */
const val CUSTOM_PREFIX = "custom:"

@Dao
interface CustomLayoutDao {
    @Query("SELECT * FROM custom_layout ORDER BY name, id")
    fun watch(): Flow<List<CustomLayoutEntity>>

    /** Blocking, for the level generator, which already runs off the main thread. */
    @Query("SELECT * FROM custom_layout WHERE id = :id")
    fun find(id: String): CustomLayoutEntity?

    @Upsert
    suspend fun upsert(layout: CustomLayoutEntity)

    @Query("DELETE FROM custom_layout WHERE id = :id")
    suspend fun delete(id: String)
}

/** [layout] as it is kept in the database. */
internal fun customLayoutEntity(layout: Layout, name: String): CustomLayoutEntity {
    val id = KmahjonggImport.id(layout)
    val document = LayoutDocument(
        format = LayoutDocument.FORMAT,
        formatVersion = LayoutDocument.VERSION,
        id = id,
        name = mapOf("en" to name),
        source = "KMahjongg layout file",
        license = "",
        attribution = "",
        positions = layout.positions.toTriples()
    )
    return CustomLayoutEntity(id, name, LayoutJson.encode(document))
}

/**
 * The layouts the player has imported (R-EXP-5). Outside the database each is known by [CUSTOM_PREFIX] and its id,
 * which is how a [NewGame] names it.
 */
class CustomLayouts(private val dao: CustomLayoutDao) {
    val all: Flow<List<ClassicLayout>> = dao.watch()
        .map { entities -> entities.mapNotNull(::layout) }
        .flowOn(Dispatchers.Default)

    /** The layout called [layoutId], or null if it is gone. Slow: not for the main thread. */
    fun find(layoutId: String): ClassicLayout? = dao.find(layoutId.removePrefix(CUSTOM_PREFIX))?.let(::layout)

    /** Keeps [layout], which passed validation; the same tiles imported again only take the new [name]. */
    suspend fun add(layout: Layout, name: String) = dao.upsert(customLayoutEntity(layout, name))

    suspend fun delete(layoutId: String) = dao.delete(layoutId.removePrefix(CUSTOM_PREFIX))

    private fun layout(entity: CustomLayoutEntity): ClassicLayout? =
        (LayoutImport.read(entity.json) as? LayoutImportResult.Success)?.let {
            ClassicLayout(CUSTOM_PREFIX + entity.id, mapOf("en" to entity.name), it.layout)
        }
}
