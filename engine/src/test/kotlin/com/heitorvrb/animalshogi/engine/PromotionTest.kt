package com.heitorvrb.animalshogi.engine

import com.heitorvrb.animalshogi.engine.model.Move
import com.heitorvrb.animalshogi.engine.model.Owner
import com.heitorvrb.animalshogi.engine.model.Piece
import com.heitorvrb.animalshogi.engine.model.PieceKind
import com.heitorvrb.animalshogi.engine.rules.MoveApplier
import com.heitorvrb.animalshogi.engine.rules.MoveGenerator
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Promotion: a Chick promotes to a Hen only by MOVING onto its far rank, never by drop. */
class PromotionTest {

    @Test fun chickPromotesWhenMovingOntoFarRank() {
        val s = state(Owner.PLAYER1, "...", ".C.", "...", "...") // P1 chick at (1,2)
        val mv = Move.BoardMove(sq(1, 2), sq(1, 3), promote = true)
        assertTrue(mv in MoveGenerator.pseudoLegal(s), "promotion move should be generated")
        val after = MoveApplier.apply(s, mv)
        assertEquals(Piece(PieceKind.HEN, Owner.PLAYER1), after.board[sq(1, 3)])
    }

    @Test fun chickDoesNotPromoteBeforeFarRank() {
        val s = state(Owner.PLAYER1, "...", "...", ".C.", "...") // P1 chick at (1,1)
        val mv = Move.BoardMove(sq(1, 1), sq(1, 2), promote = false)
        assertTrue(mv in MoveGenerator.pseudoLegal(s))
        val after = MoveApplier.apply(s, mv)
        assertEquals(Piece(PieceKind.CHICK, Owner.PLAYER1), after.board[sq(1, 2)])
    }

    @Test fun droppedChickOnFarRankStaysChickAndCannotMove() {
        val s = state(
            Owner.PLAYER1, "...", "...", "...", "...",
            hands = com.heitorvrb.animalshogi.engine.model.Hands(p1 = mapOf(PieceKind.CHICK to 1)),
        )
        val after = MoveApplier.apply(s, Move.Drop(PieceKind.CHICK, sq(0, 3)))
        assertEquals(Piece(PieceKind.CHICK, Owner.PLAYER1), after.board[sq(0, 3)])
        assertTrue(
            MoveGenerator.pieceTargets(after.board, sq(0, 3)).isEmpty(),
            "a chick dropped on the far rank has no legal moves until recaptured",
        )
    }
}
