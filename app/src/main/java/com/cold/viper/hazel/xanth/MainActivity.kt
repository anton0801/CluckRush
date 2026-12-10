package com.cold.viper.hazel.xanth

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.cold.viper.hazel.xanth.attribution.Attribution
import com.cold.viper.hazel.xanth.attribution.SplashViewModel
import com.cold.viper.hazel.xanth.game.GameViewModel
import com.cold.viper.hazel.xanth.ui.GameApp
import com.cold.viper.hazel.xanth.ui.NoInternetScreen
import com.cold.viper.hazel.xanth.ui.SplashScreen
import com.cold.viper.hazel.xanth.web.WebViewScreen
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val game: GameViewModel by viewModels()
    private val splash: SplashViewModel by viewModels()
    private var visible = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        // AppsFlyer starts with the splash, once the app is in front (a no-op after that). Reading
        // the state creates the splash model first, so an offline launch never starts it.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                if (splash.state.value == SplashViewModel.State.Loading) Attribution.start(this@MainActivity)
            }
        }
        setContent {
            val state by splash.state.collectAsStateWithLifecycle()
            when (val current = state) {
                SplashViewModel.State.Loading -> SplashScreen()
                SplashViewModel.State.NoInternet -> NoInternetScreen(onRestart = { RestartActivity.restart(this) })
                is SplashViewModel.State.WebView -> WebViewScreen(current.url)
                is SplashViewModel.State.Ready -> {
                    LaunchedEffect(Unit) { syncForeground() }
                    GameApp(game)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        visible = true
        syncForeground()
    }

    override fun onStop() {
        visible = false
        syncForeground()
        super.onStop()
    }

    /** The game counts as in front (music on) only once the splash is gone. */
    private fun syncForeground() = game.setForeground(visible && splash.state.value is SplashViewModel.State.Ready)
}
