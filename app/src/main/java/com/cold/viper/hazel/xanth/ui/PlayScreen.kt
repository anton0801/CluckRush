package com.cold.viper.hazel.xanth.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.cold.viper.hazel.xanth.game.Act
import com.cold.viper.hazel.xanth.game.GameViewModel
import com.cold.viper.hazel.xanth.game.Level
import com.cold.viper.hazel.xanth.game.Puzzle
import com.cold.viper.hazel.xanth.game.PuzzleState
import com.cold.viper.hazel.xanth.game.Ref
import com.cold.viper.hazel.xanth.game.Status
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

/** Sizes of the play layout, following the --slot variable and the media queries of style.css. */
private class PlayMetrics(dims: Dims, rows: Int, trays: Int) {
    private val five = rows >= 5
    private val deep = rows >= 4
    private val fiveShort = five && dims.maxH620

    val slot = when {
        five && dims.maxH620 -> dims.clamp(32f, minOf(dims.cqw(11.6f), dims.cqh(7.35f)), 51f)
        five -> dims.clamp(34f, minOf(dims.cqw(13f), dims.cqh(7.62f)), 57f)
        deep && dims.maxH620 -> dims.ch(35f, 8f, 58f)
        deep && dims.maxH730 -> dims.clamp(38f, minOf(dims.cqw(14f), dims.cqh(8.5f)), 57f)
        deep -> dims.clamp(42f, minOf(dims.cqw(14.5f), dims.cqh(9f)), 62f)
        dims.maxH730 -> dims.clamp(40f, minOf(dims.cqw(15f), dims.cqh(10f)), 64f)
        else -> dims.clamp(45f, minOf(dims.cqw(16f), dims.cqh(10.5f)), 74f)
    }
    val gap = if (dims.maxH730) 5f else dims.ch(3f, 1.2f, 10f)
    val padH = dims.cw(7f, 3f, 16f)
    val ordersMin = when {
        fiveShort -> 80f
        dims.maxH730 -> 91f
        else -> dims.ch(103f, 20f, 190f)
    }
    val henHeight = when {
        fiveShort -> 77f
        dims.maxH730 -> minOf(dims.cqh(16f), 104f)
        else -> dims.ch(90f, 17f, 156f)
    }
    val henMinWidth = if (fiveShort) 63f else 78f
    val chestHeight = when {
        fiveShort -> 55f
        dims.maxH730 -> dims.ch(53f, 11f, 87f)
        else -> dims.ch(57f, 12f, 128f)
    }
    val forgeWidth = if (fiveShort) dims.cqh(29f) else dims.cqh(31f)
    val holdWidth = if (fiveShort) dims.cqh(12.2f) else dims.cqh(14f)
    val guideMin = if (dims.maxH730) 27f else 30f
    val titleMinHeight = if (dims.maxH620) 43f else dims.cw(48f, 13f, 64f)
    val boardGap = if (dims.narrow) 4f else dims.cw(4f, 2.1f, 12f)
    val trayPadTop = if (dims.narrow) 4f else 6f
    val trayPadH = dims.cw(2f, 1.1f, 7f)
    val control = dims.cw(44f, 12.5f, 59f)
    val controlGap = dims.cw(3f, 1.7f, 9f)
    val eggFont = dims.cw(1.04f.rem, 5.45f, 1.65f.rem)
    val eggFont3 = dims.cw(0.94f.rem, 4.75f, 1.47f.rem)
    val stationFont = dims.cw(0.88f.rem, 4.7f, 1.45f.rem)
    val stationFont3 = dims.cw(0.82f.rem, 4.25f, 1.3f.rem)
    val trayCount = trays
}

/** justify-content: space-between with a minimum gap. */
private class SpaceBetweenAtLeast(private val gap: Dp) : Arrangement.Vertical {
    override val spacing: Dp get() = gap
    override fun Density.arrange(totalSize: Int, sizes: IntArray, outPositions: IntArray) {
        val content = sizes.sum()
        val between = if (sizes.size > 1) max(gap.toPx(), (totalSize - content).toFloat() / (sizes.size - 1)) else 0f
        var y = 0f
        sizes.forEachIndexed { index, size ->
            outPositions[index] = y.roundToInt()
            y += size + between
        }
    }
}

/** Pulse of the "Follow the glow" highlight (guide-glow keyframes). */
private class Pulse(val glow: Float, val color: Color)

