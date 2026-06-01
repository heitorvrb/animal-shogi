package com.heitorvrb.animalshogi.vm

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.heitorvrb.animalshogi.engine.Game
import com.heitorvrb.animalshogi.engine.model.GameState
import com.heitorvrb.animalshogi.engine.model.Owner
import com.heitorvrb.animalshogi.engine.model.Piece
import com.heitorvrb.animalshogi.engine.model.PieceKind
import com.heitorvrb.animalshogi.engine.model.Result
import com.heitorvrb.animalshogi.engine.model.Square
import com.heitorvrb.animalshogi.engine.rules.CheckmatePicture
import com.heitorvrb.animalshogi.engine.rules.RuleEngine
import com.heitorvrb.animalshogi.engine.rules.describeCheckmate
import kotlin.random.Random

/** One entry in a player's captured-piece tray (komadai): a [kind] held [count] times. */
data class HandEntry(val kind: PieceKind, val count: Int)

/** Immutable snapshot the UI renders. Rebuilt after every interaction. */
data class GameUiState(
    val cells: List<Piece?>,            // 12 squares, indexed by Square.index
    val p1Hand: List<HandEntry>,
    val p2Hand: List<HandEntry>,
    val sideToMove: Owner,
    val selectedSquare: Square?,
    val selectedHandKind: PieceKind?,   // a held piece (of sideToMove) selected for dropping
    val legalTargets: Set<Square>,
    val attackedLionSquares: Set<Square>, // Lions currently under threat of capture (in check)
    val result: Result,
    val checkmate: CheckmatePicture? = null, // why the loser is trapped, when the game ended in mate
)

/**
 * Holds the engine [Game] and drives a tap-to-select-then-tap-to-move interaction (which also
 * covers drops). The current player's pieces and held pieces are selectable; opponent pieces and
 * any taps after the game ends are ignored.
 */
class GameViewModel : ViewModel() {

    private var game: Game = Game.newGame(Random.Default)
    private var selectedSquare: Square? = null
    private var selectedHandKind: PieceKind? = null

    var ui by mutableStateOf(buildState())
        private set

    fun onSquareTap(sq: Square) {
        if (game.result.isTerminal) return

        // A selection exists and the tapped square is a legal destination → play the move/drop.
        if ((selectedSquare != null || selectedHandKind != null) && sq in currentTargets()) {
            val from = selectedSquare
            val hand = selectedHandKind
            when {
                from != null -> game.move(from, sq)
                hand != null -> game.drop(hand, sq)
            }
            clearSelection()
            push()
            return
        }

        // Otherwise treat the tap as (re)selection.
        val piece = game.state.board[sq]
        if (piece != null && piece.owner == game.sideToMove) {
            if (selectedSquare == sq) clearSelection() else selectSquare(sq)
        } else {
            clearSelection()
        }
        push()
    }

    fun onHandPieceTap(owner: Owner, kind: PieceKind) {
        if (game.result.isTerminal) return
        if (owner != game.sideToMove) return
        if (game.state.hands.count(owner, kind) <= 0) return
        if (selectedHandKind == kind) clearSelection() else selectHand(kind)
        push()
    }

    fun onNewGame() {
        game = Game.newGame(Random.Default)
        clearSelection()
        push()
    }

    private fun currentTargets(): Set<Square> {
        val from = selectedSquare
        val hand = selectedHandKind
        return when {
            from != null -> game.legalMovesFrom(from).mapTo(HashSet()) { it.to }
            hand != null -> game.legalDropTargets(hand).toHashSet()
            else -> emptySet()
        }
    }

    private fun selectSquare(sq: Square) {
        selectedSquare = sq
        selectedHandKind = null
    }

    private fun selectHand(kind: PieceKind) {
        selectedHandKind = kind
        selectedSquare = null
    }

    private fun clearSelection() {
        selectedSquare = null
        selectedHandKind = null
    }

    private fun push() {
        ui = buildState()
    }

    private fun buildState(): GameUiState {
        val s = game.state
        // Only when the game is over: reconstruct the trapped-Lion picture for the loser, which is
        // non-null only for a checkmate (Lion on board and in check) — not for a Try or capture.
        val loser = when (s.result) {
            Result.P1_WINS -> Owner.PLAYER2
            Result.P2_WINS -> Owner.PLAYER1
            Result.ONGOING -> null
        }
        return GameUiState(
            cells = s.board.cells,
            p1Hand = handEntries(s.hands.of(Owner.PLAYER1)),
            p2Hand = handEntries(s.hands.of(Owner.PLAYER2)),
            sideToMove = s.sideToMove,
            selectedSquare = selectedSquare,
            selectedHandKind = selectedHandKind,
            legalTargets = currentTargets(),
            attackedLionSquares = attackedLions(s),
            result = s.result,
            checkmate = loser?.let { RuleEngine.describeCheckmate(s, it) },
        )
    }

    /** Squares of any Lion currently attacked by the opponent (in check). */
    private fun attackedLions(s: GameState): Set<Square> = buildSet {
        for (owner in Owner.entries) {
            if (RuleEngine.isLionAttacked(s.board, owner)) {
                s.board.find(PieceKind.LION, owner)?.let { add(it) }
            }
        }
    }

    private fun handEntries(hand: Map<PieceKind, Int>): List<HandEntry> =
        DROPPABLE_ORDER.mapNotNull { kind ->
            val n = hand[kind] ?: 0
            if (n > 0) HandEntry(kind, n) else null
        }

    companion object {
        private val DROPPABLE_ORDER = listOf(PieceKind.GIRAFFE, PieceKind.ELEPHANT, PieceKind.CHICK)
    }
}
