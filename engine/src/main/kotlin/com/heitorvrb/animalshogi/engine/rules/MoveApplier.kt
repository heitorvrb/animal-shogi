package com.heitorvrb.animalshogi.engine.rules

import com.heitorvrb.animalshogi.engine.model.GameState
import com.heitorvrb.animalshogi.engine.model.Move
import com.heitorvrb.animalshogi.engine.model.Piece
import com.heitorvrb.animalshogi.engine.model.PieceKind

/**
 * The single place that mutates a [GameState] by a [Move]. It does NOT evaluate the result
 * (that is [RuleEngine.evaluate]) and assumes the move is at least pseudo-legal.
 */
object MoveApplier {

    fun apply(state: GameState, move: Move): GameState {
        val me = state.sideToMove
        return when (move) {
            is Move.BoardMove -> {
                val moving = state.board[move.from] ?: error("No piece to move at ${move.from}")
                var hands = state.hands

                val captured = state.board[move.to]
                if (captured != null && captured.kind != PieceKind.LION) {
                    // Capture: the piece joins my hand as MY piece; a Hen reverts to a Chick.
                    val handKind = if (captured.kind == PieceKind.HEN) PieceKind.CHICK else captured.kind
                    hands = hands.add(me, handKind)
                }

                // Promotion is mandatory: a Chick that reaches its promotion rank becomes a Hen.
                val placedKind = if (move.promote) PieceKind.HEN else moving.kind
                val board = state.board.moved(move.from, move.to, Piece(placedKind, me))

                state.copy(board = board, hands = hands, sideToMove = me.opponent)
            }

            is Move.Drop -> {
                // Re-boarding: a held piece is placed as the dropping player's own piece.
                val hands = state.hands.remove(me, move.kind)
                val board = state.board.with(move.to, Piece(move.kind, me))
                state.copy(board = board, hands = hands, sideToMove = me.opponent)
            }
        }
    }
}
