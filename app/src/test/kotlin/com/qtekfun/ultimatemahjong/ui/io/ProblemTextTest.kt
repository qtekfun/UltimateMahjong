// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.io

import com.qtekfun.ultimatemahjong.engine.format.KmahjonggParseResult
import com.qtekfun.ultimatemahjong.engine.format.validation.BackupSection
import com.qtekfun.ultimatemahjong.engine.format.validation.ImportProblem
import com.qtekfun.ultimatemahjong.engine.format.validation.LayoutFileProblem
import com.qtekfun.ultimatemahjong.engine.layout.LayoutProblem
import com.qtekfun.ultimatemahjong.engine.model.Face
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

private fun invalid(problem: ImportProblem) = ImportFailure.Invalid(problem)

private fun layout(problem: LayoutProblem) = invalid(ImportProblem.BadLayout(problem))

private fun unparsable(failure: KmahjonggParseResult.Failure) =
    ImportFailure.Layout(LayoutFileProblem.Unparsable(failure))

/** Every way a file can be refused, with the message in English and in Spanish. */
private val MESSAGES = listOf(
    Triple(ImportFailure.Unreadable, "The file could not be read.", "No se ha podido leer el archivo."),
    Triple(ImportFailure.FileTooLarge, "The file is too large.", "El archivo es demasiado grande."),
    Triple(invalid(ImportProblem.NotJson), "This is not a valid JSON file.", "No es un archivo JSON válido."),
    Triple(
        invalid(ImportProblem.TooLarge),
        "The file holds more than this device can read.",
        "El archivo contiene más de lo que este dispositivo puede leer."
    ),
    Triple(
        invalid(ImportProblem.UnknownFormat),
        "This is not a file of the expected kind.",
        "No es un archivo del tipo esperado."
    ),
    Triple(
        invalid(ImportProblem.NewerVersion(9)),
        "Made with a newer version of the app.",
        "Creado con una versión más reciente de la aplicación."
    ),
    Triple(
        invalid(ImportProblem.Malformed),
        "The file is damaged: something is missing or has the wrong type.",
        "El archivo está dañado: falta algo o su tipo no es correcto."
    ),
    Triple(
        invalid(ImportProblem.SizeMismatch(4, 6)),
        "Positions and tiles differ in number (positions: 4, tiles: 6).",
        "El número de posiciones y el de fichas no coinciden (posiciones: 4, fichas: 6)."
    ),
    Triple(
        invalid(ImportProblem.BadPosition(0)),
        "Position 1 is not made of three numbers.",
        "La posición 1 no está formada por tres números."
    ),
    Triple(
        layout(LayoutProblem.BadTileCount(3)),
        "The number of tiles must be even, from 2 to 576. It is 3.",
        "El número de fichas debe ser par, entre 2 y 576. Es 3."
    ),
    Triple(
        layout(LayoutProblem.OutOfRange(1)),
        "Position 2 is outside the board.",
        "La posición 2 está fuera del tablero."
    ),
    Triple(
        layout(LayoutProblem.DuplicatePosition(0, 2)),
        "These two positions are the same: 1, 3.",
        "Estas dos posiciones son la misma: 1, 3."
    ),
    Triple(
        layout(LayoutProblem.SameLayerOverlap(0, 1)),
        "Two tiles overlap on the same layer: 1, 2.",
        "Dos fichas se solapan en la misma capa: 1, 2."
    ),
    Triple(layout(LayoutProblem.Unsupported(3)), "Nothing supports tile 4.", "La ficha 4 no tiene nada debajo."),
    Triple(
        invalid(ImportProblem.UnknownFace(2, "Z".repeat(500))),
        "Unknown face on tile 3: ZZZZZZZZZZZZ",
        "La ficha 3 tiene una cara desconocida: ZZZZZZZZZZZZ"
    ),
    Triple(
        invalid(ImportProblem.UnpairedFace(Face.B3)),
        "The tiles of face B3 cannot all be paired: there is an odd number.",
        "Las fichas con la cara B3 no se pueden emparejar: hay un número impar."
    ),
    Triple(
        invalid(ImportProblem.UnpairedFlowers),
        "There is an odd number of flower tiles.",
        "Hay un número impar de fichas de flor."
    ),
    Triple(invalid(ImportProblem.Unsolvable), "This level cannot be solved.", "Este nivel no tiene solución."),
    Triple(
        invalid(ImportProblem.BadLevelCount(0)),
        "A pack must hold 1 to 2000 levels. It holds: 0.",
        "Un paquete debe contener de 1 a 2000 niveles. Contiene: 0."
    ),
    Triple(
        invalid(ImportProblem.InPack(1, ImportProblem.Unsolvable)),
        "Level 2 of the pack: This level cannot be solved.",
        "Nivel 2 del paquete: Este nivel no tiene solución."
    ),
    Triple(
        unparsable(KmahjonggParseResult.UnknownFormat),
        "This is not a KMahjongg layout file.",
        "No es un archivo de tablero de KMahjongg."
    ),
    Triple(
        unparsable(KmahjonggParseResult.InvalidDimension(2)),
        "A size is not valid, in line: 2.",
        "Un tamaño no es válido, en la línea: 2."
    ),
    Triple(
        unparsable(KmahjonggParseResult.MissingDimension),
        "The width, height or depth of the layout is missing.",
        "Falta el ancho, el alto o la profundidad del tablero."
    ),
    Triple(
        unparsable(KmahjonggParseResult.WrongGridSize(10, 9)),
        "The grid does not have the stated size (expected: 10, found: 9).",
        "La cuadrícula no tiene el tamaño indicado (esperado: 10, hallado: 9)."
    ),
    Triple(
        unparsable(KmahjonggParseResult.InconsistentQuarter(4, 5, '2', null)),
        "A tile is incomplete (line: 4, column: 5).",
        "Hay una ficha incompleta (línea: 4, columna: 5)."
    ),
    Triple(
        unparsable(KmahjonggParseResult.StrayQuarter(4, 5, '3')),
        "A piece belongs to no tile (line: 4, column: 5).",
        "Hay un trozo que no pertenece a ninguna ficha (línea: 4, columna: 5)."
    ),
    Triple(
        ImportFailure.Layout(LayoutFileProblem.Invalid(LayoutProblem.BadTileCount(3))),
        "The number of tiles must be even, from 2 to 576. It is 3.",
        "El número de fichas debe ser par, entre 2 y 576. Es 3."
    ),
    Triple(
        ImportFailure.Layout(LayoutFileProblem.TooManyTiles(300)),
        "A layout can have up to 288 tiles. This one has: 300.",
        "Un tablero puede tener hasta 288 fichas. Este tiene: 300."
    ),
    Triple(
        ImportFailure.Layout(LayoutFileProblem.CannotBeDealt),
        "No solvable level can be dealt on this layout.",
        "En este tablero no se puede repartir ningún nivel con solución."
    ),
    Triple(
        invalid(ImportProblem.InBackup(BackupSection.Games, 2, ImportProblem.Malformed)),
        "History, entry 3: The file is damaged: something is missing or has the wrong type.",
        "Historial, entrada 3: El archivo está dañado: falta algo o su tipo no es correcto."
    ),
    Triple(
        invalid(ImportProblem.InBackup(BackupSection.Path, 0, ImportProblem.Malformed)),
        "Path, entry 1: The file is damaged: something is missing or has the wrong type.",
        "Camino, entrada 1: El archivo está dañado: falta algo o su tipo no es correcto."
    ),
    Triple(
        invalid(ImportProblem.InBackup(BackupSection.Levels, 0, ImportProblem.Unsolvable)),
        "Imported levels, entry 1: This level cannot be solved.",
        "Niveles importados, entrada 1: Este nivel no tiene solución."
    ),
    Triple(
        invalid(ImportProblem.InBackup(BackupSection.Layouts, 0, ImportProblem.TooLarge)),
        "Your layouts, entry 1: The file holds more than this device can read.",
        "Tus tableros, entrada 1: El archivo contiene más de lo que este dispositivo puede leer."
    )
)

// covers R-EXP-4
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ProblemTextTest {
    private fun messages() = MESSAGES.map { RuntimeEnvironment.getApplication().resources.message(it.first) }

    @Test
    fun everyProblemHasItsMessage() = assertEquals(MESSAGES.map { it.second }, messages())

    @Test
    @Config(qualifiers = "es")
    fun everyProblemHasItsMessageInSpanish() = assertEquals(MESSAGES.map { it.third }, messages())
}
