// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.board

import com.qtekfun.ultimatemahjong.engine.model.Face

/** The small corner label of a face (R-UI-2): suit letter and rank, wind and dragon initials. */
fun indexLabel(face: Face): String? = when (face) {
    Face.WE -> "E"

    Face.WS -> "S"

    Face.WW -> "W"

    Face.WN -> "N"

    Face.DR -> "R"

    Face.DG -> "G"

    Face.DW -> "Wh"

    // Matching tiles carry the same label: any flower matches any flower, and any season any season.
    in Face.F1..Face.F4 -> "F"

    in Face.S1..Face.S4 -> "T"

    else -> face.id
}
