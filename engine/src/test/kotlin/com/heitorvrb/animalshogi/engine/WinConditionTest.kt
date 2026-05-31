package com.heitorvrb.animalshogi.engine

import com.heitorvrb.animalshogi.engine.model.Move
import com.heitorvrb.animalshogi.engine.model.Owner
import com.heitorvrb.animalshogi.engine.model.Result
import com.heitorvrb.animalshogi.engine.rules.MoveApplier
import com.heitorvrb.animalshogi.engine.rules.MoveGenerator
import com.heitorvrb.animalshogi.engine.rules.RuleEngine
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The two v1 win conditions: catch the Lion, and the safe Lion "Try". */
class WinConditionTest {

    @Test fun catchingTheLionWins() {
        val s = state(Owner.PLAYER1, "...", ".l.", ".L.", "...") // P1 lion (1,1), P2 lion (1,2)
        val mv = Move.BoardMove(sq(1, 1), sq(1, 2))
        assertTrue(mv in RuleEngine.legalMoves(s), "capturing the enemy Lion is legal")
        val after = MoveApplier.apply(s, mv)
        assertEquals(Result.P1_WINS, RuleEngine.evaluate(after, Owner.PLAYER1, mv))
    }

    @Test fun lionReachingFarRankSafelyWins() {
        // P1 lion at (1,2); far rank (row 3) is free and unattacked. P2 lion sits harmlessly at (1,0).
        val s = state(Owner.PLAYER1, "...", ".L.", "...", ".l.")
        val mv = Move.BoardMove(sq(1, 2), sq(1, 3))
        assertTrue(mv in RuleEngine.legalMoves(s))
        val after = MoveApplier.apply(s, mv)
        assertEquals(Result.P1_WINS, RuleEngine.evaluate(after, Owner.PLAYER1, mv))
    }

    @Test fun lionTryIntoAttackedSquareIsIllegalAndNotAWin() {
        // P2 giraffe at (0,3) attacks (1,3); P2 lion at (2,3). P1 lion at (1,2) may not Try into (1,3).
        val s = state(Owner.PLAYER1, "g.l", ".L.", "...", "...")
        val tryMove = Move.BoardMove(sq(1, 2), sq(1, 3))
        assertTrue(tryMove in MoveGenerator.pseudoLegal(s), "the move is reachable...")
        assertFalse(tryMove in RuleEngine.legalMoves(s), "...but illegal because the Lion would be captured")
    }

    @Test fun noLegalMoveIsALossForSideToMove() {
        // Board fully packed with PLAYER2 pieces (one lion), empty hand: P2 to move has no reply.
        val s = state(Owner.PLAYER2, "ggg", "eee", "ccc", "lhg")
        assertTrue(RuleEngine.legalMoves(s).isEmpty())
        val dummy = Move.BoardMove(sq(0, 0), sq(0, 1))
        assertEquals(Result.P1_WINS, RuleEngine.evaluate(s, Owner.PLAYER1, dummy))
    }
}
