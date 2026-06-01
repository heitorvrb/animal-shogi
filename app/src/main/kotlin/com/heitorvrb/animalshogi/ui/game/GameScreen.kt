package com.heitorvrb.animalshogi.ui.game

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.heitorvrb.animalshogi.R
import androidx.lifecycle.viewmodel.compose.viewModel
import com.heitorvrb.animalshogi.engine.model.Owner
import com.heitorvrb.animalshogi.engine.model.PieceKind
import com.heitorvrb.animalshogi.engine.model.Result
import com.heitorvrb.animalshogi.engine.model.Square
import com.heitorvrb.animalshogi.engine.rules.CheckmatePicture
import com.heitorvrb.animalshogi.vm.GameUiState
import com.heitorvrb.animalshogi.vm.GameViewModel
import com.heitorvrb.animalshogi.vm.HandEntry
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private val WoodLight = Color(0xFFF1E2C4)  // komadai tray tile
private val SelectAmber = Color(0xFFFFB300)
private val TargetGreen = Color(0xFF2E7D32)
private val CaptureRed = Color(0xFFC62828)
private val TraySelect = Color(0xFFFFE082)
private val DangerRed = Color(0xFFD32F2F)  // checkmate explanation: trapped Lion, threat arrows, ✖

/** End-of-game stages: celebration + (for a checkmate) the explanation, then the modal. */
private enum class EndPhase { NONE, ENDING, MODAL }

// Fractional bounds of the printed dashed 3×4 grid within board.webp (370×514).
// Measured from the art's pink grid lines: x = 33..334, y = 56..456.
private const val GRID_LEFT = 33f / 370f
private const val GRID_RIGHT = 334f / 370f
private const val GRID_TOP = 56f / 514f
private const val GRID_BOTTOM = 456f / 514f
private const val BOARD_ASPECT = 370f / 514f

// Victory celebration: the winning Lion jumps toward the viewer, spins a full turn in-plane,
// and lands back on its square before the end-game modal appears.
private const val VICTORY_ANIM_MS = 1000
private const val VICTORY_MAX_SCALE = 0.6f   // extra scale at the apex (1.0 → 1.6×)
private const val VICTORY_JUMP_FRAC = 0.6f   // peak rise as a fraction of a cell's height

