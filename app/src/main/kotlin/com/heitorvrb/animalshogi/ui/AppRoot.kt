package com.heitorvrb.animalshogi.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.heitorvrb.animalshogi.ui.game.GameScreen

private enum class Screen { START, GAME }

/** Top-level navigation: two destinations, swapped by hoisted state (no nav library needed). */
@Composable
fun AppRoot() {
    var screen by rememberSaveable { mutableStateOf(Screen.START) }
    when (screen) {
        Screen.START -> StartScreen(onTwoPlayer = { screen = Screen.GAME })
        Screen.GAME -> GameScreen(onExitToStart = { screen = Screen.START })
    }
}
