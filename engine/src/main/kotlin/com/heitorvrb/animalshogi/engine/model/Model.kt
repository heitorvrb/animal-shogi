package com.heitorvrb.animalshogi.engine.model

/**
 * The five piece types.
 *
 * [HEN] is a promoted [CHICK]; it moves like a shogi gold general (one square any
 * direction except diagonally backward). When a Hen is captured it reverts to a Chick.
 */
enum class PieceKind { LION, GIRAFFE, ELEPHANT, CHICK, HEN }

/**
 * The two players.
 *
 * Coordinate convention (the single source of truth for the whole engine):
 * - [PLAYER1] starts on the **bottom** home row (`row 0`) and moves "forward" toward
 *   **increasing** row. Its promotion / "Try" rank is `row 3`.
 * - [PLAYER2] starts on the **top** home row (`row 3`) and moves "forward" toward
 *   **decreasing** row. Its promotion / "Try" rank is `row 0`.
 *
 * [forwardDr] (the row delta of one forward step) is the ONLY place owner-specific
 * direction is encoded; piece movement is always expressed in "forward" terms and
 * multiplied by it.
 */
enum class Owner {
    PLAYER1, PLAYER2;

    val opponent: Owner get() = if (this == PLAYER1) PLAYER2 else PLAYER1

    /** Row delta of a single forward step: +1 for [PLAYER1], -1 for [PLAYER2]. */
    val forwardDr: Int get() = if (this == PLAYER1) 1 else -1
}

/** A piece is a [kind] owned by an [owner]. Ownership flips when the piece is captured. */
data class Piece(val kind: PieceKind, val owner: Owner)

/**
 * A board square, stored as a single index `row * COLS + col`.
 *
 * `col` is 0..2 left→right (fixed, neutral viewer); `row` is 0..3 where `row 0` is
 * PLAYER1's home (visually the bottom) and `row 3` is PLAYER2's home (visually the top).
 */
@JvmInline
value class Square(val index: Int) {
    val col: Int get() = index % COLS
    val row: Int get() = index / COLS

    override fun toString(): String = "($col,$row)"

    companion object {
        const val COLS = 3
        const val ROWS = 4
        const val COUNT = COLS * ROWS

        fun of(col: Int, row: Int): Square {
            require(inBounds(col, row)) { "Square out of bounds: ($col,$row)" }
            return Square(row * COLS + col)
        }

        fun inBounds(col: Int, row: Int): Boolean = col in 0 until COLS && row in 0 until ROWS

        /** All 12 squares, in index order. */
        val all: List<Square> = (0 until COUNT).map { Square(it) }
    }
}

/** Immutable 3×4 board of nullable pieces, indexed by [Square.index]. */
data class Board(val cells: List<Piece?>) {
    init { require(cells.size == Square.COUNT) { "Board needs ${Square.COUNT} cells, got ${cells.size}" } }

    operator fun get(sq: Square): Piece? = cells[sq.index]

    /** Returns a copy with [sq] set to [piece] (or cleared if null). */
    fun with(sq: Square, piece: Piece?): Board {
        val next = cells.toMutableList()
        next[sq.index] = piece
        return Board(next)
    }

    /** Returns a copy with [from] cleared and [placed] put on [to]. */
    fun moved(from: Square, to: Square, placed: Piece): Board {
        val next = cells.toMutableList()
        next[from.index] = null
        next[to.index] = placed
        return Board(next)
    }

    fun squaresOf(owner: Owner): List<Square> =
        Square.all.filter { cells[it.index]?.owner == owner }

    fun find(kind: PieceKind, owner: Owner): Square? =
        Square.all.firstOrNull { val p = cells[it.index]; p?.kind == kind && p.owner == owner }

    companion object {
        val EMPTY: Board = Board(List(Square.COUNT) { null })
    }
}

/**
 * Captured pieces held by each player ("hand" / komadai), as a count per [PieceKind].
 *
 * Only droppable kinds are ever stored (GIRAFFE, ELEPHANT, CHICK): a captured Hen is
 * demoted to Chick before it enters a hand, and a Lion ends the game so it is never held.
 * The map is kept canonical (no zero-valued entries) so two equal hands compare equal.
 */
data class Hands(
    val p1: Map<PieceKind, Int> = emptyMap(),
    val p2: Map<PieceKind, Int> = emptyMap(),
) {
    fun of(owner: Owner): Map<PieceKind, Int> = if (owner == Owner.PLAYER1) p1 else p2

    fun count(owner: Owner, kind: PieceKind): Int = of(owner)[kind] ?: 0

    fun add(owner: Owner, kind: PieceKind): Hands {
        val m = of(owner).toMutableMap()
        m[kind] = (m[kind] ?: 0) + 1
        return replace(owner, m)
    }

    fun remove(owner: Owner, kind: PieceKind): Hands {
        val m = of(owner).toMutableMap()
        val c = m[kind] ?: 0
        require(c > 0) { "No $kind in ${owner}'s hand" }
        if (c == 1) m.remove(kind) else m[kind] = c - 1
        return replace(owner, m)
    }

    private fun replace(owner: Owner, m: Map<PieceKind, Int>): Hands =
        if (owner == Owner.PLAYER1) copy(p1 = m) else copy(p2 = m)

    companion object { val EMPTY = Hands() }
}

/** Outcome of the game. v1 has no draws (catch the Lion or the Lion "Try" win only). */
enum class Result {
    ONGOING, P1_WINS, P2_WINS;

    val isTerminal: Boolean get() = this != ONGOING

    companion object {
        /** The result in which [owner] is the winner. */
        fun winFor(owner: Owner): Result = if (owner == Owner.PLAYER1) P1_WINS else P2_WINS
    }
}

/** A complete, immutable game position. History/repetition is tracked outside, in `Game`. */
data class GameState(
    val board: Board,
    val hands: Hands,
    val sideToMove: Owner,
    val result: Result = Result.ONGOING,
)

/** A single ply: either moving a piece on the board, or dropping a held piece. */
sealed interface Move {
    /**
     * Move the piece at [from] to [to]. [promote] is true exactly when a Chick reaches its
     * promotion rank by this move (promotion is mandatory and automatic in Animal Shogi).
     */
    data class BoardMove(val from: Square, val to: Square, val promote: Boolean = false) : Move

    /** Drop a held [kind] onto the empty square [to]; it becomes the dropping player's piece. */
    data class Drop(val kind: PieceKind, val to: Square) : Move
}