@Composable
fun PlayScreen(vm: GameViewModel) {
    val session = vm.game ?: return
    val dims = LocalDims.current
    val motion = LocalMotion.current
    val level = vm.levelNow()
    val state = session.state
    val index = session.index
    val rows = maxOf(2, (level.slots ?: level.trays.map { it.size }).maxOrNull() ?: 2)
    val m = remember(dims.w, dims.h, rows, state.stacks.size) { PlayMetrics(dims, rows, state.stacks.size) }
    val hint = vm.hint
    val selected = vm.selected
    val guide = level.guide != null && session.status == Status.Playing
    val guideLine = if (guide && hint != null && index < 3) {
        when {
            selected == null -> if (session.history.isEmpty()) level.guide!! else "Pick the egg from ${vm.describe(hint.from)}."
            selected == hint.from -> "Place it in ${vm.describe(hint.to)}."
            else -> "Choose a highlighted destination."
        }
    } else {
        level.guide
    }
    val sources = remember(level, state) { Puzzle.moves(level, state) }
    val possible = if (selected == null) emptyList() else sources.filter { it.from == selected }
    val choice: (Ref) -> Boolean = { ref -> possible.any { it.to == ref } }
    val guidedSource: (Ref) -> Boolean = { ref -> hint != null && selected == null && hint.from == ref }
    val guidedTarget: (Ref) -> Boolean = { ref -> hint != null && selected == hint.from && hint.to == ref }

    val pulseClock = rememberInfiniteTransition(label = "guide")
    val pulseValue by pulseClock.animateFloat(
        0f, 1f, infiniteRepeatable(tween(1050), RepeatMode.Reverse), label = "pulse",
    )
    val pulseT = if (motion) pulseValue else 0f
    val pulse = Pulse(4f + 3f * pulseT, lerp(css("#9cf5ff"), css("#fff07d"), pulseT))

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to css("#130c222a"), 0.3f to css("#210c2e15"), 0.54f to css("#3216327b"), 1f to css("#20102ee3"),
                ),
            ),
    ) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = dims.h.dp)
                    .drawBehind { drawCounter() }
                    .padding(start = m.padH.dp, end = m.padH.dp, top = 8.dp, bottom = 10.dp),
                verticalArrangement = SpaceBetweenAtLeast(m.gap.dp),
            ) {
                PlayTop(vm, index, m)
                Orders(vm, level, state, m, choice, guidedTarget, pulse)
                GuideLine(
                    text = if (guide) guideLine.orEmpty() else when {
                        selected != null -> "Choose where to place the egg."
                        level.sequence -> "Finish the numbered chests in order."
                        level.slots != null -> "Use open tray pockets to free buried eggs."
                        else -> "Choose eggs that add up to an order."
                    },
                    quiet = !guide, minHeight = m.guideMin,
                )
                Board(vm, level, state, m, rows, selected, choice, guidedSource, guidedTarget, pulse)
                Stations(vm, state, m, selected, choice, guidedSource, guidedTarget, pulse)
                Controls(vm, session.history.isNotEmpty(), state.left, m)
            }
        }
    }
}

