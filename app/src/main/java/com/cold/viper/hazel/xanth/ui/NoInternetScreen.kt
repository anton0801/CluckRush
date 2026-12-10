package com.cold.viper.hazel.xanth.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Shown instead of the splash when the device is offline: a dialog-style card on the menu
 * backdrop. It stays until the app is restarted; [onRestart] does that.
 */
@Composable
fun NoInternetScreen(onRestart: () -> Unit) {
    SplashBackdrop {
        Column(
            Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .goldPanel()
                .padding(3.dp)
                .padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            GameText(
                "No Internet", 26f,
                color = css("#fff1d3"), weight = 900, lineHeight = 1.13f, letterSpacing = -0.025f,
                shadow = shadow(css("#270e34"), 2f, 2f),
            )
            Spacer(Modifier.height(14.dp))
            ArtImage(
                "hen-2",
                Modifier.fillMaxWidth(0.5f).height(150.dp),
                shadow = DropShadow(css("#25073597"), 5.dp, 4.dp),
            )
            GameText(
                "Check your Wi-Fi or mobile data, then tap Try Again to restart the game.", 16f,
                Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 12.dp),
                weight = 500, lineHeight = 1.38f,
            )
            ActionButton(
                "Try Again", onRestart,
                Modifier.fillMaxWidth().padding(top = 4.dp),
                Gem.Ruby, glyph = "reset",
            )
        }
    }
}
