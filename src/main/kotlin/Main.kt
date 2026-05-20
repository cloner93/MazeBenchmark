import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import ui.MazeApp
import viewmodel.MazeViewModel

/**
 * Application entry point.
 *
 * ViewModel is created here (outside Compose) so it survives window recompositions.
 * We call [MazeViewModel.shutdown] when the window closes to cancel all coroutines
 * cleanly — this is the top-level structured concurrency boundary.
 */
fun main() = application {
    val viewModel = MazeViewModel()

    // Eagerly generate first maze so the app is not blank on launch
    viewModel.newMaze()

    val windowState = rememberWindowState(
        placement = WindowPlacement.Maximized
    )

    Window(
        onCloseRequest = {
            viewModel.shutdown()
            exitApplication()
        },
        title = "Maze Algorithm Benchmarker",
        state = windowState,
        resizable = true
    ) {
        MazeApp(viewModel = viewModel)
    }
}