/** .play-layout::before — the workbench counter behind the lower half of the board. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCounter() {
    val top = size.height * 0.43f
    val bottom = size.height * 0.97f
    val area = Rect(0f, top, size.width, bottom)
    drawContext.canvas.saveLayer(area, Paint().apply { alpha = 0.86f })
    translate(0f, top) { drawWorkbench(size.width, bottom - top) }
    drawRect(
        Brush.verticalGradient(
            0f to Color.Transparent, 0.17f to Color.Black, 0.8f to Color.Black, 1f to Color.Transparent,
            startY = top, endY = bottom,
        ),
        topLeft = Offset(0f, top), size = Size(size.width, bottom - top), blendMode = BlendMode.DstIn,
    )
    drawContext.canvas.restore()
}

@Composable
private fun PlayTop(vm: GameViewModel, index: Int, m: PlayMetrics) {
    val dims = LocalDims.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).sizeIn(minWidth = 58.dp), contentAlignment = Alignment.CenterStart) {
            Balance(vm.profile.coins)
        }
        Box(
            Modifier
                .widthIn(min = dims.cw(124f, 39f, 218f).dp)
                .heightIn(min = m.titleMinHeight.dp)
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            ArtImage("title-ruby", Modifier.matchParentSize())
            val size = dims.cw(1f.rem, 5f, 1.6f.rem)
            GameText(
                "Level ${index + 1}", size, Modifier.padding(horizontal = 12.dp).padding(top = (size * 0.4f).dp, bottom = (size * 0.5f).dp),
                weight = 900, lineHeight = 1f, maxLines = 1, shadow = shadow(css("#4c111f"), 2f, 2f),
            )
        }
        Box(Modifier.weight(1f).sizeIn(minWidth = 58.dp), contentAlignment = Alignment.CenterEnd) {
            IconButton("gear", { vm.onAct(Act.Settings) }, size = if (dims.narrow) 44.dp else 48.dp)
        }
    }
}

// ---- chests and the hen ------------------------------------------------------------------

@Composable
private fun Orders(
    vm: GameViewModel,
    level: Level,
    state: PuzzleState,
    m: PlayMetrics,
    choice: (Ref) -> Boolean,
    guidedTarget: (Ref) -> Boolean,
    pulse: Pulse,
) {
    val dims = LocalDims.current
    val rowWidth = dims.w - m.padH * 2
    val henWidth = maxOf(m.henMinWidth, rowWidth * if (level.orders.size >= 3) 0.202f else 0.25f)
    Row(
        Modifier.fillMaxWidth().heightIn(min = m.ordersMin.dp).zIndex(2f),
        horizontalArrangement = Arrangement.spacedBy(dims.cw(0f, 1f, 5f).dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Bottom,
    ) {
        WorkshopHen(vm, Modifier.width(henWidth.dp).height(m.henHeight.dp))
        level.orders.indices.forEach { chest ->
            val ref = Ref.Chest(chest)
            OrderChest(
                vm, level, state, chest, m, Modifier.weight(1f),
                available = choice(ref), guided = guidedTarget(ref), pulse = pulse,
            )
        }
    }
}

@Composable
private fun WorkshopHen(vm: GameViewModel, modifier: Modifier) {
    val dims = LocalDims.current
    val motion = LocalMotion.current
    val pose = vm.pose
    val clock = remember { Animatable(1f) }
    LaunchedEffect(vm.speechTick) {
        if (motion && vm.speechTick > 0) {
            clock.snapTo(0f)
            clock.animateTo(1f, tween(if (pose == 2) 360 else 460, easing = LinearEasing))
        } else {
            clock.snapTo(1f)
        }
    }
    val t = clock.value
    Box(modifier) {
        ArtImage(
            vm.henImage(pose),
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    when (pose) {
                        1 -> {
                            // cheer: 0% scale .97 → 45% lift, tilt, scale 1.03 → 100% rest
                            val (lift, tilt, scale) = if (t < 0.45f) {
                                val p = Spring.transform(t / 0.45f)
                                Triple(-6f * p, -3f * p, 0.97f + (1.03f - 0.97f) * p)
                            } else {
                                val p = Spring.transform((t - 0.45f) / 0.55f)
                                Triple(-6f * (1 - p), -3f * (1 - p), 1.03f + (1f - 1.03f) * p)
                            }
                            translationY = lift * density
                            rotationZ = tilt
                            scaleX = scale
                            scaleY = scale
                        }
                        2 -> rotationZ = 4f * (if (t < 0.5f) t / 0.5f else (1f - t) / 0.5f)
                    }
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 1f)
                },
            alignment = Alignment.BottomCenter,
            shadow = DropShadow(css("#25073597"), 5.dp, 4.dp),
        )
        val speech = vm.speech
        if (speech.isNotEmpty()) {
            val arrive = remember(vm.speechTick) { Animatable(if (motion) 0f else 1f) }
            LaunchedEffect(vm.speechTick) { arrive.animateTo(1f, tween(240)) }
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .layout { measurable, constraints ->
                        val width = dims.cw(105f, 32f, 158f).dp.roundToPx()
                        val placeable = measurable.measure(Constraints(minWidth = width, maxWidth = width))
                        layout(constraints.minWidth, 0) {
                            placeable.place(2.dp.roundToPx(), 20.dp.roundToPx() - placeable.height)
                        }
                    }
                    .graphicsLayer {
                        alpha = arrive.value
                        translationY = (1f - arrive.value) * 4f * density
                    }
                    .drawBehind {
                        val r = CornerRadius(11.dp.toPx())
                        drawRoundRect(css("#1c0b33bd").copy(alpha = 0.45f), Offset(0f, 3.dp.toPx()), size, r)
                        drawRoundRect(Brush.verticalGradient(listOf(css("#fff8df"), css("#ffdf9d"))), cornerRadius = r)
                        drawRoundRect(css("#eca54e"), cornerRadius = r, style = Stroke(1.7.dp.toPx()))
                    }
                    .padding(horizontal = 8.dp, vertical = 5.dp),
            ) {
                GameText(
                    speech, dims.cw(0.62f.rem, 2.6f, 0.79f.rem), color = css("#341525"),
                    weight = 850, lineHeight = 1.12f, align = TextAlign.Start,
                )
            }
        }
    }
}

/** flash-chest / flash-forge: a quick bloom when a chest opens or eggs merge. */
@Composable
private fun Modifier.bloom(active: Boolean, tick: Int): Modifier {
    val motion = LocalMotion.current
    val clock = remember { Animatable(1f) }
    LaunchedEffect(tick, active) {
        if (active && motion) {
            clock.snapTo(0f)
            clock.animateTo(1f, tween(470, easing = LinearEasing))
        }
    }
    val t = clock.value
    val scale = if (t < 0.45f) 1f + 0.05f * Spring.transform(t / 0.45f) else 1.05f - 0.05f * Spring.transform((t - 0.45f) / 0.55f)
    return graphicsLayer { scaleX = scale; scaleY = scale }
}

