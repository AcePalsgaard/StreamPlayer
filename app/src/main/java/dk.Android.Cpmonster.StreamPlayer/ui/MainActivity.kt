package dk.Android.Cpmonster.StreamPlayer.ui

import android.os.Bundle
import androidx.activity.viewModels
import dk.Android.Cpmonster.StreamPlayer.ui.logic.StationViewModel
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import dk.Android.Cpmonster.StreamPlayer.data.SettingsManager
import dk.Android.Cpmonster.StreamPlayer.ui.logic.MediaControllerManager
import dk.Android.Cpmonster.StreamPlayer.ui.main.MainScreen
import dk.Android.Cpmonster.StreamPlayer.ui.theme.StreamPlayerTheme

// FragmentActivity (not ComponentActivity): MediaRouteButton shows its chooser via a FragmentManager.
class MainActivity : FragmentActivity() {
    private val settingsManager by lazy { SettingsManager(applicationContext) }
    private val mediaControllerManager by lazy { MediaControllerManager(applicationContext) }

    private val stationViewModel by viewModels<StationViewModel> {
        StationViewModel.provideFactory(settingsManager)
    }

    override fun onRestart() {
        super.onRestart()
        stationViewModel.triggerRefresh()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        mediaControllerManager.connect()

        setContent {
            StreamPlayerTheme {
                MainScreen(
                    stationViewModel = stationViewModel,
                    mediaControllerManager = mediaControllerManager,
                )
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        mediaControllerManager.release()
    }
}