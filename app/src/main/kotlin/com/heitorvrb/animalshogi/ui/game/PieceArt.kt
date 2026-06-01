package com.heitorvrb.animalshogi.ui.game

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.heitorvrb.animalshogi.R
import com.heitorvrb.animalshogi.engine.model.Owner
import com.heitorvrb.animalshogi.engine.model.Piece
import com.heitorvrb.animalshogi.engine.model.PieceKind

/**
 * The single place that knows how a piece looks. Art comes from one **sprite sheet**
 * (`R.drawable.tokens`, 500×200) laid out as a 5×2 grid of 100×100 cells:
 *  - columns: 0=Chick, 1=Elephant, 2=Giraffe, 3=Lion, 4=Hen
 *  - rows:    0 = upright (PLAYER1), 1 = 180°-flipped (PLAYER2)
 *
 * Ownership is still shown purely by orientation (army-neutral motif); the sheet simply ships both
 * orientations, so we pick a row by owner instead of rotating. To swap in different art later,
 * replace the sheet (same layout) — no other code needs to change.
 */
private const val CELL = 100

@Composable
fun PieceCell(piece: Piece, modifier: Modifier = Modifier) {
    val sheet = ImageBitmap.imageResource(id = R.drawable.tokens)
    val col = spriteColumn(piece.kind)
    val row = if (piece.owner == Owner.PLAYER2) 1 else 0
    val painter = remember(sheet, col, row) {
        BitmapPainter(
            image = sheet,
            srcOffset = IntOffset(col * CELL, row * CELL),
            srcSize = IntSize(CELL, CELL),
        )
    }
    Image(
        painter = painter,
        contentDescription = contentDescription(piece),
        modifier = modifier.fillMaxSize(),
    )
}

private fun spriteColumn(kind: PieceKind): Int = when (kind) {
    PieceKind.CHICK -> 0
    PieceKind.ELEPHANT -> 1
    PieceKind.GIRAFFE -> 2
    PieceKind.LION -> 3
    PieceKind.HEN -> 4
}

@Composable
private fun contentDescription(piece: Piece): String {
    val who = stringResource(
        if (piece.owner == Owner.PLAYER1) R.string.player_1 else R.string.player_2,
    )
    val what = stringResource(
        when (piece.kind) {
            PieceKind.LION -> R.string.piece_lion
            PieceKind.GIRAFFE -> R.string.piece_giraffe
            PieceKind.ELEPHANT -> R.string.piece_elephant
            PieceKind.CHICK -> R.string.piece_chick
            PieceKind.HEN -> R.string.piece_hen
        },
    )
    return stringResource(R.string.cd_piece, who, what)
}