@Composable
private fun OrderChest(
    vm: GameViewModel,
    level: Level,
    state: PuzzleState,
    chest: Int,
    m: PlayMetrics,
    modifier: Modifier,
    available: Boolean,
    guided: Boolean,
    pulse: Pulse,
) {
    val dims = LocalDims.current
    val ref = Ref.Chest(chest)
    val open = state.open[chest]
    val kind = if (chest == 1) "chest-blue" else "chest"
    val recipe = Puzzle.recipe(level, chest)
    val dispatch = level.delivery?.getOrNull(chest) ?: -1
    Box(
        modifier
            .pressable(!open, { vm.onAct(Act.Target(ref)) }, scaleOnPress = false)
            .selectionRing(available || guided, if (guided) pulse.glow else 4f, if (guided) pulse.color else css("#9cf5ff")),
    ) {
        Column(Modifier.fillMaxWidth().padding(bottom = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            ArtImage(
                if (open) "$kind-open" else kind,
                Modifier
                    .fillMaxWidth()
                    .height(m.chestHeight.dp)
                    .bloom(vm.flourish == ref, vm.flourishTick),
                shadow = DropShadow(css("#200629cf"), 5.dp, 5.dp),
            )
            val double = recipe.size > 1
            Row(
                Modifier
                    .widthIn(min = 57.dp)
                    .fillMaxWidth(0.93f)
                    .widthIn(max = 112.dp)
                    .heightIn(min = if (double) 31.dp else dims.cw(31f, 9f, 43f).dp)
                    .drawBehind { drawIvoryPlaque() }
                    .padding(start = if (double) 3.dp else 5.dp, end = if (double) 3.dp else 5.dp, top = 3.dp, bottom = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(if (double) 3.dp else 2.5.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (open) {
                    GameText("Open", dims.cw(0.88f.rem, 4.3f, 1.28f.rem), color = css("#365823"), weight = 900, lineHeight = 1f, maxLines = 1)
                } else {
                    if (!double) ArtImage("egg-2", Modifier.height(dims.cw(16f, 5.2f, 27f).dp).aspectRatio(0.745f))
                    recipe.forEachIndexed { step, value ->
                        if (step > 0) GameText("›", 0.8f.rem, color = css("#9d602e"), weight = 900, lineHeight = 1f)
                        val done = state.delivered[chest] > step
                        val next = state.delivered[chest] == step
                        val size = when {
                            !double -> dims.cw(1.1f.rem, 5.75f, 1.65f.rem)
                            value >= 100 -> dims.cw(0.82f.rem, 3.7f, 1.14f.rem)
                            else -> dims.cw(0.88f.rem, 4.1f, 1.25f.rem)
                        }
                        GameText(
                            if (done) "✓" else value.toString(), size,
                            color = if (done) css("#39713d") else if (next) css("#541b20") else css("#765246"),
                            weight = 900, lineHeight = 1f, letterSpacing = if (double) -0.04f else 0f, maxLines = 1,
                        )
                    }
                }
            }
        }
        if (level.sequence || chest in level.links) {
            Box(
                Modifier
                    .padding(start = 2.dp, top = 1.dp)
                    .sizeIn(minWidth = 18.dp, minHeight = 18.dp)
                    .background(Brush.verticalGradient(listOf(css("#974d8a"), css("#45154c"))), CircleShape)
                    .border(1.dp, css("#ffdf8a"), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                GameText("${chest + 1}", 0.66f.rem, color = css("#fff5ca"), weight = 850, lineHeight = 1f, shadow = shadow(css("#2c1437"), 1f, 0f))
            }
        }
        if (dispatch >= 0 && !open) {
            AddressBadge("T${dispatch + 1}", dispatch = true, Modifier.align(Alignment.TopEnd).padding(top = 1.dp, end = 1.dp))
        }
    }
}

@Composable
private fun AddressBadge(text: String, dispatch: Boolean, modifier: Modifier) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier
            .sizeIn(minWidth = 23.dp, minHeight = 17.dp)
            .background(
                if (dispatch) Brush.verticalGradient(listOf(css("#247d98"), css("#143858"))) else Brush.verticalGradient(listOf(css("#542a56"), css("#542a56"))),
                shape,
            )
            .border(1.dp, if (dispatch) css("#c6f5fa") else css("#e4a96c"), shape)
            .padding(horizontal = 4.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center,
    ) {
        GameText(text, 0.63f.rem, color = css("#edffff"), weight = 900, lineHeight = 1f, shadow = shadow(css("#192453"), 1f, 0f))
    }
}

@Composable
private fun GuideLine(text: String, quiet: Boolean, minHeight: Float) {
    val dims = LocalDims.current
    val shape = RoundedCornerShape(12.dp)
    Box(
        Modifier
            .padding(top = 3.dp)
            .fillMaxWidth()
            .heightIn(min = minHeight.dp)
            .background(if (quiet) css("#251229eb") else css("#321632f3"), shape)
            .border(1.dp, css("#eac0759c"), shape)
            .padding(horizontal = 7.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        GameText(text, dims.cw(0.64f.rem, 3.05f, 0.88f.rem), color = css("#fff0c6"), weight = 760, lineHeight = 1.15f)
    }
}

// ---- trays -------------------------------------------------------------------------------

@Composable
private fun Board(
    vm: GameViewModel,
    level: Level,
    state: PuzzleState,
    m: PlayMetrics,
    rows: Int,
    selected: Ref?,
    choice: (Ref) -> Boolean,
    guidedSource: (Ref) -> Boolean,
    guidedTarget: (Ref) -> Boolean,
    pulse: Pulse,
) {
    Row(
        Modifier.fillMaxWidth().padding(top = 7.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(m.boardGap.dp),
    ) {
        state.stacks.forEachIndexed { tray, eggs ->
            Tray(
                vm, level, state, tray, eggs, m, rows, Modifier.weight(1f),
                selected, choice, guidedSource, guidedTarget, pulse,
            )
        }
    }
}

@Composable
private fun Tray(
    vm: GameViewModel,
    level: Level,
    state: PuzzleState,
    tray: Int,
    eggs: List<Int>,
    m: PlayMetrics,
    rows: Int,
    modifier: Modifier,
    selected: Ref?,
    choice: (Ref) -> Boolean,
    guidedSource: (Ref) -> Boolean,
    guidedTarget: (Ref) -> Boolean,
    pulse: Pulse,
) {
    val dims = LocalDims.current
    val seal = Puzzle.sealed(level, state, tray)
    val capacity = level.slots?.getOrNull(tray) ?: rows
    val linked = level.links.getOrElse(tray) { -1 }
    val ref = Ref.Tray(tray)
    val radius = dims.cw(11f, 5f, 24f)
    val border = dims.cw(2f, 0.85f, 4f)
    Box(modifier) {
        Column(
            Modifier
                .fillMaxWidth()
                .drawBehind { drawTrayFrame(radius.dp.toPx(), border.dp.toPx()) }
                .padding(start = (m.trayPadH + border).dp, end = (m.trayPadH + border).dp, top = (m.trayPadTop + border).dp, bottom = (8f + border).dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            for (offset in 0 until rows) {
                Box(Modifier.fillMaxWidth().height(m.slot.dp), contentAlignment = Alignment.Center) {
                    when {
                        offset >= capacity -> Box(
                            Modifier
                                .fillMaxWidth(0.6f)
                                .height(2.dp)
                                .graphicsLayer { alpha = 0.2f }
                                .background(Brush.horizontalGradient(listOf(Color.Transparent, css("#ffcf83"), Color.Transparent))),
                        )
                        offset >= eggs.size -> {
                            if (offset == eggs.size && level.slots != null && !seal) {
                                TrayTarget(
                                    available = choice(ref), guided = guidedTarget(ref), pulse = pulse,
                                ) { vm.onAct(Act.Target(ref)) }
                            } else {
                                EmptyCup()
                            }
                        }
                        else -> {
                            val value = eggs[offset]
                            val exposed = offset == eggs.size - 1 && !seal
                            val font = if (value >= 100) m.eggFont3 else m.eggFont
                            if (!exposed) {
                                CoveredEgg(value, seal, font)
                            } else {
                                SourceEgg(
                                    value, font, picked = selected == ref, guided = guidedSource(ref), pulse = pulse,
                                ) { vm.onAct(Act.Source(ref)) }
                            }
                        }
                    }
                }
            }
        }
        ArtImage(
            "tray-jewel",
            Modifier
                .align(Alignment.BottomCenter)
                .offset(y = 6.dp)
                .width(dims.cw(24f, 9f, 47f).dp)
                .height(dims.cw(11f, 4.5f, 24f).dp),
        )
        if (level.delivery != null) {
            AddressBadge(
                "T${tray + 1}", dispatch = tray in level.delivery,
                Modifier.align(Alignment.TopStart).offset(x = 2.dp, y = (-6).dp),
            )
        }
        if (seal) {
            val shape = RoundedCornerShape(7.dp)
            Row(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-2).dp, y = (-7).dp)
                    .heightIn(min = 19.dp)
                    .background(Brush.verticalGradient(listOf(css("#6b3c72"), css("#2c163c"))), shape)
                    .border(1.dp, css("#f5cd84"), shape)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Glyph("lock", Modifier.size(11.dp))
                GameText(
                    if (linked >= 0) "#${linked + 1}" else "${level.unlocks.getOrElse(tray) { 0 }}",
                    0.68f.rem, color = css("#fff4cf"), weight = 850, lineHeight = 1f,
                )
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTrayFrame(radius: Float, border: Float) {
    val r = CornerRadius(radius)
    drawRoundRect(css("#14061c").copy(alpha = 0.35f), Offset(0f, 7.dp.toPx()), size, r)
    drawRoundRect(css("#703c22"), Offset(0f, 4.dp.toPx()), size, r)
    drawRoundRect(
        Brush.radialGradient(
            0f to css("#6c235a"), 0.75f to css("#290e36"), 1f to css("#551341"),
            center = Offset(size.width * 0.2f, size.height * 0.1f),
            radius = hypot(size.width * 0.8f, size.height * 0.9f),
        ),
        cornerRadius = r,
    )
    val half = border / 2f
    val inner = Size(size.width - border, size.height - border)
    drawRoundRect(css("#532238"), Offset(border, border), Size(size.width - border * 2, size.height - border * 2), CornerRadius(radius - border), style = Stroke(1.dp.toPx()))
    drawRoundRect(
        Brush.verticalGradient(0f to css("#fff1a7"), 0.25f to css("#ffdf85"), 1f to css("#eeb253")),
        Offset(half, half), inner, CornerRadius(radius - half), style = Stroke(border),
    )
}

/** .slot: an egg cup (egg-cup.webp), up to 110 dp wide, filling the row height. */
@Composable
private fun Cup(
    modifier: Modifier = Modifier,
    widthFraction: Float = 1f,
    lip: Boolean = false,
    content: @Composable BoxScope.() -> Unit = {},
) {
    Box(
        // .slot is min(100%, 110px) wide; .slot.empty is 92% of the tray column.
        (if (widthFraction < 1f) modifier.fillMaxWidth(widthFraction) else modifier.widthIn(max = 110.dp).fillMaxWidth())
            .fillMaxHeight(),
        contentAlignment = Alignment.Center,
    ) {
        ArtImage("egg-cup", Modifier.matchParentSize())
        Box(Modifier.matchParentSize().padding(1.dp), contentAlignment = Alignment.Center, content = content)
        if (lip) {
            // .slot::after — the front rim of the cup over the lower part of the egg.
            ArtImage("egg-cup", Modifier.matchParentSize().clipBand(0.73f, 1f))
        }
    }
}

/** Keeps only the horizontal band between [from] and [to] (fractions of the height). */
fun Modifier.clipBand(from: Float, to: Float): Modifier = drawWithContent {
    drawContext.canvas.save()
    drawContext.canvas.clipRect(0f, size.height * from, size.width, size.height * to)
    drawContent()
    drawContext.canvas.restore()
}

@Composable
private fun EmptyCup() = Cup(widthFraction = 0.92f)

@Composable
private fun SlotEgg(value: Int, font: Float, covered: Float? = null, lifted: Boolean = false) {
    Egg(
        value,
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                if (lifted) {
                    translationY = -2f * density
                    scaleX = 1.08f
                    scaleY = 1.08f
                }
            },
        fontSize = font, imageTop = 0.1f, imageHeight = 0.86f, numberShift = 0.03f, covered = covered,
    )
}

@Composable
private fun CoveredEgg(value: Int, sealed: Boolean, font: Float) {
    val dims = LocalDims.current
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Cup(lip = true) { SlotEgg(value, font, covered = if (sealed) 0.82f else 0.87f) }
        if (!sealed) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 1.dp, end = 1.dp)
                    .size(dims.cw(15f, 4.2f, 21f).dp)
                    .background(Brush.verticalGradient(listOf(css("#6b3c72"), css("#2c163c"))), CircleShape)
                    .border(1.dp, css("#f5cd84"), CircleShape),
                contentAlignment = Alignment.Center,
            ) { Glyph("lock", Modifier.size(11.dp)) }
        }
    }
}

@Composable
private fun SourceEgg(value: Int, font: Float, picked: Boolean, guided: Boolean, pulse: Pulse, onClick: () -> Unit) {
    Cup(
        Modifier
            .pressable(true, onClick, scaleOnPress = false)
            .selectionRing(picked || guided, if (guided) pulse.glow else 4f, if (guided) pulse.color else css("#9cf5ff")),
        lip = true,
    ) { SlotEgg(value, font, lifted = picked) }
}

@Composable
private fun TrayTarget(available: Boolean, guided: Boolean, pulse: Pulse, onClick: () -> Unit) {
    val dims = LocalDims.current
    val lit = available || guided
    Cup(
        Modifier
            .pressable(true, onClick, scaleOnPress = false)
            .graphicsLayer { alpha = if (lit) 1f else 0.78f }
            .drawBehind {
                if (available && !guided) {
                    drawOval(css("#6bbecb").copy(alpha = 0.45f), style = Stroke(6.dp.toPx()))
                    drawOval(css("#abecf7"), style = Stroke(1.5.dp.toPx()))
                }
            }
            .selectionRing(guided, pulse.glow, pulse.color),
        widthFraction = 0.92f,
    ) {
        GameText(
            "+", dims.cw(0.7f.rem, 3.4f, 1f.rem), Modifier.graphicsLayer { alpha = if (lit) 1f else 0.68f },
            color = css("#ffe2a1"), weight = 850, shadow = shadow(css("#35142d"), 1f, 0f),
        )
    }
}

// ---- forge, hold and the tool row ---------------------------------------------------------

@Composable
private fun Stations(
    vm: GameViewModel,
    state: PuzzleState,
    m: PlayMetrics,
    selected: Ref?,
    choice: (Ref) -> Boolean,
    guidedSource: (Ref) -> Boolean,
    guidedTarget: (Ref) -> Boolean,
    pulse: Pulse,
) {
    val dims = LocalDims.current
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Box(Modifier.weight(2.35f), contentAlignment = Alignment.BottomCenter) {
            Station(
                vm, Ref.Forge, "Forge", state.forge, m, selected, choice, guidedSource, guidedTarget, pulse,
                Modifier.widthIn(max = m.forgeWidth.dp).fillMaxWidth().aspectRatio(2.16f),
                art = "forge-art", cups = floatArrayOf(0.10f, 0.04f, 0.10f, 0.54f), twin = true,
                lip = 0.36f to 0.52f, labelBox = floatArrayOf(0.26f, 0.59f, 0.26f, 0f), labelAlign = Alignment.TopCenter,
                labelSize = dims.cw(0.78f.rem, 4f, 1f.rem), labelShadow = css("#4e102b"),
            )
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.BottomCenter) {
            Station(
                vm, Ref.Hold, "Hold", state.hold, m, selected, choice, guidedSource, guidedTarget, pulse,
                Modifier.widthIn(max = m.holdWidth.dp).fillMaxWidth().aspectRatio(1f),
                art = "hold-art", cups = floatArrayOf(0.13f, 0.01f, 0.13f, 0.62f), twin = false,
                lip = 0.18f to 0.35f, labelBox = floatArrayOf(0.12f, 0.42f, 0.12f, 0.34f),
                labelSize = dims.cw(0.76f.rem, 3.7f, 1f.rem), labelShadow = css("#50220f"),
            )
        }
    }
}

@Composable
private fun Station(
    vm: GameViewModel,
    ref: Ref,
    label: String,
    value: Int,
    m: PlayMetrics,
    selected: Ref?,
    choice: (Ref) -> Boolean,
    guidedSource: (Ref) -> Boolean,
    guidedTarget: (Ref) -> Boolean,
    pulse: Pulse,
    modifier: Modifier,
    art: String,
    cups: FloatArray,
    twin: Boolean,
    lip: Pair<Float, Float>,
    labelBox: FloatArray,
    labelAlign: Alignment = Alignment.Center,
    labelSize: Float,
    labelShadow: Color,
) {
    val hasTarget = choice(ref)
    val target = hasTarget || value == 0
    val guided = if (target) guidedTarget(ref) else guidedSource(ref)
    val ring = hasTarget || selected == ref || guided
    Box(
        modifier
            .pressable(true, { vm.onAct(if (target) Act.Target(ref) else Act.Source(ref)) }, scaleOnPress = false)
            .selectionRing(ring, if (guided) pulse.glow else 4f, if (guided) pulse.color else css("#9cf5ff"))
            .bloom(vm.flourish == ref, vm.flourishTick),
    ) {
        ArtImage(art, Modifier.matchParentSize())
        Row(
            Modifier.matchParentSize().inset(cups[0], cups[1], cups[2], cups[3]),
            horizontalArrangement = Arrangement.Center,
        ) {
            val font = if (value >= 100) m.stationFont3 else m.stationFont
            Box(Modifier.fillMaxWidth(if (twin) 0.47f else 0.88f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                Egg(value, Modifier.fillMaxSize(), fontSize = font, imageTop = 0.04f, imageHeight = 0.9f)
            }
            if (twin) Box(Modifier.fillMaxWidth(0.04f / 0.53f).fillMaxHeight())
            if (twin) Box(Modifier.fillMaxWidth().fillMaxHeight())
        }
        ArtImage(art, Modifier.matchParentSize().clipBand(lip.first, lip.second))
        Box(
            Modifier.matchParentSize().inset(labelBox[0], labelBox[1], labelBox[2], labelBox[3]).clipToBounds(),
            contentAlignment = labelAlign,
        ) {
            GameText(label, labelSize, weight = 850, lineHeight = 1.27f, maxLines = 1, shadow = shadow(labelShadow, 2f, 2f))
        }
    }
}

@Composable
private fun Controls(vm: GameViewModel, canUndo: Boolean, left: Int, m: PlayMetrics) {
    val dims = LocalDims.current
    val size = m.control.dp
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(m.controlGap.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton("undo", { vm.onAct(Act.Undo) }, size = size, enabled = canUndo, disabledBrightnessOnly = true)
        IconButton("hint", { vm.onAct(Act.Hint) }, size = size)
        Row(
            Modifier
                .weight(1f)
                .widthIn(min = 68.dp)
                .heightIn(min = size - 5.dp)
                .drawBehind { drawIvoryPlaque() }
                .padding(horizontal = 3.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val font = dims.cw(0.69f.rem, 3.7f, 1f.rem)
            val ink = shadow(css("#fff9e5"), 1f, 0f)
            GameText("Moves ", font, color = css("#501a1b"), weight = 900, shadow = ink, maxLines = 1, lineHeight = 1f)
            GameText(
                left.toString(), font * 1.25f,
                color = if (left <= 3) css("#9d2935") else css("#501a1b"), weight = 900, shadow = ink, maxLines = 1, lineHeight = 1f,
            )
        }
        IconButton("boost", { vm.onAct(Act.Boosters) }, size = size)
        IconButton("reset", { vm.onAct(Act.Replay) }, size = size)
    }
}
