package com.heitorvrb.animalshogi.engine

import com.heitorvrb.animalshogi.engine.model.Owner
import com.heitorvrb.animalshogi.engine.rules.RuleEngine
import com.heitorvrb.animalshogi.engine.rules.Threat
import com.heitorvrb.animalshogi.engine.rules.describeCheckmate
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** [describeCheckmate] reconstructs the "no escape" picture from a finished position. */
class CheckmatePictureTest {

    /**
     * A genuine checkmate. P2's Lion sits in the (0,3) corner, checked by the Elephant at (1,2),
     * and all three reachable neighbours are covered:
     * ```
     * l . G      P2 lion (0,3) in check; P1 giraffe (2,3) covers (1,3)
     * . E .      P1 elephant (1,2) checks the lion
     * G C .      P1 giraffe (0,1) covers (0,2); P1 chick (1,1) covers (1,2)
     * . . L      P1 lion parked at (2,0)
     * ```
     * The lion cannot flee (every escape attacked) nor capture the checker (the chick defends it),
     * and P2 has no other pieces — so it is a real mate, side-to-move (P2) has no legal reply.
     */
    @Test fun describesARealCheckmate() {
        val s = state(Owner.PLAYER2, "l.G", ".E.", "GC.", "..L")
        assertTrue(RuleEngine.legalMoves(s).isEmpty(), "the position must be a real mate")

        val pic = RuleEngine.describeCheckmate(s, Owner.PLAYER2)
        assertNotNull(pic)
        assertEquals(Owner.PLAYER2, pic.loser)
        assertEquals(sq(0, 3), pic.lionSquare)
        assertEquals(listOf(sq(1, 2)), pic.checkers, "the elephant is the only checker")

        // All three reachable neighbours are blocked escapes.
        assertEquals(setOf(sq(1, 3), sq(0, 2), sq(1, 2)), pic.blockedEscapes.toSet())

        // Every blocked escape is actually attacked by at least one reported threat.
        for (esc in pic.blockedEscapes) {
            assertTrue(pic.threats.any { it.to == esc }, "escape $esc must have a covering threat")
        }
        // The check itself is an arrow from the elephant to the lion.
        assertTrue(Threat(sq(1, 2), sq(0, 3)) in pic.threats)
    }

    @Test fun nullWhenLionNotInCheck() {
        // Both lions present and far apart; P2's lion is not attacked → not a "no escape" loss.
        val s = state(Owner.PLAYER1, ".l.", "...", "...", ".L.")
        assertNull(RuleEngine.describeCheckmate(s, Owner.PLAYER2))
    }

    @Test fun nullWhenLionCaptured() {
        // P2 has no lion on the board (a Catch win) → nothing to draw.
        val s = state(Owner.PLAYER1, "...", "...", "...", ".L.")
        assertNull(RuleEngine.describeCheckmate(s, Owner.PLAYER2))
    }
}
