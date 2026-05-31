package com.heitorvrb.animalshogi.engine

import com.heitorvrb.animalshogi.engine.model.Owner
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/** Initial setup, random first player, and basic Game flow. */
class SetupTest {

    @Test fun initialBoardMatchesTheSpecAndImage() {
        // Top row P2: giraffe, lion, elephant. Bottom row P1: elephant, lion, giraffe. Chicks centered.
        assertEquals(board("gle", ".c.", ".C.", "ELG"), Game.initialBoard())
    }

    @Test fun explicitFirstPlayerIsRespected() {
        assertEquals(Owner.PLAYER1, Game.newGame(Owner.PLAYER1).sideToMove)
        assertEquals(Owner.PLAYER2, Game.newGame(Owner.PLAYER2).sideToMove)
    }

    @Test fun randomFirstPlayerReachesBothSides() {
        assertEquals(Owner.PLAYER1, Game.newGame(FixedRandom(true)).sideToMove)
        assertEquals(Owner.PLAYER2, Game.newGame(FixedRandom(false)).sideToMove)
    }

    @Test fun openingHasLegalMovesAndPlaysOn() {
        val g = Game.newGame(Owner.PLAYER1)
        val moves = g.legalMoves()
        assertTrue(moves.isNotEmpty())

        val before = g.history.size
        g.apply(moves.first())
        assertEquals(Owner.PLAYER2, g.sideToMove)
        assertEquals(before + 1, g.history.size)
    }

    @Test fun illegalMoveIsRejected() {
        val g = Game.newGame(Owner.PLAYER1)
        // (0,0)->(0,1) is blocked by P1's own chick path / not a legal lion-less move from empty.
        assertFailsWith<IllegalArgumentException> { g.move(sq(0, 3), sq(0, 2)) } // moving an enemy piece
    }
}