@Composable
fun GameScreen(
    onExitToStart: () -> Unit,
    vm: GameViewModel = viewModel(),
) {
    val ui = vm.ui
    var showExitConfirm by remember { mutableStateOf(false) }

    // The square holding the winning Lion (null while the game is ongoing). It stays on the board
    // in both win types (capture and reaching the far rank), so we just locate the winner's Lion.
    val winner = when (ui.result) {
        Result.P1_WINS -> Owner.PLAYER1
        Result.P2_WINS -> Owner.PLAYER2
        Result.ONGOING -> null
    }
    val lionSquare: Square? = winner?.let { w ->
        ui.cells.indexOfFirst { it?.kind == PieceKind.LION && it.owner == w }
            .takeIf { it >= 0 }
            ?.let { Square(it) }
    }

    // Victory animation: progress drives the Lion's jump/spin. On a checkmate the trapped-Lion
    // explanation plays alongside it and the modal waits for a tap; otherwise the modal follows.
    val progress = remember { Animatable(0f) }
    var phase by remember { mutableStateOf(EndPhase.NONE) }
    LaunchedEffect(ui.result) {
        if (!ui.result.isTerminal) {
            progress.snapTo(0f)          // new game / reset
            phase = EndPhase.NONE
        } else {
            phase = EndPhase.ENDING
            if (lionSquare != null) {
                progress.snapTo(0f)
                progress.animateTo(1f, tween(durationMillis = VICTORY_ANIM_MS, easing = LinearEasing))
            }
            // After the celebration: a checkmate waits for the player to tap through the
            // explanation; every other ending goes straight to the modal.
            if (ui.checkmate == null) phase = EndPhase.MODAL
        }
    }

    // Derived transforms: arc peaks at mid-animation so the Lion rises, grows, then settles back.
    val arc = sin(progress.value * PI).toFloat()
    val lionScale = 1f + arc * VICTORY_MAX_SCALE
    val lionSpin = progress.value * 360f
    // The winning Lion animates (and its static copy is hidden) only during ENDING.
    val animatingLionSquare = lionSquare?.takeIf { phase == EndPhase.ENDING }
    // The checkmate explanation is drawn alongside the celebration, during ENDING only.
    val explain = ui.checkmate?.takeIf { phase == EndPhase.ENDING }

    // Intercept the system Back gesture so it never silently drops the game in progress. During
    // the checkmate explanation, Back advances to the modal; once finished there's nothing to lose.
    BackHandler {
        when {
            explain != null -> phase = EndPhase.MODAL
            ui.result.isTerminal -> onExitToStart()
            else -> showExitConfirm = true
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TopBar(statusText = statusText(ui), onMenu = { showExitConfirm = true })
                Spacer(Modifier.height(8.dp))

                HandTray(
                    owner = Owner.PLAYER2,
                    hand = ui.p2Hand,
                    selectedKind = if (ui.sideToMove == Owner.PLAYER2) ui.selectedHandKind else null,
                    enabled = ui.sideToMove == Owner.PLAYER2 && !ui.result.isTerminal,
                    onTap = { vm.onHandPieceTap(Owner.PLAYER2, it) },
                )

                Spacer(Modifier.height(8.dp))
                BoardView(
                    ui = ui,
                    onSquareTap = vm::onSquareTap,
                    animatingLionSquare = animatingLionSquare,
                    lionScale = lionScale,
                    lionSpin = lionSpin,
                    lionJumpFraction = arc,
                    explain = explain,
                    onExplainTap = { phase = EndPhase.MODAL },
                )
                Spacer(Modifier.height(8.dp))

                HandTray(
                    owner = Owner.PLAYER1,
                    hand = ui.p1Hand,
                    selectedKind = if (ui.sideToMove == Owner.PLAYER1) ui.selectedHandKind else null,
                    enabled = ui.sideToMove == Owner.PLAYER1 && !ui.result.isTerminal,
                    onTap = { vm.onHandPieceTap(Owner.PLAYER1, it) },
                )
            }

            if (phase == EndPhase.MODAL) {
                EndGameOverlay(
                    result = ui.result,
                    onNewGame = vm::onNewGame,
                    onExitToStart = onExitToStart,
                )
            }

            if (showExitConfirm) {
                ExitConfirmDialog(
                    onConfirm = {
                        showExitConfirm = false
                        onExitToStart()
                    },
                    onDismiss = { showExitConfirm = false },
                )
            }
        }
    }
}

@Composable
private fun ExitConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.leave_title)) },
        text = { Text(stringResource(R.string.leave_message)) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(stringResource(R.string.leave_confirm)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.leave_cancel)) }
        },
    )
}

/** Localized display name for a player. */
@Composable
private fun playerName(owner: Owner): String =
    stringResource(if (owner == Owner.PLAYER1) R.string.player_1 else R.string.player_2)

/** Localized status line shown in the top bar. */
@Composable
private fun statusText(ui: GameUiState): String = when (ui.result) {
    Result.ONGOING -> stringResource(R.string.status_to_move, playerName(ui.sideToMove))
    Result.P1_WINS -> stringResource(R.string.status_wins, playerName(Owner.PLAYER1))
    Result.P2_WINS -> stringResource(R.string.status_wins, playerName(Owner.PLAYER2))
}

@Composable
private fun TopBar(statusText: String, onMenu: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        TextButton(onClick = onMenu) { Text(stringResource(R.string.menu)) }
        Text(
            text = statusText,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.width(64.dp))
    }
}

