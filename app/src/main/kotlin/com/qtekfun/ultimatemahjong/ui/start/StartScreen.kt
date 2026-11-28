// SPDX-License-Identifier: GPL-3.0-or-later
// SPDX-FileCopyrightText: UltimateMahjong contributors

package com.qtekfun.ultimatemahjong.ui.start

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.qtekfun.ultimatemahjong.R

// A spread over the curve, to feel how levels differ.
@Suppress("MagicNumber")
private val DIFFICULTIES = listOf(1, 5, 10, 20, 40, 80, 150)
private const val DEFAULT_DIFFICULTY = 5
const val TURTLE = "turtle"

/**
 * A provisional way to start a game, for the Phase 5 play test. The home screen, path mode and free mode of Phase 6
 * replace it.
 */
@Composable
fun StartScreen(
    onStart: (difficulty: Int, layoutId: String?) -> Unit,
    modifier: Modifier = Modifier,
    onContinue: (() -> Unit)? = null
) {
    var difficulty by rememberSaveable { mutableIntStateOf(DEFAULT_DIFFICULTY) }
    var turtle by rememberSaveable { mutableStateOf(false) }
    Surface(modifier.fillMaxSize()) {
        Column(
            Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
            onContinue?.let { Button(onClick = it) { Text(stringResource(R.string.start_continue)) } }
            Text(stringResource(R.string.start_difficulty))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DIFFICULTIES.forEach {
                    FilterChip(selected = difficulty == it, onClick = { difficulty = it }, label = { Text("$it") })
                }
            }
            Text(stringResource(R.string.start_layout))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !turtle,
                    onClick = { turtle = false },
                    label = { Text(stringResource(R.string.start_layout_procedural)) }
                )
                FilterChip(
                    selected = turtle,
                    onClick = { turtle = true },
                    label = { Text(stringResource(R.string.start_layout_turtle)) }
                )
            }
            Button(onClick = { onStart(difficulty, TURTLE.takeIf { turtle }) }) {
                Text(stringResource(R.string.start_play))
            }
        }
    }
}
