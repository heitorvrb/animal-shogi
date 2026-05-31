package com.heitorvrb.animalshogi.engine.rules

import com.heitorvrb.animalshogi.engine.model.Board
import com.heitorvrb.animalshogi.engine.model.GameState
import com.heitorvrb.animalshogi.engine.model.Move
import com.heitorvrb.animalshogi.engine.model.Owner
import com.heitorvrb.animalshogi.engine.model.PieceKind
import com.heitorvrb.animalshogi.engine.model.Square

/**
 * Generates moves. [pseudoLegal] ignores own-Lion safety; legality filtering lives in
 * [RuleEngine.legalMoves]. All generation is pure (`GameState`/`Board` in, moves out).
 */
object MoveGenerator {

    /** The rank on which [owner]'s Chick promotes and on which the Lion "Try" win is scored. */
    fun promotionRow(owner: Owner): Int = if (owner == Owner.PLAYER1) Square.ROWS - 1 else 0

    /**
     * Squares the piece at [from] can step to, ignoring own-Lion safety.
     * A target is reachable if it is in bounds and empty or occupied by an enemy (capture).
     * Returns empty if [from] is empty.
     */
    fun pieceTargets(board: Board, from: Square): List<Square> {
        val piece = board[from] ?: return emptyList()
        val result = ArrayList<Square>(8)
        for (step in Moves.forKind(piece.kind)) {
            val nc = from.col + step.dCol
            val nr = from.row + step.dForward * piece.owner.forwardDr
            if (!Square.inBounds(nc, nr)) continue
            val dest = Square.of(nc, nr)
            val occupant = board[dest]
            if (occupant == null || occupant.owner != piece.owner) result.add(dest)
        }
        return result
    }

    /**
     * All pseudo-legal moves for [state]'s side to move: every board step of every friendly
     * piece (with the mandatory Chick-promotion flag set), plus every held piece dropped on
     * every empty square. Animal Shogi imposes NO drop restrictions (a chick may be dropped to
     * give mate, share a file, or land on the last rank — where it simply does not promote).
     */
    fun pseudoLegal(state: GameState): List<Move> {
        val me = state.sideToMove
        val moves = ArrayList<Move>()

        val promoRow = promotionRow(me)
        for (from in state.board.squaresOf(me)) {
            val isChick = state.board[from]!!.kind == PieceKind.CHICK
            for (to in pieceTargets(state.board, from)) {
                val promote = isChick && to.row == promoRow
                moves.add(Move.BoardMove(from, to, promote))
            }
        }

        val hand = state.hands.of(me)
        if (hand.isNotEmpty()) {
            val emptySquares = Square.all.filter { state.board[it] == null }
            for ((kind, count) in hand) {
                if (count <= 0) continue
                for (to in emptySquares) moves.add(Move.Drop(kind, to))
            }
        }
        return moves
    }
}
