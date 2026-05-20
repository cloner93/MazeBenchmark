package utils

import model.BenchmarkResult
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.awt.FileDialog
import java.awt.Frame

object ExportUtils {
    
    private val json = Json { prettyPrint = true }

    fun exportToJson(results: List<BenchmarkResult>) {
        val content = json.encodeToString(results)
        saveToFile(content, "benchmarks.json")
    }

    fun exportToCsv(results: List<BenchmarkResult>) {
        val header = "Algorithm,WallTime(ms),CalcTime(ms),PathLength,Explored,MemoryDelta,Coroutines,Result\n"
        val rows = results.joinToString("\n") { r ->
            val algorithm = r.algorithmName.substringBefore("—").trim()
            val resultStatus = when(r.result) {
                is model.SolveResult.Solved -> "Solved"
                is model.SolveResult.Unsolvable -> "Unsolvable"
                is model.SolveResult.Cancelled -> "Cancelled"
            }
            "$algorithm,${r.totalWallTime},${r.calcTimeMs},${r.pathLength},${r.cellsExplored},${r.memoryDeltaBytes},${r.coroutineJobsLaunched},$resultStatus"
        }
        saveToFile(header + rows, "benchmarks.csv")
    }

    private fun saveToFile(content: String, defaultName: String) {
        // Use AWT FileDialog for a native look and feel on Desktop
        val dialog = FileDialog(null as Frame?, "Save Benchmark", FileDialog.SAVE)
        dialog.file = defaultName
        dialog.isVisible = true
        val file = dialog.file
        val dir = dialog.directory
        if (file != null && dir != null) {
            try {
                File(dir, file).writeText(content)
                println("Export successful: ${File(dir, file).absolutePath}")
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
