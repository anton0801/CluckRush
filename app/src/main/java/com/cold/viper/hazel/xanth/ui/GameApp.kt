package com.cold.viper.hazel.xanth.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.cold.viper.hazel.xanth.game.Feedback
import com.cold.viper.hazel.xanth.game.GameViewModel
import com.cold.viper.hazel.xanth.game.Page

val Spring = CubicBezierEasing(0.2f, 0.75f, 0.27f, 1.16f)

@Composable
fun GameApp(vm: GameViewModel) {
    val base = LocalDensity.current
    // The web game sized text in px; pin font scaling so the layout keeps its proportions.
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
                Scene(vm.sceneName())
                BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                    val dims = Dims(maxWidth.value, maxHeight.value)
                    CompositionLocalProvider(LocalDims provides dims, LocalMotion provides vm.profile.motion) {
                        when (vm.page) {
                            Page.Home -> HomeScreen(vm)
                            Page.Map -> MapScreen(vm)
                            Page.Wardrobe -> WardrobeScreen(vm)
                            Page.Daily -> DailyScreen(vm)
                            Page.Weekly -> WeeklyScreen(vm)
                            Page.Challenges -> ChallengesScreen(vm)
                            Page.Play -> PlayScreen(vm)
                        }
                        FeedbackOverlay(vm.feedback)
                    }
                }
                DialogHost(vm)
            }
        }
    }
    BackHandler(enabled = vm.dialog != null || vm.page != Page.Home) { vm.onBack() }
}

/** #scene: the location backdrop with its shading, plus the extra sky band on road scenes. */
@Composable
fun Scene(name: String) {
    Box(Modifier.fillMaxSize()) {
        ArtImage("bg-$name", Modifier.fillMaxSize(), ContentScale.Crop)
        if (name.startsWith("road")) {
            ArtImage(
                "bg-$name",
                Modifier.fillMaxWidth().fillMaxHeight(0.44f).verticalMask(0f to 1f, 0.71f to 1f, 1f to 0f),
                ContentScale.Crop,
                alignment = BiasAlignment(0f, 0.5f),
            )
        }
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0f to css("#24103678"), 0.35f to Color.Transparent,
                    0.57f to css("#1b0a2f4d"), 1f to css("#1a0b29ef"),
                ),
            ),
        )
    }
}

/** #feedback: the short message that floats up over the board. */
@Composable
fun FeedbackOverlay(feedback: Feedback?) {
    feedback ?: return
    val dims = LocalDims.current
    val motion = LocalMotion.current
    key(feedback.id) {
        val clock = remember { Animatable(0f) }
        LaunchedEffect(Unit) {
            if (motion) clock.animateTo(1f, tween(1530, easing = LinearEasing))
        }
        val t = clock.value
        val alpha = if (!motion) 1f else when {
            t < 0.14f -> Spring.transform(t / 0.14f)
            t < 0.78f -> 1f
            else -> 1f - Spring.transform((t - 0.78f) / 0.22f)
        }.coerceIn(0f, 1f)
        val progress = if (motion) Spring.transform(t) else 0.5f
        val dy = 18f + (-25f - 18f) * progress
        val scale = 0.82f + (1.02f - 0.82f) * progress
        val size = if (feedback.warn) dims.cw(1.1f.rem, 6f, 1.8f.rem) else dims.cw(1.25f.rem, 7f, 2.3f.rem)
        Box(
            Modifier
                .fillMaxSize()
                .layout { measurable, constraints ->
                    val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0, maxWidth = (constraints.maxWidth * 0.95f).toInt()))
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        placeable.place((constraints.maxWidth - placeable.width) / 2, (constraints.maxHeight * 0.41f).toInt())
                    }
                },
        ) {
            GameText(
                feedback.text, size,
                Modifier.graphicsLayer {
                    this.alpha = alpha
                    translationY = dy * density
                    scaleX = scale
                    scaleY = scale
                },
                color = if (feedback.warn) css("#ffdbc5") else css("#fff8a6"),
                weight = 1000, lineHeight = 1.04f,
                shadow = shadow(css("#461332"), 4f, 3f),
                outline = css("#742247"), outlineWidth = 4f,
            )
        }
    }
}