@Composable
private fun BoardView(
    ui: GameUiState,
    onSquareTap: (Square) -> Unit,
    animatingLionSquare: Square?,
    lionScale: Float,
    lionSpin: Float,
    lionJumpFraction: Float,
    explain: CheckmatePicture?,
    onExplainTap: () -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(BOARD_ASPECT),
    ) {
        Image(
            painter = painterResource(id = R.drawable.board),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
        )

        // Overlay 12 transparent tap-cells aligned to the board art's printed dashed grid.
        val w = maxWidth
        val h = maxHeight
        val cellW = w * (GRID_RIGHT - GRID_LEFT) / Square.COLS
        val cellH = h * (GRID_BOTTOM - GRID_TOP) / Square.ROWS
        for (row in 0 until Square.ROWS) {
            for (col in 0 until Square.COLS) {
                // row 3 (PLAYER2 home) → top printed row; row 0 (PLAYER1 home) → bottom.
                val rowFromTop = Square.ROWS - 1 - row
                val square = Square.of(col, row)
                BoardCell(
                    square = square,
                    ui = ui,
                    onTap = onSquareTap,
                    hidePiece = square == animatingLionSquare,
                    modifier = Modifier
                        .offset(
                            x = w * GRID_LEFT + cellW * col,
                            y = h * GRID_TOP + cellH * rowFromTop,
                        )
                        .size(cellW, cellH),
                )
            }
        }

        // The celebrating Lion, drawn on top of every cell so it isn't clipped by neighbours.
        animatingLionSquare?.let { sq ->
            val piece = ui.cells[sq.index] ?: return@let
            val rowFromTop = Square.ROWS - 1 - sq.row
            Box(
                modifier = Modifier
                    .offset(
                        x = w * GRID_LEFT + cellW * sq.col,
                        y = h * GRID_TOP + cellH * rowFromTop,
                    )
                    .size(cellW, cellH)
                    .zIndex(1f)
                    .graphicsLayer {
                        scaleX = lionScale
                        scaleY = lionScale
                        rotationZ = lionSpin
                        translationY = -lionJumpFraction * cellH.toPx() * VICTORY_JUMP_FRAC
                    },
                contentAlignment = Alignment.Center,
            ) {
                PieceCell(piece, Modifier.padding(4.dp))
            }
        }

        // Checkmate "no escape" explanation, drawn over the dimmed board (below the celebrating
        // Lion's zIndex(1f), above the static cells), with a tap-catcher to advance to the modal.
        if (explain != null) {
            CheckmateExplanation(
                cm = explain,
                boardW = w,
                boardH = h,
                cellW = cellW,
                cellH = cellH,
                onTap = onExplainTap,
            )
        }
    }
}

/**
 * Explains a checkmate loss on the dimmed board: the trapped Lion pulses red, each blocked escape
 * gets a red ✖, and red arrows run from every threatening enemy piece to the Lion and to each
 * covered escape. A transparent tap-catcher advances to the end-game modal.
 */
@Composable
private fun BoxScope.CheckmateExplanation(
    cm: CheckmatePicture,
    boardW: Dp,
    boardH: Dp,
    cellW: Dp,
    cellH: Dp,
    onTap: () -> Unit,
) {
    val fade = remember { Animatable(0f) }
    LaunchedEffect(Unit) { fade.animateTo(1f, tween(durationMillis = 400)) }
    val pulse by rememberInfiniteTransition(label = "lionPulse").animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "pulseAlpha",
    )

    // Dim the board so the red markers pop (kept below the celebrating Lion's zIndex(1f)).
    Box(
        Modifier
            .matchParentSize()
            .zIndex(0.3f)
            .background(Color.Black.copy(alpha = 0.45f * fade.value)),
    )

    // Pulsing red ring on the trapped Lion.
    Box(
        Modifier
            .offset(x = boardW * GRID_LEFT + cellW * cm.lionSquare.col, y = boardH * GRID_TOP + cellH * (Square.ROWS - 1 - cm.lionSquare.row))
            .size(cellW, cellH)
            .zIndex(0.5f)
            .padding(2.dp)
            .border(3.dp, DangerRed.copy(alpha = pulse), RoundedCornerShape(6.dp)),
    )

    // A red ✖ on every blocked escape square.
    for (esc in cm.blockedEscapes) {
        Box(
            modifier = Modifier
                .offset(x = boardW * GRID_LEFT + cellW * esc.col, y = boardH * GRID_TOP + cellH * (Square.ROWS - 1 - esc.row))
                .size(cellW, cellH)
                .zIndex(0.5f),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "✖",
                color = DangerRed,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.alpha(fade.value),
            )
        }
    }

    // Red arrows from each threatening piece to its target (the Lion, or a covered escape).
    Canvas(
        modifier = Modifier
            .matchParentSize()
            .zIndex(0.5f),
    ) {
        val cellMin = minOf(
            size.width * (GRID_RIGHT - GRID_LEFT) / Square.COLS,
            size.height * (GRID_BOTTOM - GRID_TOP) / Square.ROWS,
        )
        val color = DangerRed.copy(alpha = fade.value)
        val stroke = cellMin * 0.07f
        val head = cellMin * 0.20f
        for (t in cm.threats) {
            val start = squareCenterPx(t.from, size)
            val end = squareCenterPx(t.to, size)
            val delta = end - start
            val len = delta.getDistance()
            if (len <= 0f) continue
            val u = delta / len
            val a = start + u * (cellMin * 0.42f)   // leave the attacker's glyph
            val b = end - u * (cellMin * 0.40f)      // stop short of the target's center
            drawLine(color, a, b, strokeWidth = stroke, cap = StrokeCap.Round)
            val ang = atan2(u.y, u.x)
            val spread = 0.5f                        // ~29° half-angle of the arrowhead
            val h1 = Offset(b.x - head * cos(ang - spread), b.y - head * sin(ang - spread))
            val h2 = Offset(b.x - head * cos(ang + spread), b.y - head * sin(ang + spread))
            drawLine(color, b, h1, strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(color, b, h2, strokeWidth = stroke, cap = StrokeCap.Round)
        }
    }

    Text(
        text = stringResource(R.string.no_escape_caption),
        color = Color.White,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .zIndex(0.6f)
            .padding(bottom = 10.dp)
            .alpha(fade.value)
            .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )

    // Tap anywhere on the board to dismiss the explanation and show the modal.
    Box(
        Modifier
            .matchParentSize()
            .zIndex(2f)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTap,
            ),
    )
}

