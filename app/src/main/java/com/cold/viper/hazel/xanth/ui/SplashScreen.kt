package com.cold.viper.hazel.xanth.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/** Shown while the app waits for attribution: the menu backdrop, the title, the hen and hopping eggs. */
@Composable
fun SplashScreen() {
    SplashBackdrop {
        Title()
        Spacer(Modifier.height(18.dp))
        BobbingHen(Modifier.fillMaxWidth(0.58f).widthIn(max = 260.dp))
        Spacer(Modifier.height(30.dp))
        HoppingEggs()
    }
}

/**
 * The menu backdrop with [content] centred on it, in the safe area. Same pinned font scale and
 * centred column as GameApp, so the hand-off to the menu is seamless.
 */
@Composable
fun SplashBackdrop(content: @Composable ColumnScope.() -> Unit) {
    val base = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(base.density, 1f)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Brush.radialGradient(0f to css("#58285d"), 0.77f to css("#160c21"))),
        ) {
            Box(
                Modifier
                    .align(Alignment.Center)
                    .fillMaxHeight()
                    .widthIn(max = 540.dp)
                    .fillMaxWidth()
                    .background(css("#341a42"))
                    .clipToBounds(),
            ) {
                Scene("menu")
                Column(
                    Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    content = content,
                )
            }
        }
    }
}

@Composable
private fun Title() {
    Box(Modifier.fillMaxWidth(0.82f).widthIn(max = 380.dp).aspectRatio(565f / 248f), contentAlignment = Alignment.Center) {
        ArtImage("title-ruby", Modifier.fillMaxSize())
        GameText(
            "Cluck Rush", 34f, Modifier.padding(bottom = 4.dp),
            weight = 1000, lineHeight = 1f, maxLines = 1,
            shadow = shadow(css("#4c111f"), 3f, 3f),
        )
    }
}

@Composable
private fun BobbingHen(modifier: Modifier) {
    val bob = rememberInfiniteTransition(label = "hen")
    val lift = bob.animateFloat(
        0f, -10f,
        infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "lift",
    )
    ArtImage(
        "hen-0",
        modifier
            .aspectRatio(378f / 440f)
            .graphicsLayer { translationY = lift.value * density },
        shadow = DropShadow(css("#1a0b2999"), 8.dp, 10.dp),
    )
}

/** Three eggs hopping one after another, as the loading indicator. */
@Composable
private fun HoppingEggs() {
    val clock = rememberInfiniteTransition(label = "eggs")
    val phase = clock.animateFloat(
        0f, 1f,
        infiniteRepeatable(tween(1300, easing = LinearEasing)),
        label = "phase",
    )
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Bottom) {
        listOf("egg-2", "egg-4", "egg-8").forEachIndexed { index, egg ->
            ArtImage(
                egg,
                Modifier
                    .size(width = 26.dp, height = 35.dp)
                    .graphicsLayer {
                        // Each egg hops during its own slice of the cycle and rests for the rest.
                        val t = ((phase.value - index * 0.2f) % 1f + 1f) % 1f
                        val hop = if (t < 0.4f) sin(t / 0.4f * PI).toFloat() else 0f
                        translationY = -hop * 16f * density
                    },
            )
        }
    }
}
