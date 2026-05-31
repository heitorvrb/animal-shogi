package com.heitorvrb.animalshogi.engine

import com.heitorvrb.animalshogi.engine.model.Hands
import com.heitorvrb.animalshogi.engine.model.Move
import com.heitorvrb.animalshogi.engine.model.Owner
import com.heitorvrb.animalshogi.engine.model.Piece
import com.heitorvrb.animalshogi.engine.model.PieceKind
import com.heitorvrb.animalshogi.engine.model.Square
import com.heitorvrb.animalshogi.engine.rules.MoveApplier
import com.heitorvrb.animalshogi.engine.rules.RuleEngine
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Captures (owner flip, Hen→Chick demotion) and drops (re-boarding, no restrictions). */
class DropCaptureTest {

    @Test fun captureFlipsOwnerAndGoesToHand() {
        val s = state(Owner.PLAYER1, "...", "...", ".g.", ".L.") // P1 lion (1,0), P2 giraffe (1,1)
        val after = MoveApplier.apply(s, Move.BoardMove(sq(1, 0), sq(1, 1)))
        assertEquals(Piece(PieceKind.LION, Owner.PLAYER1), after.board[sq(1, 1)])
        assertNull(after.board[sq(1, 0)])
        assertEquals(1, after.hands.count(Owner.PLAYER1, PieceKind.GIRAFFE))
        assertEquals(Owner.PLAYER2, after.sideToMove)
    }

    @Test fun capturingHenPutsChickInHand() {
        val s = state(Owner.PLAYER1, "...", "...", ".h.", ".L.") // P2 hen at (1,1)
        val after = MoveApplier.apply(s, Move.BoardMove(sq(1, 0), sq(1, 1)))
        assertEquals(1, after.hands.count(Owner.PLAYER1, PieceKind.CHICK))
        assertEquals(0, after.hands.count(Owner.PLAYER1, PieceKind.HEN))
    }

    @Test fun capturedLionIsNotAddedToHand() {
        val s = state(Owner.PLAYER1, "...", "...", ".l.", ".L.")
        val after = MoveApplier.apply(s, Move.BoardMove(sq(1, 0), sq(1, 1)))
        assertEquals(Hands.EMPTY, after.hands)
    }

    @Test fun dropPlacesPieceDecrementsHandAndFlipsTurn() {
        val s = state(
            Owner.PLAYER1, "...", "...", "...", "...",
            hands = Hands(p1 = mapOf(PieceKind.CHICK to 1)),
        )
        val after = MoveApplier.apply(s, Move.Drop(PieceKind.CHICK, sq(1, 1)))
        assertEquals(Piece(PieceKind.CHICK, Owner.PLAYER1), after.board[sq(1, 1)])
        assertEquals(0, after.hands.count(Owner.PLAYER1, PieceKind.CHICK))
        assertEquals(Owner.PLAYER2, after.sideToMove)
    }

    @Test fun dropHasNoRestrictions() {
        // P1 to move with a chick already on file 1 and another in hand; both lions present.
        val s = state(
            Owner.PLAYER1, ".l.", "...", ".C.", ".L.",
            hands = Hands(p1 = mapOf(PieceKind.CHICK to 1)),
        )
        val emptyCount = Square.all.count { s.board[it] == null }
        val drops = RuleEngine.legalMoves(s)
            .filterIsInstance<Move.Drop>()
            .filter { it.kind == PieceKind.CHICK }
            .map { it.to }
            .toSet()

        // Every empty square is a legal drop — no nifu, no last-rank ban, no drop-mate ban.
        assertEquals(emptyCount, drops.size)
        assertTrue(sq(1, 2) in drops, "two chicks on one file is allowed")
        assertTrue(sq(0, 3) in drops && sq(2, 3) in drops, "dropping on the far rank is allowed")
    }
}