/** Center of [sq] in pixels within a board [size], matching BoardView's grid + row flip. */
private fun squareCenterPx(sq: Square, size: Size): Offset {
    val xf = GRID_LEFT + (GRID_RIGHT - GRID_LEFT) * (sq.col + 0.5f) / Square.COLS
    val rowFromTop = Square.ROWS - 1 - sq.row
    val yf = GRID_TOP + (GRID_BOTTOM - GRID_TOP) * (rowFromTop + 0.5f) / Square.ROWS
    return Offset(xf * size.width, yf * size.height)
}

@Composable
private fun BoardCell(
    square: Square,
    ui: GameUiState,
    onTap: (Square) -> Unit,
    hidePiece: Boolean,
    modifier: Modifier,
) {
    val piece = ui.cells[square.index]
    val isSelected = ui.selectedSquare == square
    val isTarget = square in ui.legalTargets

    Box(
        modifier = modifier
            .then(if (isSelected) Modifier.border(3.dp, SelectAmber, RoundedCornerShape(6.dp)) else Modifier)
            .clickable { onTap(square) },
        contentAlignment = Alignment.Center,
    ) {
        // The piece is hidden here while it's being animated by the victory overlay above.
        if (piece != null && !hidePiece) {
            PieceCell(piece, Modifier.padding(4.dp))
        }
        if (isTarget) {
            if (piece == null) MoveDot() else CaptureRing()
        }
        if (piece != null && square in ui.attackedLionSquares) {
            LionDropMark(piece.owner)
        }
    }
}

/**
 * A 💧 over a Lion that is in check. It sits in the **top-right corner from the owner's
 * perspective**: P1 (upright) → cell top-right; P2 (viewing the board upside-down) → cell
 * bottom-left, with the drop itself rotated 180° so it reads right-way-up for that player.
 */
@Composable
private fun BoxScope.LionDropMark(owner: Owner) {
    val alignment = if (owner == Owner.PLAYER1) Alignment.TopEnd else Alignment.BottomStart
    val rotation = if (owner == Owner.PLAYER2) 180f else 0f
    Text(
        text = "💧",
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier
            .align(alignment)
            .rotate(rotation)
            .padding(2.dp),
    )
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
                text = stringResource(R.string.hand_label, playerName(owner)),
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                modifier = Modifier.padding(end = 10.dp),
            )
            if (hand.isEmpty()) {
                Text("—", style = MaterialTheme.typography.bodyMedium)
            } else {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // One separate tile per captured piece (no grouping / count badge).
                    for (entry in hand) {
                        repeat(entry.count) {
                            HandPiece(
                                owner = owner,
                                kind = entry.kind,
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
}

@Composable
private fun HandPiece(
    owner: Owner,
    kind: PieceKind,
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
        PieceCell(com.heitorvrb.animalshogi.engine.model.Piece(kind, owner))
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
                    Text(stringResource(R.string.new_game))
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onExitToStart, modifier = Modifier.width(200.dp)) {
                    Text(stringResource(R.string.return_to_start))
                }
            }
        }
    }
}

@Composable
private fun winnerText(result: Result): String = when (result) {
    Result.P1_WINS -> stringResource(R.string.status_wins, playerName(Owner.PLAYER1))
    Result.P2_WINS -> stringResource(R.string.status_wins, playerName(Owner.PLAYER2))
    Result.ONGOING -> ""
}
