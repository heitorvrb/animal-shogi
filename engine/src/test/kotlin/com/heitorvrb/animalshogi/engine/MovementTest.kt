package com.heitorvrb.animalshogi.engine

import com.heitorvrb.animalshogi.engine.rules.MoveGenerator
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Per-piece movement: shapes, per-owner "forward", edge clipping, friendly blocking, capture. */
class MovementTest {

    private fun targets(rowsTopFirst: Array<String>, col: Int, row: Int) =
        MoveGenerator.pieceTargets(board(*rowsTopFirst), sq(col, row)).toSet()

    @Test fun lionMovesAllEightFromCenter() {
        val t = targets(arrayOf("...", "...", ".L.", "..."), 1, 1)
        assertEquals(
            setOf(sq(0, 0), sq(1, 0), sq(2, 0), sq(0, 1), sq(2, 1), sq(0, 2), sq(1, 2), sq(2, 2)),
            t,
        )
    }

    @Test fun giraffeMovesOrthogonalOnly() {
        val t = targets(arrayOf("...", "...", ".G.", "..."), 1, 1)
        assertEquals(setOf(sq(1, 2), sq(1, 0), sq(0, 1), sq(2, 1)), t)
    }

    @Test fun elephantMovesDiagonalOnly() {
        val t = targets(arrayOf("...", "...", ".E.", "..."), 1, 1)
        assertEquals(setOf(sq(0, 2), sq(2, 2), sq(0, 0), sq(2, 0)), t)
    }

    @Test fun chickMovesForwardForEachOwner() {
        // PLAYER1 forward is +row.
        assertEquals(setOf(sq(1, 2)), targets(arrayOf("...", "...", ".C.", "..."), 1, 1))
        // PLAYER2 forward is -row.
        assertEquals(setOf(sq(1, 1)), targets(arrayOf("...", ".c.", "...", "..."), 1, 2))
    }

    @Test fun henMovesGoldGeneralShape() {
        // PLAYER1 hen at (1,1): all but the two diagonally-backward squares (0,0) and (2,0).
        val t = targets(arrayOf("...", "...", ".H.", "..."), 1, 1)
        assertEquals(setOf(sq(0, 2), sq(1, 2), sq(2, 2), sq(0, 1), sq(2, 1), sq(1, 0)), t)
        assertTrue(sq(0, 0) !in t && sq(2, 0) !in t)
    }

    @Test fun henForwardDiffersByOwner() {
        // PLAYER2 hen at (1,2): forward is -row, so back-diagonals are (0,3),(2,3).
        val t = targets(arrayOf("...", ".h.", "...", "..."), 1, 2)
        assertEquals(setOf(sq(0, 1), sq(1, 1), sq(2, 1), sq(0, 2), sq(2, 2), sq(1, 3)), t)
        assertTrue(sq(0, 3) !in t && sq(2, 3) !in t)
    }

    @Test fun movesAreClippedAtEdges() {
        val t = targets(arrayOf("...", "...", "...", "L.."), 0, 0)
        assertEquals(setOf(sq(1, 0), sq(0, 1), sq(1, 1)), t)
    }

    @Test fun friendlyPieceBlocksButEnemyCanBeCaptured() {
        // Lion at (1,1); friendly chick ahead at (1,2) blocks that square.
        val blocked = targets(arrayOf("...", ".C.", ".L.", "..."), 1, 1)
        assertTrue(sq(1, 2) !in blocked)
        assertEquals(7, blocked.size)

        // Enemy giraffe ahead at (1,2) is a capture target.
        val capture = targets(arrayOf("...", ".g.", ".L.", "..."), 1, 1)
        assertTrue(sq(1, 2) in capture)
        assertEquals(8, capture.size)
    }

    @Test fun chickOnFarRankHasNoMoves() {
        assertTrue(targets(arrayOf(".C.", "...", "...", "..."), 1, 3).isEmpty())   // P1 at row 3
        assertTrue(targets(arrayOf("...", "...", "...", ".c."), 1, 0).isEmpty())   // P2 at row 0
    }
}
