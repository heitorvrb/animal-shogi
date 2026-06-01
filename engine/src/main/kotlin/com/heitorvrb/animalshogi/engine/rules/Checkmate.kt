package com.heitorvrb.animalshogi.engine.rules

import com.heitorvrb.animalshogi.engine.model.Board
import com.heitorvrb.animalshogi.engine.model.GameState
import com.heitorvrb.animalshogi.engine.model.Owner
import com.heitorvrb.animalshogi.engine.model.PieceKind
import com.heitorvrb.animalshogi.engine.model.Square

/** A piece at [from] covers/threatens the square [to] (the source of one explanation arrow). */
data class Threat(val from: Square, val to: Square)

/**
 * Why [loser]'s Lion is trapped, used to explain a checkmate loss to the player.
 *
 * @property lionSquare the trapped Lion.
 * @property checkers enemy pieces that attack the Lion's square (the checks).
 * @property blockedEscapes reachable neighbour squares the Lion cannot flee to (each covered by ≥1 enemy).
 * @property threats arrows to draw: checker→Lion plus each coverer→escape.
 */
data class CheckmatePicture(
    val loser: Owner,
    val lionSquare: Square,
    val checkers: List<Square>,
    val blockedEscapes: List<Square>,
    val threats: List<Threat>,
)

/**
 * Reconstructs why [loser]'s Lion is in checkmate, or `null` if it is not a "no escape" position
 * — i.e. the Lion has been captured (not on the board) or is not currently in check (e.g. a Try
 * win). The [Result] enum doesn't record the win reason, so we rebuild it from the final board.
 *
 * Honest simplification: every Animal Shogi piece steps exactly one square (no sliding), so a
 * square's attackers are the same before and after the Lion vacates it; computing coverage on the
 * current board is faithful. A neighbour that is *not* attacked is never reported as blocked (no
 * false ✖). This illustrates "in check + every exit covered"; it does not separately prove that
 * the checker cannot be captured or blocked.
 */
fun RuleEngine.describeCheckmate(state: GameState, loser: Owner): CheckmatePicture? {
    val board = state.board
    val lion = board.find(PieceKind.LION, loser) ?: return null   // captured → no Lion to explain
    val enemy = loser.opponent
    val enemySquares = board.squaresOf(enemy)

    // "Control" (below), not legal-move targets: a piece covers a square even when a friendly
    // piece sits on it, so a defended enemy piece on an escape square still counts as blocking it.
    val checkers = enemySquares.filter { lion in controlledSquares(board, it) }
    if (checkers.isEmpty()) return null                           // not in check (e.g. a Try win)

    // Squares the Lion could step to (in bounds, not own-occupied) that are covered by ≥1 enemy.
    val escapeTargets = MoveGenerator.pieceTargets(board, lion)
    val coverage: Map<Square, List<Square>> = escapeTargets
        .associateWith { esc -> enemySquares.filter { esc in controlledSquares(board, it) } }
        .filterValues { it.isNotEmpty() }

    val threats = checkers.map { Threat(it, lion) } +
        coverage.flatMap { (esc, coverers) -> coverers.map { Threat(it, esc) } }

    return CheckmatePicture(loser, lion, checkers, coverage.keys.toList(), threats)
}

/**
 * In-bounds squares the piece at [from] *controls*, ignoring the occupant. Unlike
 * [MoveGenerator.pieceTargets] (legal movement, which skips friendly-occupied squares), this
 * counts a square a piece defends — needed to see that an enemy piece on a Lion escape square is
 * protected, so the Lion still cannot safely capture it.
 */
private fun controlledSquares(board: Board, from: Square): List<Square> {
    val piece = board[from] ?: return emptyList()
    val out = ArrayList<Square>(8)
    for (step in Moves.forKind(piece.kind)) {
        val nc = from.col + step.dCol
        val nr = from.row + step.dForward * piece.owner.forwardDr
        if (Square.inBounds(nc, nr)) out.add(Square.of(nc, nr))
    }
    return out
}
