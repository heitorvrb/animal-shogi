package com.heitorvrb.animalshogi.engine.rules

import com.heitorvrb.animalshogi.engine.model.Board
import com.heitorvrb.animalshogi.engine.model.GameState
import com.heitorvrb.animalshogi.engine.model.Move
import com.heitorvrb.animalshogi.engine.model.Owner
import com.heitorvrb.animalshogi.engine.model.PieceKind
import com.heitorvrb.animalshogi.engine.model.Result

/**
 * Legality filtering and win detection.
 *
 * v1 win conditions only (no draws):
 *  1. **Catch** — capturing the opponent's Lion.
 *  2. **Try** — moving your own Lion onto its promotion rank and surviving there.
 *
 * The Try's "must not be in check on arrival" condition is enforced by the same rule that
 * makes every move legal: a move may not leave your own Lion capturable ([leavesOwnLionSafe]).
 * So a Lion move onto an attacked promotion square is never even offered as a legal move, and
 * any Lion-to-promotion move that *is* legal is, by construction, a safe Try.
 */
object RuleEngine {

    /** True if [owner]'s Lion is attacked by any of the opponent's one-step moves on [board]. */
    fun isLionAttacked(board: Board, owner: Owner): Boolean {
        val lion = board.find(PieceKind.LION, owner) ?: return false
        for (from in board.squaresOf(owner.opponent)) {
            if (lion in MoveGenerator.pieceTargets(board, from)) return true
        }
        return false
    }

    /** Pseudo-legal moves minus any that would leave the mover's own Lion capturable. */
    fun legalMoves(state: GameState): List<Move> {
        if (state.result.isTerminal) return emptyList()
        val me = state.sideToMove
        return MoveGenerator.pseudoLegal(state).filter { move ->
            val next = MoveApplier.apply(state, move)
            // Capturing the opponent's Lion wins immediately, so such a move is always legal.
            if (next.board.find(PieceKind.LION, me.opponent) == null) return@filter true
            !isLionAttacked(next.board, me)
        }
    }

    /**
     * Evaluates the result of [state], which is the position *after* [mover] played [lastMove]
     * (so `state.sideToMove` is the opponent of [mover]). Returns [Result.ONGOING] if the game
     * continues.
     */
    fun evaluate(state: GameState, mover: Owner, lastMove: Move): Result {
        // 1) Catch: the mover's opponent has no Lion left on the board.
        if (state.board.find(PieceKind.LION, mover.opponent) == null) {
            return Result.winFor(mover)
        }

        // 2) Try: the mover's Lion just landed on its promotion rank (safety guaranteed by legality).
        if (lastMove is Move.BoardMove) {
            val landed = state.board[lastMove.to]
            if (landed != null && landed.kind == PieceKind.LION && landed.owner == mover &&
                lastMove.to.row == MoveGenerator.promotionRow(mover)
            ) {
                return Result.winFor(mover)
            }
        }

        // 3) Defensive guard: if the side to move has no legal reply it loses (cannot save its
        //    Lion). With drops almost always available this is effectively unreachable, but it
        //    keeps the result total so the UI can never deadlock.
        if (legalMoves(state).isEmpty()) {
            return Result.winFor(state.sideToMove.opponent)
        }

        return Result.ONGOING
    }
}
