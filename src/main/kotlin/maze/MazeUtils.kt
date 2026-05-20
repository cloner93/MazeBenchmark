package maze

import model.Cell
import model.CellState
import kotlin.random.Random

object MazeUtils {
    /**
     * Finds walls that separate two open areas and removes a subset of them
     * to create loops (turning the tree into a graph).
     */
    fun addLoops(cells: IntArray, dim: Int, random: Random) {
        for (r in 1 until dim - 1) {
            for (c in 1 until dim - 1) {
                val idx = r * dim + c
                if (cells[idx] == CellState.WALL.ordinal) {
                    val hOpen = cells[idx - 1] == CellState.OPEN.ordinal && 
                               cells[idx + 1] == CellState.OPEN.ordinal
                    val vOpen = cells[idx - dim] == CellState.OPEN.ordinal && 
                               cells[idx + dim] == CellState.OPEN.ordinal
                    
                    if ((hOpen || vOpen) && random.nextFloat() < 0.15f) {
                        cells[idx] = CellState.OPEN.ordinal
                    }
                }
            }
        }
    }

    /**
     * Walls off all open neighbours of [target], making it unreachable.
     */
    fun sealAroundCell(cells: IntArray, dim: Int, target: Cell) {
        val directions = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
        for ((dr, dc) in directions) {
            val nr = target.row + dr
            val nc = target.col + dc
            if (nr in 0 until dim && nc in 0 until dim) {
                cells[nr * dim + nc] = CellState.WALL.ordinal
            }
        }
    }
}
