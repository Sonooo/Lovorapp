package com.example.data.games

import com.example.data.p2p.DrawStroke
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class TicTacToeState(
    val board: List<String> = List(9) { "" }, // "", "X", "O"
    val nextSymbol: String = "X",
    val winnerSymbol: String = "", // "", "X", "O", "DRAW"
    val winningIndices: List<Int> = emptyList(),
    val hostSymbol: String = "X"
)

@JsonClass(generateAdapter = true)
data class ConnectFourState(
    val cols: Int = 7,
    val rows: Int = 6,
    // Row-major flattened size 42: "", "R", "Y"
    val board: List<String> = List(42) { "" },
    val nextColor: String = "R",
    val winnerColor: String = "", // "", "R", "Y", "DRAW"
    val winningIndices: List<Int> = emptyList(),
    val lastDropIndex: Int = -1
)

@JsonClass(generateAdapter = true)
data class DrawGuessMessage(
    val senderName: String,
    val text: String,
    val isCorrect: Boolean = false
)

@JsonClass(generateAdapter = true)
data class DrawGuessState(
    val word: String = "Sunflowers",
    val hint: String = "Warm garden blooms",
    val drawerRole: String = "HOST", // "HOST" or "PARTNER"
    val strokes: List<DrawStroke> = emptyList(),
    val guesses: List<DrawGuessMessage> = emptyList(),
    val solvedBy: String = ""
)

object GameLogic {
    val drawPrompts: List<Pair<String, String>> = listOf(
        "Coffee Cup" to "Morning ritual drink",
        "Paper Airplane" to "Folded note that flies",
        "Crescent Moon" to "Night sky curve",
        "Strawberry" to "Sweet red berry",
        "Rain Umbrella" to "Stay dry together",
        "Hot Air Balloon" to "Floating pastel basket",
        "Campfire" to "Cozy outdoor warmth",
        "Ice Cream Cone" to "Melting summer scoop",
        "Lighthouse" to "Coastal guiding beam",
        "Sunflower" to "Follows the sunlight",
        "Bicycle" to "Two wheels for a stroll",
        "Sailboat" to "Drifts with the breeze",
        "Teapot" to "Pours a warm cup",
        "Pine Tree" to "Mountain cabin silhouette",
        "Shooting Star" to "Make a quiet wish"
    )

    fun checkTicTacToeWinner(board: List<String>): Pair<String, List<Int>> {
        val lines = listOf(
            listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
            listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
            listOf(0, 4, 8), listOf(2, 4, 6)
        )
        for (line in lines) {
            val a = board[line[0]]
            if (a.isNotEmpty() && a == board[line[1]] && a == board[line[2]]) {
                return a to line
            }
        }
        return if (board.none { it.isEmpty() }) "DRAW" to emptyList() else "" to emptyList()
    }

    fun dropConnectFourDisc(state: ConnectFourState, col: Int): ConnectFourState? {
        if (col !in 0 until state.cols || state.winnerColor.isNotEmpty()) return null
        var targetRow = -1
        for (r in (state.rows - 1) downTo 0) {
            if (state.board[r * state.cols + col].isEmpty()) {
                targetRow = r
                break
            }
        }
        if (targetRow == -1) return null
        val mutable = state.board.toMutableList()
        val dropIdx = targetRow * state.cols + col
        mutable[dropIdx] = state.nextColor

        val (winner, winLine) = checkConnectFourWinner(mutable, state.rows, state.cols)
        return state.copy(
            board = mutable,
            nextColor = if (state.nextColor == "R") "Y" else "R",
            winnerColor = winner,
            winningIndices = winLine,
            lastDropIndex = dropIdx
        )
    }

    private fun checkConnectFourWinner(
        board: List<String>,
        rows: Int,
        cols: Int
    ): Pair<String, List<Int>> {
        val directions = listOf(0 to 1, 1 to 0, 1 to 1, 1 to -1)
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val color = board[r * cols + c]
                if (color.isEmpty()) continue
                for ((dr, dc) in directions) {
                    val cells = mutableListOf<Int>()
                    var ok = true
                    for (step in 0 until 4) {
                        val nr = r + dr * step
                        val nc = c + dc * step
                        if (nr !in 0 until rows || nc !in 0 until cols || board[nr * cols + nc] != color) {
                            ok = false
                            break
                        }
                        cells.add(nr * cols + nc)
                    }
                    if (ok) return color to cells
                }
            }
        }
        return if (board.none { it.isEmpty() }) "DRAW" to emptyList() else "" to emptyList()
    }
}
