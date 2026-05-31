package com.heitorvrb.animalshogi.engine

import com.heitorvrb.animalshogi.engine.model.Board
import com.heitorvrb.animalshogi.engine.model.GameState
import com.heitorvrb.animalshogi.engine.model.Hands
import com.heitorvrb.animalshogi.engine.model.Move
import com.heitorvrb.animalshogi.engine.model.Owner
import com.heitorvrb.animalshogi.engine.model.Piece
import com.heitorvrb.animalshogi.engine.model.PieceKind
import com.heitorvrb.animalshogi.engine.model.Result
import com.heitorvrb.animalshogi.engine.model.Square
import com.heitorvrb.animalshogi.engine.rules.MoveApplier
import com.heitorvrb.animalshogi.engine.rules.RuleEngine
import kotlin.random.Random

/**
 * A single playable game. Wraps the immutable [GameState] with a move-applying API and an
 * append-only [history] (retained now so draw rules / undo can be added later without rework).
 */
class Game private constructor(initial: GameState) {

    var state: GameState = initial
        private set

    private val _history = ArrayList<GameState>().apply { add(initial) }

    /** Every position reached, oldest first; `history.last() == state`. */
    val history: List<GameState> get() = _history

    val result: Result get() = state.result
    val sideToMove: Owner get() = state.sideToMove

    /** Legal moves in the current position (empty once the game is over). */
    fun legalMoves(): List<Move> = RuleEngine.legalMoves(state)

    /** Legal board moves originating at [from]. */
    fun legalMovesFrom(from: Square): List<Move.BoardMove> =
        legalMoves().filterIsInstance<Move.BoardMove>().filter { it.from == from }

    /** Squares onto which a held [kind] may be legally dropped. */
    fun legalDropTargets(kind: PieceKind): List<Square> =
        legalMoves().filterIsInstance<Move.Drop>().filter { it.kind == kind }.map { it.to }

    /** Applies an exact legal [move]. Throws if the game is over or the move is illegal. */
    fun apply(move: Move) {
        check(!state.result.isTerminal) { "Game already finished" }
        require(move in RuleEngine.legalMoves(state)) { "Illegal move: $move" }
        val mover = state.sideToMove
        val applied = MoveApplier.apply(state, move)
        val result = RuleEngine.evaluate(applied, mover, move)
        state = applied.copy(result = result)
        _history.add(state)
    }

    /** Convenience: play the legal board move [from] → [to], resolving promotion automatically. */
    fun move(from: Square, to: Square) {
        val mv = legalMovesFrom(from).firstOrNull { it.to == to }
            ?: throw IllegalArgumentException("Illegal move $from -> $to")
        apply(mv)
    }

    /** Convenience: drop a held [kind] onto [to]. */
    fun drop(kind: PieceKind, to: Square) = apply(Move.Drop(kind, to))

    companion object {
        /** The fixed starting position (per the rules and image). PLAYER1 is on the bottom. */
        fun initialBoard(): Board {
            var b = Board.EMPTY
            // PLAYER1 home (row 0): Elephant, Lion, Giraffe — Giraffe to the king's right.
            b = b.with(Square.of(0, 0), Piece(PieceKind.ELEPHANT, Owner.PLAYER1))
            b = b.with(Square.of(1, 0), Piece(PieceKind.LION, Owner.PLAYER1))
            b = b.with(Square.of(2, 0), Piece(PieceKind.GIRAFFE, Owner.PLAYER1))
            b = b.with(Square.of(1, 1), Piece(PieceKind.CHICK, Owner.PLAYER1))
            // PLAYER2 home (row 3): Giraffe, Lion, Elephant — mirrored from PLAYER2's perspective.
            b = b.with(Square.of(0, 3), Piece(PieceKind.GIRAFFE, Owner.PLAYER2))
            b = b.with(Square.of(1, 3), Piece(PieceKind.LION, Owner.PLAYER2))
            b = b.with(Square.of(2, 3), Piece(PieceKind.ELEPHANT, Owner.PLAYER2))
            b = b.with(Square.of(1, 2), Piece(PieceKind.CHICK, Owner.PLAYER2))
            return b
        }

        fun initialState(firstPlayer: Owner): GameState =
            GameState(board = initialBoard(), hands = Hands.EMPTY, sideToMove = firstPlayer)

        /** Start a game with an explicit first player. */
        fun newGame(firstPlayer: Owner): Game = Game(initialState(firstPlayer))

        /** Start a game with a randomly chosen first player (injectable RNG for tests). */
        fun newGame(rng: Random = Random.Default): Game =
            newGame(if (rng.nextBoolean()) Owner.PLAYER1 else Owner.PLAYER2)
    }
}
