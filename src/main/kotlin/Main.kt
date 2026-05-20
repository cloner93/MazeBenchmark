import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPosition
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import di.appModule
import org.koin.core.context.startKoin
import org.koin.core.context.GlobalContext.get
import ui.MazeApp
import viewmodel.MazeViewModel

/**
 * Application entry point.
 */
fun main() = application {
    // Initialize Dependency Injection
    startKoin {
        modules(appModule)
    }

    val viewModel: MazeViewModel = get().get()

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
