package com.heitorvrb.animalshogi.engine.rules

import com.heitorvrb.animalshogi.engine.model.PieceKind

/**
 * A single-square step, expressed in "forward" terms:
 * - [dCol] is the column delta (left/right is the same for both players).
 * - [dForward] is +1 for one step toward the moving player's forward direction, -1 backward.
 *
 * The real row delta is `dForward * owner.forwardDr` (see [com.heitorvrb.animalshogi.engine.model.Owner]).
 */
internal data class Step(val dCol: Int, val dForward: Int)

/** Movement tables. Every Animal Shogi piece moves exactly one square (no sliding). */
internal object Moves {
    /** King: all 8 surrounding squares. */
    val LION = listOf(
        Step(-1, 1), Step(0, 1), Step(1, 1),
        Step(-1, 0), /*    .    */ Step(1, 0),
        Step(-1, -1), Step(0, -1), Step(1, -1),
    )

    /** Rook (one step): the 4 orthogonal squares. */
    val GIRAFFE = listOf(Step(0, 1), Step(0, -1), Step(-1, 0), Step(1, 0))

    /** Bishop (one step): the 4 diagonal squares. */
    val ELEPHANT = listOf(Step(-1, 1), Step(1, 1), Step(-1, -1), Step(1, -1))

    /** Pawn: one square straight forward. */
    val CHICK = listOf(Step(0, 1))

    /** Gold general: all 8 except the two diagonally-backward squares. */
    val HEN = listOf(
        Step(-1, 1), Step(0, 1), Step(1, 1),
        Step(-1, 0), Step(1, 0),
        Step(0, -1),
    )

    fun forKind(kind: PieceKind): List<Step> = when (kind) {
        PieceKind.LION -> LION
        PieceKind.GIRAFFE -> GIRAFFE
        PieceKind.ELEPHANT -> ELEPHANT
        PieceKind.CHICK -> CHICK
        PieceKind.HEN -> HEN
    }
}
