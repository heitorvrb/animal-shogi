package com.heitorvrb.animalshogi.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.heitorvrb.animalshogi.R

/** Start screen: three buttons. Only "2 Players" is enabled in v1. */
@Composable
fun StartScreen(onTwoPlayer: () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(R.string.game_title),
                style = MaterialTheme.typography.displaySmall,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.subtitle),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.secondary,
            )
            Spacer(Modifier.height(48.dp))

            Button(onClick = {}, enabled = false, modifier = Modifier.width(220.dp)) {
                Text(stringResource(R.string.menu_one_player))
            }
            Spacer(Modifier.height(16.dp))
            Button(onClick = onTwoPlayer, modifier = Modifier.width(220.dp)) {
                Text(stringResource(R.string.menu_two_players))
            }
            Spacer(Modifier.height(16.dp))
            Button(onClick = {}, enabled = false, modifier = Modifier.width(220.dp)) {
                Text(stringResource(R.string.menu_options))
            }
        }
    }
}
