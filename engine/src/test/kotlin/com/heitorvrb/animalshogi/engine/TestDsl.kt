package com.heitorvrb.animalshogi.engine

import com.heitorvrb.animalshogi.engine.model.Board
import com.heitorvrb.animalshogi.engine.model.GameState
import com.heitorvrb.animalshogi.engine.model.Hands
import com.heitorvrb.animalshogi.engine.model.Owner
import com.heitorvrb.animalshogi.engine.model.Piece
import com.heitorvrb.animalshogi.engine.model.PieceKind
import com.heitorvrb.animalshogi.engine.model.Square
import kotlin.random.Random

/**
 * Test helpers for building positions from a compact text grid.
 *
 * Rows are given **top-first** (the first string is the top visual row = `row 3`, the last is
 * the bottom = `row 0`). Each string is exactly 3 chars. Uppercase = PLAYER1, lowercase =
 * PLAYER2, '.' = empty. Letters: L lion, G giraffe, E elephant, C chick, H hen.
 *
 * Example — the standard opening:
 * ```
 * board("gle",
 *       ".c.",
 *       ".C.",
 *       "ELG")
 * ```
 */
fun board(vararg rows: String): Board {
    require(rows.size == Square.ROWS) { "Expected ${Square.ROWS} rows, got ${rows.size}" }
    var b = Board.EMPTY
    for ((i, line) in rows.withIndex()) {
        require(line.length == Square.COLS) { "Row '$line' must be ${Square.COLS} chars" }
        val row = Square.ROWS - 1 - i // first line is the top row (row 3)
        for (col in 0 until Square.COLS) {
            parsePiece(line[col])?.let { b = b.with(Square.of(col, row), it) }
        }
    }
    return b
}

fun state(
    sideToMove: Owner,
    vararg rows: String,
    hands: Hands = Hands.EMPTY,
): GameState = GameState(board(*rows), hands, sideToMove)

private fun parsePiece(ch: Char): Piece? {
    if (ch == '.' || ch == ' ') return null
    val owner = if (ch.isUpperCase()) Owner.PLAYER1 else Owner.PLAYER2
    val kind = when (ch.uppercaseChar()) {
        'L' -> PieceKind.LION
        'G' -> PieceKind.GIRAFFE
        'E' -> PieceKind.ELEPHANT
        'C' -> PieceKind.CHICK
        'H' -> PieceKind.HEN
        else -> error("Unknown piece char '$ch'")
    }
    return Piece(kind, owner)
}

/** Deterministic [Random] whose `nextBoolean()` always returns [value]. */
class FixedRandom(private val value: Boolean) : Random() {
    override fun nextBits(bitCount: Int): Int = if (value) -1 else 0
}

fun sq(col: Int, row: Int) = Square.of(col, row)
