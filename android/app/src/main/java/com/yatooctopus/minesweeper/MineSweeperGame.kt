package com.yatooctopus.minesweeper

import kotlin.random.Random

/**
 * Port of the original Siv3D MineSweeper/Game.{h,cpp} logic.
 *
 * Board cells (1..BOARD_SIZE) use the original state codes:
 * - 0: safe, closed
 * - 1: safe, opened
 * - 2: bomb, opened
 * - 3: bomb, closed
 */
class MineSweeperGame(
    val boardSize: Int = 8,
    val bombCountTotal: Int = 8,
    private val random: Random = Random.Default
) {
    enum class State {
        START,
        GAME,
        CLEAR,
        END
    }

    var state: State = State.START
        private set

    private val arraySize = boardSize + 2
    private val col = Array(arraySize) { IntArray(arraySize) }
    private val bombCount = Array(arraySize) { IntArray(arraySize) }
    private val flagged = Array(arraySize) { BooleanArray(arraySize) }
    private val sum = IntArray(4)
    private var isFirstMove = true

    private val dirR = intArrayOf(1, 0, -1, 0, -1, -1, 1, 1)
    private val dirC = intArrayOf(0, 1, 0, -1, -1, 1, -1, 1)

    init {
        start()
    }

    fun start() {
        clearBoard()
        state = State.START
        deployBomb()
    }

    fun beginGame() {
        if (state == State.START) {
            state = State.GAME
        }
    }

    fun restartToStart() {
        clearBoard()
        state = State.START
        deployBomb()
    }

    fun resetInGame() {
        clearBoard()
        state = State.GAME
        deployBomb()
    }

    fun getCellState(row: Int, column: Int): Int = col[row][column]

    fun getAdjacentBombCount(row: Int, column: Int): Int = bombCount[row][column]

    fun isFlagged(row: Int, column: Int): Boolean = flagged[row][column]

    fun flagCount(): Int {
        var count = 0
        for (r in 1..boardSize) {
            for (c in 1..boardSize) {
                if (flagged[r][c]) count++
            }
        }
        return count
    }

    fun remainingBombs(): Int = bombCountTotal - flagCount()

    fun toggleFlag(row: Int, column: Int) {
        if (state != State.GAME) return
        if (!inBounds(row, column)) return
        val cell = col[row][column]
        if (cell == 1 || cell == 2) return
        flagged[row][column] = !flagged[row][column]
    }

    fun tapCell(row: Int, column: Int) {
        if (state != State.GAME) return
        if (!inBounds(row, column)) return
        if (flagged[row][column]) return

        // Match original behavior: guarantee the first tap lands on a safe cell with 0 adjacent bombs.
        if (isFirstMove) {
            while (true) {
                clearBoard(keepFlags = true)
                deployBomb()
                if (col[row][column] == 0 && bombCount[row][column] == 0) {
                    break
                }
            }
            isFirstMove = false
        }

        when (col[row][column]) {
            0 -> open(row, column)
            3 -> {
                col[row][column] = 2
                state = State.END
            }
        }

        if (state == State.GAME && sum[0] == 0) {
            state = State.CLEAR
        }
    }

    private fun open(row: Int, column: Int) {
        if (!inBounds(row, column)) return
        if (col[row][column] != 0) return

        flagged[row][column] = false
        col[row][column] = 1
        sum[0] -= 1

        if (bombCount[row][column] == 0) {
            for (i in 0 until 8) {
                open(row + dirR[i], column + dirC[i])
            }
        }
    }

    private fun countBombsAndStates() {
        for (r in 1..boardSize) {
            for (c in 1..boardSize) {
                var count = 0
                for (i in 0 until 8) {
                    if (col[r + dirR[i]][c + dirC[i]] == 3) {
                        count++
                    }
                }
                bombCount[r][c] = count
                sum[col[r][c]]++
            }
        }
    }

    private fun clearBoard(keepFlags: Boolean = false) {
        for (r in 0 until arraySize) {
            for (c in 0 until arraySize) {
                col[r][c] = 0
                bombCount[r][c] = 0
                if (!keepFlags) {
                    flagged[r][c] = false
                }
            }
        }
        for (k in sum.indices) {
            sum[k] = 0
        }
        isFirstMove = true
    }

    private fun deployBomb() {
        while (true) {
            for (i in 0 until bombCountTotal) {
                val r = random.nextInt(1, boardSize + 1)
                val c = random.nextInt(1, boardSize + 1)
                col[r][c] = 3
            }
            countBombsAndStates()
            if (sum[3] == bombCountTotal) {
                break
            }
            clearBoard(keepFlags = true)
        }
    }

    private fun inBounds(row: Int, column: Int): Boolean {
        return row in 1..boardSize && column in 1..boardSize
    }
}
