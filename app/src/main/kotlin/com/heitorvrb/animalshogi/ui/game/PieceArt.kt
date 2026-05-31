package com.heitorvrb.animalshogi.ui.game

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import com.heitorvrb.animalshogi.R
import com.heitorvrb.animalshogi.engine.model.Owner
import com.heitorvrb.animalshogi.engine.model.Piece
import com.heitorvrb.animalshogi.engine.model.PieceKind

/**
 * The single place that knows how a piece looks. Art is **army-neutral**: the same drawable is
 * used for both players, and ownership is conveyed purely by **orientation** — PLAYER1 upright,
 * PLAYER2 rotated 180° (as if holding the device upside down). Each animal is drawn with a clear
 * head and legs so the flip is unmistakable.
 *
 * To swap in final artwork later, replace the `ic_*` drawables (keeping them army-neutral) — no
 * other code needs to change.
 */
@Composable
fun PieceCell(piece: Piece, modifier: Modifier = Modifier) {
    val rotation = if (piece.owner == Owner.PLAYER2) 180f else 0f
    Image(
        painter = painterResource(id = drawableFor(piece.kind)),
        contentDescription = contentDescription(piece),
        modifier = modifier
            .fillMaxSize()
            .rotate(rotation),
    )
}

fun drawableFor(kind: PieceKind): Int = when (kind) {
    PieceKind.LION -> R.drawable.ic_lion
    PieceKind.GIRAFFE -> R.drawable.ic_giraffe
    PieceKind.ELEPHANT -> R.drawable.ic_elephant
    PieceKind.CHICK -> R.drawable.ic_chick
    PieceKind.HEN -> R.drawable.ic_hen
}

private fun contentDescription(piece: Piece): String {
    val who = if (piece.owner == Owner.PLAYER1) "Player 1" else "Player 2"
    val what = when (piece.kind) {
        PieceKind.LION -> "Lion"
        PieceKind.GIRAFFE -> "Giraffe"
        PieceKind.ELEPHANT -> "Elephant"
        PieceKind.CHICK -> "Chick"
        PieceKind.HEN -> "Hen"
    }
    return "$who $what"
}
