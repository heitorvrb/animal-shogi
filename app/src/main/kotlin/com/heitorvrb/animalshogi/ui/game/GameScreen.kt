package com.heitorvrb.animalshogi.ui.game

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.heitorvrb.animalshogi.engine.model.Owner
import com.heitorvrb.animalshogi.engine.model.PieceKind
import com.heitorvrb.animalshogi.engine.model.Result
import com.heitorvrb.animalshogi.engine.model.Square
import com.heitorvrb.animalshogi.vm.GameUiState
import com.heitorvrb.animalshogi.vm.GameViewModel
import com.heitorvrb.animalshogi.vm.HandEntry

private val WoodLight = Color(0xFFF1E2C4)
private val ForestTint = Color(0xFFDDEBD2) // PLAYER1 home end (bottom)
private val SkyTint = Color(0xFFD7E6F2)    // PLAYER2 home end (top)
private val GridLine = Color(0xFF8D6E63)
private val SelectAmber = Color(0xFFFFB300)
private val TargetGreen = Color(0xFF2E7D32)
private val CaptureRed = Color(0xFFC62828)
private val TraySelect = Color(0xFFFFE082)

@Composable
fun GameScreen(
    onExitToStart: () -> Unit,
    vm: GameViewModel = viewModel(),
) {
    val ui = vm.ui
    Surface(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TopBar(statusText = ui.statusText, onMenu = onExitToStart)
                Spacer(Modifier.height(8.dp))

                HandTray(
                    owner = Owner.PLAYER2,
                    hand = ui.p2Hand,
                    selectedKind = if (ui.sideToMove == Owner.PLAYER2) ui.selectedHandKind else null,
                    enabled = ui.sideToMove == Owner.PLAYER2 && !ui.result.isTerminal,
                    onTap = { vm.onHandPieceTap(Owner.PLAYER2, it) },
                )

                Spacer(Modifier.height(8.dp))
                BoardView(ui = ui, onSquareTap = vm::onSquareTap)
                Spacer(Modifier.height(8.dp))

                HandTray(
                    owner = Owner.PLAYER1,
                    hand = ui.p1Hand,
                    selectedKind = if (ui.sideToMove == Owner.PLAYER1) ui.selectedHandKind else null,
                    enabled = ui.sideToMove == Owner.PLAYER1 && !ui.result.isTerminal,
                    onTap = { vm.onHandPieceTap(Owner.PLAYER1, it) },
                )
            }

            if (ui.result.isTerminal) {
                EndGameOverlay(
                    result = ui.result,
                    onNewGame = vm::onNewGame,
                    onExitToStart = onExitToStart,
                )
            }
        }
    }
}

@Composable
private fun TopBar(statusText: String, onMenu: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        TextButton(onClick = onMenu) { Text("Menu") }
        Text(
            text = statusText,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.width(64.dp))
    }
}

@Composable
private fun BoardView(ui: GameUiState, onSquareTap: (Square) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(Square.COLS.toFloat() / Square.ROWS.toFloat())
            .clip(RoundedCornerShape(10.dp))
            .background(GridLine)
            .padding(3.dp),
    ) {
        Column(Modifier.fillMaxSize()) {
            // Draw top row (row 3, PLAYER2 home) first, down to row 0 (PLAYER1 home) at the bottom.
            for (row in (Square.ROWS - 1) downTo 0) {
                Row(Modifier.weight(1f).fillMaxWidth()) {
                    for (col in 0 until Square.COLS) {
                        BoardCell(
                            square = Square.of(col, row),
                            ui = ui,
                            onTap = onSquareTap,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BoardCell(
    square: Square,
    ui: GameUiState,
    onTap: (Square) -> Unit,
    modifier: Modifier,
) {
    val piece = ui.cells[square.index]
    val isSelected = ui.selectedSquare == square
    val isTarget = square in ui.legalTargets

    Box(
        modifier = modifier
            .padding(2.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(tileColor(square.row))
            .then(if (isSelected) Modifier.border(3.dp, SelectAmber, RoundedCornerShape(6.dp)) else Modifier)
            .clickable { onTap(square) },
        contentAlignment = Alignment.Center,
    ) {
        if (piece != null) {
            PieceCell(piece, Modifier.padding(5.dp))
        }
        if (isTarget) {
            if (piece == null) MoveDot() else CaptureRing()
        }
    }
}

@Composable
private fun BoxScope.MoveDot() {
    Box(
        modifier = Modifier
            .align(Alignment.Center)
            .size(16.dp)
            .clip(CircleShape)
            .background(TargetGreen.copy(alpha = 0.65f)),
    )
}

@Composable
private fun BoxScope.CaptureRing() {
    Box(
        modifier = Modifier
            .matchParentSize()
            .padding(2.dp)
            .border(3.dp, CaptureRed, RoundedCornerShape(6.dp)),
    )
}

private fun tileColor(row: Int): Color = when (row) {
    0 -> ForestTint
    Square.ROWS - 1 -> SkyTint
    else -> WoodLight
}

@Composable
private fun HandTray(
    owner: Owner,
    hand: List<HandEntry>,
    selectedKind: PieceKind?,
    enabled: Boolean,
    onTap: (PieceKind) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${GameViewModel.playerName(owner)} hand",
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.width(96.dp),
            )
            if (hand.isEmpty()) {
                Text("—", style = MaterialTheme.typography.bodyMedium)
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (entry in hand) {
                        HandPiece(
                            owner = owner,
                            entry = entry,
                            selected = selectedKind == entry.kind,
                            enabled = enabled,
                            onTap = { onTap(entry.kind) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HandPiece(
    owner: Owner,
    entry: HandEntry,
    selected: Boolean,
    enabled: Boolean,
    onTap: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) TraySelect else WoodLight)
            .then(if (selected) Modifier.border(2.dp, SelectAmber, RoundedCornerShape(6.dp)) else Modifier)
            .clickable(enabled = enabled, onClick = onTap)
            .padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        PieceCell(com.heitorvrb.animalshogi.engine.model.Piece(entry.kind, owner))
        if (entry.count > 1) {
            Text(
                text = "×${entry.count}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.BottomEnd),
            )
        }
    }
}

@Composable
private fun EndGameOverlay(
    result: Result,
    onNewGame: () -> Unit,
    onExitToStart: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            tonalElevation = 8.dp,
            modifier = Modifier.padding(32.dp),
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = winnerText(result),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(Modifier.height(20.dp))
                Button(onClick = onNewGame, modifier = Modifier.width(200.dp)) {
                    Text("New Game")
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onExitToStart, modifier = Modifier.width(200.dp)) {
                    Text("Return to Start")
                }
            }
        }
    }
}

private fun winnerText(result: Result): String = when (result) {
    Result.P1_WINS -> "Player 1 wins!"
    Result.P2_WINS -> "Player 2 wins!"
    Result.ONGOING -> ""
}
