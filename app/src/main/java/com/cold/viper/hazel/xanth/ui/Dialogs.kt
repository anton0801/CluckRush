package com.cold.viper.hazel.xanth.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.cold.viper.hazel.xanth.game.Act
import com.cold.viper.hazel.xanth.game.GameDialog
import com.cold.viper.hazel.xanth.game.GameViewModel
import com.cold.viper.hazel.xanth.game.Page
import com.cold.viper.hazel.xanth.game.Pref
import com.cold.viper.hazel.xanth.game.ProfileRules
import com.cold.viper.hazel.xanth.game.Puzzle
import kotlin.math.max

/** #modal: the gold-framed dialog over a dark backdrop. Back and the close button dismiss it. */
@Composable
fun DialogHost(vm: GameViewModel) {
    val dialog = vm.dialog ?: return
    val blocker = remember { MutableInteractionSource() }
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(css("#150724bd"))
            .clickable(blocker, indication = null) {}
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        val vw = maxWidth.value
        val vh = maxHeight.value
        CompositionLocalProvider(LocalDims provides Dims(vw, vh), LocalMotion provides vm.profile.motion) {
            key(dialogKey(dialog)) {
                val appear = remember { Animatable(if (vm.profile.motion) 0f else 1f) }
                LaunchedEffect(Unit) { appear.animateTo(1f, tween(180, easing = LinearOutSlowInEasing)) }
                Column(
                    Modifier
                        .width(minOf(vw - 22f, 455f).dp)
                        .heightIn(max = (vh - 26f).dp)
                        .graphicsLayer {
                            alpha = appear.value
                            val scale = 0.96f + 0.04f * appear.value
                            scaleX = scale
                            scaleY = scale
                        }
                        .goldPanel()
                        .padding(3.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    DialogTop(dialogTitle(vm, dialog)) { vm.onAct(Act.Close) }
                    DialogBody(vm, dialog)
                    vm.dialogStatus?.let { Para(it, color = css("#ffbb91"), weight = 850) }
                }
            }
        }
    }
}

private fun dialogKey(dialog: GameDialog): Any = when (dialog) {
    is GameDialog.Reward -> "reward-${dialog.id}"
    else -> dialog::class
}

private fun dialogTitle(vm: GameViewModel, dialog: GameDialog): String = when (dialog) {
    GameDialog.Settings -> "Settings"
    GameDialog.Help -> "How to Play"
    GameDialog.Hint -> "Hint"
    GameDialog.Restart -> "Restart Level"
    GameDialog.Boosters -> "Boosters"
    GameDialog.Stuck -> if (vm.game?.state?.left == 0) "Out of Moves" else "No Moves Left"
    is GameDialog.TryAnother -> "Try Another Move"
    is GameDialog.Complete -> "Level Complete"
    is GameDialog.Reward -> dialog.title
    is GameDialog.UnlockOutfit -> "Unlock Outfit"
}

@Composable
private fun DialogTop(title: String, onClose: () -> Unit) {
    val dims = LocalDims.current
    Box(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .drawBehind {
                    // .dialog-top::after — a thin gold rule with a pearl in the middle.
                    val width = minOf(size.width * 0.65f, 210.dp.toPx())
                    val y = size.height - 3.dp.toPx()
                    val left = (size.width - width) / 2f
                    drawRect(
                        Brush.horizontalGradient(
                            0f to Color.Transparent, 0.34f to css("#ba805a"), 0.5f to css("#ffdf9e"),
                            0.66f to css("#ba805a"), 1f to Color.Transparent,
                            startX = left, endX = left + width,
                        ),
                        Offset(left, y - 0.5.dp.toPx()), Size(width, 1.dp.toPx()),
                    )
                    drawCircle(css("#ffdda1"), 3.dp.toPx(), Offset(size.width / 2f, y))
                }
                .padding(start = 47.dp, end = 47.dp, top = 8.dp, bottom = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            GameText(
                title, dims.clamp(1.12f.rem, dims.cqw(5f), 1.58f.rem),
                color = css("#fff1d3"), weight = 900, lineHeight = 1.13f, letterSpacing = -0.025f,
                shadow = shadow(css("#270e34"), 2f, 2f),
            )
        }
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .offset(y = 3.dp)
                .size(44.dp)
                .pressable(true, onClick = onClose),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier
                    .matchParentSize()
                    .padding(5.dp)
                    .drawBehind {
                        val r = CornerRadius(11.dp.toPx())
                        drawRoundRect(css("#210e34a8"), Offset(0f, 2.dp.toPx()), size, r)
                        drawRoundRect(
                            Brush.verticalGradient(0f to css("#744276"), 0.76f to css("#40204f")),
                            cornerRadius = r,
                        )
                        drawRoundRect(css("#ffdaa966"), Offset(1.dp.toPx(), 1.dp.toPx()), Size(size.width - 2.dp.toPx(), 1.dp.toPx()))
                        drawRoundRect(css("#e6b878"), cornerRadius = r, style = Stroke(1.dp.toPx()))
                    },
            )
            Glyph("close", Modifier.size(16.dp))
        }
    }
}

/** #modal p: centred body copy. */
@Composable
private fun Para(text: String, size: Float = 16f, color: Color = Cream, weight: Int = 500) {
    GameText(
        text, size, Modifier.fillMaxWidth().padding(horizontal = 4.8.dp, vertical = 9.6.dp),
        color = color, weight = weight, lineHeight = 1.38f,
    )
}

/** .wide: a full-width button with a little space above it. */
private val Wide = Modifier.fillMaxWidth().padding(top = 12.8.dp)

/**
 * .dialog-actions: buttons wrap onto lines, each starting at 110 dp (or its content width)
 * and sharing the spare width of its line, like flex: 1 1 110px with flex-wrap.
 */
@Composable
private fun DialogActions(content: @Composable () -> Unit) {
    val wrapped: @Composable () -> Unit = { CompositionLocalProvider(LocalLabelLines provides 2, content = content) }
    Layout(wrapped, Modifier.fillMaxWidth().padding(top = 10.4.dp)) { measurables, constraints ->
        val gap = 5.dp.roundToPx()
        val basis = 110.dp.roundToPx()
        val width = constraints.maxWidth
        val wanted = measurables.map { minOf(width, max(basis, it.minIntrinsicWidth(Constraints.Infinity))) }
        val lines = mutableListOf<MutableList<Int>>()
        var used = 0
        wanted.forEachIndexed { index, size ->
            val line = lines.lastOrNull()
            if (line == null || used + gap + size > width) {
                lines += mutableListOf(index)
                used = size
            } else {
                line += index
                used += gap + size
            }
        }
        val placed = arrayOfNulls<Placeable>(measurables.size)
        val lineHeights = lines.map { line ->
            val spare = width - line.sumOf { wanted[it] } - gap * (line.size - 1)
            val sizes = line.map { wanted[it] + spare / line.size }
            val height = line.indices.maxOf { measurables[line[it]].maxIntrinsicHeight(sizes[it]) }
            line.forEachIndexed { slot, index ->
                placed[index] = measurables[index].measure(Constraints.fixed(sizes[slot], height))
            }
            height
        }
        val total = lineHeights.sum() + gap * (lines.size - 1).coerceAtLeast(0)
        layout(width, total) {
            var y = 0
            lines.forEachIndexed { row, line ->
                var x = 0
                line.forEach { index ->
                    val placeable = placed[index]!!
                    placeable.place(x, y)
                    x += placeable.width + gap
                }
                y += lineHeights[row] + gap
            }
        }
    }
}

@Composable
private fun DialogBody(vm: GameViewModel, dialog: GameDialog) {
    when (dialog) {
        GameDialog.Settings -> SettingsBody(vm)
        GameDialog.Help -> HelpBody(vm)
        GameDialog.Hint -> {
            Para("Highlight the next move in a solution.")
            ActionButton(null, { vm.onAct(Act.UseHint) }, Wide, Gem.Gold, glyph = "hint", coins = 25)
        }
        GameDialog.Restart -> {
            Para("Your current moves will be reset.")
            ActionButton("Restart", { vm.onAct(Act.Retry) }, Wide, Gem.Ruby, glyph = "reset")
        }
        GameDialog.Boosters -> BoostersBody(vm)
        GameDialog.Stuck -> StuckBody(vm)
        is GameDialog.TryAnother -> {
            Para(dialog.reason)
            DialogActions {
                ActionButton("Undo", { vm.onAct(Act.Undo) }, gem = Gem.Blue, glyph = "undo", enabled = vm.game?.history?.isNotEmpty() == true)
                ActionButton("Boosters", { vm.onAct(Act.Boosters) }, gem = Gem.Teal, glyph = "boost")
            }
        }
        is GameDialog.Complete -> CompleteBody(vm, dialog)
        is GameDialog.Reward -> RewardBody(vm, dialog)
        is GameDialog.UnlockOutfit -> UnlockBody(vm, dialog.index)
    }
}

// ---- settings and help -------------------------------------------------------------------

@Composable
private fun SettingsBody(vm: GameViewModel) {
    val profile = vm.profile
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.6.dp)) {
        ToggleRow("Music", "music", profile.music) { vm.onAct(Act.Toggle(Pref.Music)) }
        ToggleRow("Sound", "sound", profile.sound) { vm.onAct(Act.Toggle(Pref.Sound)) }
        ToggleRow("Motion", "star", profile.motion) { vm.onAct(Act.Toggle(Pref.Motion)) }
    }
    DialogActions {
        ActionButton("How to Play", { vm.onAct(Act.Help) }, gem = Gem.Blue, glyph = "help")
        if (vm.page == Page.Play) {
            ActionButton("Level Map", { vm.onAct(Act.Map) }, gem = Gem.Purple, glyph = "map")
            ActionButton("Main Menu", { vm.onAct(Act.Home) }, gem = Gem.Ruby, glyph = "home")
        }
    }
}

@Composable
private fun ToggleRow(label: String, glyph: String, on: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(13.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .pressable(true, onClick)
            .background(Brush.verticalGradient(listOf(css("#674374"), css("#402246"))), shape)
            .border(1.dp, css("#c38c56"), shape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(28.dp), contentAlignment = Alignment.Center) { Glyph(glyph, Modifier.size(26.dp)) }
        GameText(label, 16f, Modifier.weight(1f), weight = 850, align = TextAlign.Start, maxLines = 1)
        Switch(on)
    }
}

/** .switch: a pill with On/Off and a gold knob. */
@Composable
private fun Switch(on: Boolean) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        Modifier
            .width(72.dp)
            .height(32.dp)
            .background(if (on) css("#176854") else css("#4b2446"), shape)
            .drawBehind {
                drawRoundRect(
                    Brush.verticalGradient(0f to css("#210a28"), 0.25f to Color.Transparent),
                    cornerRadius = CornerRadius(size.height / 2f),
                )
            }
            .border(1.dp, css("#e9b966"), shape)
            .padding(horizontal = 7.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GameText(if (on) "On" else "Off", 0.76f.rem, Modifier.weight(1f), color = css("#fff3d6"), weight = 700, lineHeight = 1f, maxLines = 1)
        Box(Modifier.width(22.dp), contentAlignment = Alignment.Center) {
            val saturation = if (on) 1f else 0.35f
            Box(
                Modifier
                    .size(20.dp)
                    .drawBehind {
                        drawCircle(css("#291239"), center = Offset(size.width / 2f, size.height / 2f + 2.dp.toPx()))
                        drawCircle(
                            Brush.radialGradient(
                                0f to saturate(css("#fff6a5"), saturation),
                                0.72f to saturate(css("#eaa334"), saturation),
                                1f to saturate(css("#854316"), saturation),
                                center = Offset(size.width * 0.3f, size.height * 0.24f),
                                radius = size.width * 0.9f,
                            ),
                        )
                    },
            )
        }
    }
}

/** CSS saturate(): pull a colour toward its luminance. */
private fun saturate(color: Color, amount: Float): Color {
    if (amount >= 1f) return color
    val gray = 0.2126f * color.red + 0.7152f * color.green + 0.0722f * color.blue
    return Color(
        gray + (color.red - gray) * amount,
        gray + (color.green - gray) * amount,
        gray + (color.blue - gray) * amount,
        color.alpha,
    )
}

private val helpItems = listOf(
    "Pick an egg." to "Tap the front egg in a tray, then tap where it should go.",
    "Build a sum." to "Put an egg in the Forge, then add another. Choose numbers that add up to a chest order, for example 7 + 8 = 15.",
    "Fill an order." to "Read two-egg recipes from left to right. Finish numbered chests in order.",
    "Free a pocket." to "A tray marked with + accepts an egg if the front egg is at least as large. Hold stores one egg.",
    "Unlock seals." to "A number sign on a tray points to the chest that opens it. A plain number counts opened chests. Each transfer uses one move.",
)

@Composable
private fun HelpBody(vm: GameViewModel) {
    val size = 0.93f.rem
    val style = TextStyle(color = Cream, fontSize = size.sp, fontWeight = FontWeight(500), lineHeight = 1.35f.em)
    Column(
        Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 12.dp, bottom = 8.8.dp),
        verticalArrangement = Arrangement.spacedBy(10.4.dp),
    ) {
        helpItems.forEachIndexed { index, (lead, rest) ->
            Row(Modifier.fillMaxWidth()) {
                BasicText("${index + 1}.", Modifier.width(30.dp).padding(end = 6.dp), style.copy(textAlign = TextAlign.End))
                BasicText(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight(800))) { append(lead) }
                        append(" ")
                        append(rest)
                    },
                    Modifier.weight(1f),
                    style,
                )
            }
        }
    }
    ActionButton("Got It", { vm.onAct(Act.Close) }, Wide, Gem.Teal)
}

// ---- boosters and setbacks ---------------------------------------------------------------

@Composable
private fun BoostersBody(vm: GameViewModel) {
    val session = vm.game ?: return
    val level = vm.levelNow()
    val sealed = level.trays.indices.any { Puzzle.sealed(level, session.state, it) }
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        ShopCard("Extra Moves", "Add three moves. Twice per attempt.", Modifier.weight(1f)) {
            ActionButton(null, { vm.onAct(Act.More) }, gem = Gem.Teal, glyph = "boost", coins = 70, enabled = session.extra < 6)
        }
        ShopCard(
            "Unseal Tray", if (sealed) "Unlock the first sealed tray." else "No tray is sealed right now.", Modifier.weight(1f),
        ) {
            ActionButton(null, { vm.onAct(Act.Unseal) }, gem = Gem.Purple, glyph = "lock", coins = 85, enabled = sealed)
        }
    }
}

@Composable
private fun ShopCard(title: String, text: String, modifier: Modifier, button: @Composable () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier
            .fillMaxHeight()
            .background(css("#542857"), shape)
            .border(1.dp, css("#b68272"), shape)
            .padding(horizontal = 5.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        GameText(title, 16f, weight = 800, lineHeight = 1.2f)
        GameText(text, 0.84f.rem, Modifier.fillMaxWidth().padding(vertical = 6.4.dp), weight = 500, lineHeight = 1.38f)
        button()
    }
}

@Composable
private fun DialogHen(image: String, modifier: Modifier = Modifier) {
    val dims = LocalDims.current
    ArtImage(
        image,
        modifier.fillMaxWidth(0.56f).height(minOf(dims.cqh(23f), 162f).dp),
        shadow = DropShadow(css("#25073597"), 5.dp, 4.dp),
    )
}

@Composable
private fun StuckBody(vm: GameViewModel) {
    val run = vm.game ?: return
    val exhausted = run.state.left == 0
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { DialogHen(vm.henImage(2)) }
    Para(
        if (exhausted) "Give yourself three more moves or take back your last move."
        else "Try a different egg order. You can undo your last move or start over.",
    )
    DialogActions {
        if (exhausted) {
            ActionButton("+3 Moves · 70", { vm.onAct(Act.More) }, gem = Gem.Teal, glyph = "boost", enabled = run.extra < 6)
        }
        ActionButton("Undo", { vm.onAct(Act.Undo) }, gem = Gem.Blue, glyph = "undo", enabled = run.history.isNotEmpty())
        ActionButton("Restart", { vm.onAct(Act.Retry) }, gem = Gem.Ruby, glyph = "reset")
    }
}

// ---- prizes ------------------------------------------------------------------------------

/** Value of a CSS keyframe track at progress [t] (0..1), with [easing] applied per segment. */
private fun track(t: Float, vararg frames: Pair<Float, Float>, easing: Easing = LinearEasing): Float {
    if (t <= frames.first().first) return frames.first().second
    for (i in 1 until frames.size) {
        val (at, value) = frames[i]
        if (t <= at) {
            val (from, start) = frames[i - 1]
            val local = if (at > from) (t - from) / (at - from) else 1f
            return start + (value - start) * easing.transform(local)
        }
    }
    return frames.last().second
}

/** Progress of an animation with [delay] and [duration] (ms) at [elapsed] ms, clamped like fill-mode: both. */
private fun phase(elapsed: Float, delay: Float, duration: Float): Float =
    ((elapsed - delay) / duration).coerceIn(0f, 1f)

/** A clock in milliseconds that runs once per [key], or sits at the end when motion is off. */
@Composable
private fun rememberClock(key: Any, length: Int, running: Boolean): Float {
    val clock = remember(key) { Animatable(if (running) 0f else length.toFloat()) }
    LaunchedEffect(key) {
        if (running) clock.animateTo(length.toFloat(), tween(length, easing = LinearEasing))
    }
    return clock.value
}

@Composable
private fun PrizeCoins(coins: Int, modifier: Modifier = Modifier) {
    val dims = LocalDims.current
    val size = dims.clamp(1.5f.rem, dims.cqw(9f), 2.5f.rem)
    Row(
        modifier.padding(horizontal = 4.8.dp, vertical = 9.6.dp),
        horizontalArrangement = Arrangement.spacedBy((size * 0.25f).dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ArtImage("coins", Modifier.size((size * 1.1f).dp))
        GameText(
            formatNumber(coins), size, color = css("#ffefab"), weight = 950, lineHeight = 1f, maxLines = 1,
            shadow = shadow(css("#411c31"), 3f, 2f),
        )
    }
}

@Composable
private fun CompleteBody(vm: GameViewModel, dialog: GameDialog.Complete) {
    val dims = LocalDims.current
    val motion = LocalMotion.current
    val elapsed = rememberClock("complete", 830, motion)
    val t = elapsed / 830f
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.6.dp),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            ArtImage(
                "chest-open",
                Modifier
                    .width(minOf(maxWidth.value * 0.65f, 260f).dp)
                    .height(minOf(dims.cqh(31f), 220f).dp)
                    .graphicsLayer {
                        alpha = track(t, 0f to 0f, 0.53f to 1f, 1f to 1f, easing = Spring)
                        val scale = track(t, 0f to 0.7f, 0.53f to 1.08f, 1f to 1f, easing = Spring)
                        scaleX = scale
                        scaleY = scale
                    },
                shadow = DropShadow(css("#200629cf"), 5.dp, 5.dp),
            )
        }
        Stars(dialog.rank, 31.dp)
        if (dialog.coins > 0) PrizeCoins(dialog.coins) else Para("Best reward already collected.")
    }
    DialogActions {
        if (dialog.final) {
            ActionButton("Level Map", { vm.onAct(Act.Map) }, gem = Gem.Teal, glyph = "arrow")
        } else {
            ActionButton("Next Level", { vm.onAct(Act.Next) }, gem = Gem.Teal, glyph = "arrow")
        }
        ActionButton("Play Again", { vm.onAct(Act.Retry) }, gem = Gem.Purple, glyph = "reset")
    }
}

private class Spill(val dx: Float, val dy: Float, val spin: Float)

private val spills = listOf(
    Spill(-112f, 56f, -120f), Spill(-74f, -89f, -35f), Spill(-33f, 85f, 140f),
    Spill(19f, -110f, 170f), Spill(53f, 85f, 35f), Spill(101f, -60f, 120f),
    Spill(113f, 45f, 200f), Spill(-92f, -22f, 184f), Spill(87f, 10f, -140f),
)

@Composable
private fun RewardBody(vm: GameViewModel, dialog: GameDialog.Reward) {
    val dims = LocalDims.current
    val playing = dialog.animate && vm.rewardRevealing
    val elapsed = rememberClock(dialog.id, 1600, dialog.animate)
    val ease = FastOutSlowInEasing
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        BoxWithConstraints(
            Modifier.fillMaxWidth().height(minOf(dims.cqh(40f), 310f).dp),
            contentAlignment = Alignment.Center,
        ) {
            val artWidth = minOf(maxWidth.value * 0.89f, 340f).dp
            val art = Modifier.width(artWidth).fillMaxHeight()
            if (dialog.animate) {
                // winding-chest: the closed chest rocks and fades as it opens.
                val w = phase(elapsed, 0f, 760f)
                ArtImage(
                    dialog.picture,
                    art.graphicsLayer {
                        alpha = track(w, 0f to 1f, 0.69f to 1f, 1f to 0f, easing = ease)
                        translationY = track(w, 0f to 0f, 0.18f to 0f, 0.45f to 3f, 0.69f to 0f, 1f to -10f, easing = ease) * density
                        rotationZ = track(w, 0f to 0f, 0.18f to 0f, 0.45f to -4f, 0.69f to 3f, 1f to 0f, easing = ease)
                        val scale = track(w, 0f to 1f, 0.18f to 1f, 0.45f to 0.98f, 0.69f to 1.035f, 1f to 1.13f, easing = ease)
                        scaleX = scale
                        scaleY = scale
                    },
                    shadow = DropShadow(css("#200629cf"), 5.dp, 5.dp),
                )
            }
            // lifted-chest: the open chest rises into place.
            val l = if (dialog.animate) phase(elapsed, 690f, 680f) else 1f
            ArtImage(
                "${dialog.picture}-open",
                art.graphicsLayer {
                    alpha = track(l, 0f to 0f, 0.46f to 1f, 1f to 1f, easing = Spring)
                    translationY = track(l, 0f to 8f, 0.46f to -10f, 1f to 0f, easing = Spring) * density
                    val scale = track(l, 0f to 0.92f, 0.46f to 1.04f, 1f to 1f, easing = Spring)
                    scaleX = scale
                    scaleY = scale
                },
                shadow = DropShadow(css("#200629cf"), 5.dp, 5.dp),
            )
            if (dialog.animate) {
                val b = phase(elapsed, 705f, 820f)
                val burst = track(b, 0f to 0f, 0.35f to 1f, 1f to 0f, easing = LinearOutSlowInEasing)
                if (burst > 0f) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .padding(horizontal = (maxWidth.value * 0.05f).dp, vertical = (maxHeight.value * 0.05f).dp)
                            .graphicsLayer {
                                alpha = burst
                                val scale = track(b, 0f to 0.65f, 0.35f to 1.15f, 1f to 0.65f, easing = LinearOutSlowInEasing)
                                scaleX = scale
                                scaleY = scale
                            }
                            .drawBehind {
                                drawOval(
                                    Brush.radialGradient(
                                        0f to css("#ffe687b5"), 0.67f to Color.Transparent,
                                        center = Offset(size.width / 2f, size.height / 2f),
                                        radius = maxOf(size.width, size.height) / 2f,
                                    ),
                                )
                            },
                    )
                }
                val s = phase(elapsed, 730f, 840f)
                if (s > 0f && s < 1f) {
                    val coinTop = maxHeight.value * 0.46f
                    spills.forEach { spill ->
                        ArtImage(
                            "coins",
                            Modifier
                                .align(Alignment.TopStart)
                                .offset(x = (maxWidth.value / 2f - 16f).dp, y = coinTop.dp)
                                .size(32.dp)
                                .graphicsLayer {
                                    alpha = track(s, 0f to 0f, 0.25f to 1f, 0.75f to 1f, 1f to 0f, easing = LinearOutSlowInEasing)
                                    val move = LinearOutSlowInEasing.transform(s)
                                    translationX = spill.dx * move * density
                                    translationY = (6f + (spill.dy - 6f) * move) * density
                                    rotationZ = spill.spin * move
                                    val scale = 0.4f + 0.3f * move
                                    scaleX = scale
                                    scaleY = scale
                                },
                        )
                    }
                }
            }
        }
        // appear-prize
        val p = if (dialog.animate) phase(elapsed, 940f, 390f) else 1f
        PrizeCoins(
            dialog.coins,
            Modifier.graphicsLayer {
                alpha = Spring.transform(p).coerceIn(0f, 1f)
                translationY = 9f * (1f - Spring.transform(p)) * density
            },
        )
        ActionButton(
            "Collect", { vm.onAct(Act.Close) },
            Wide.graphicsLayer { alpha = if (playing) 0f else 1f },
            Gem.Teal, enabled = !playing,
        )
    }
}

@Composable
private fun UnlockBody(vm: GameViewModel, index: Int) {
    val item = ProfileRules.outfits.getOrNull(index) ?: return
    val look = looks[item.style] ?: looks.getValue("classic")
    Box(
        Modifier
            .fillMaxWidth()
            .background(
                Brush.radialGradient(0f to look.spot, 0.55f to look.floor, 0.9f to css("#341a4e")),
                RoundedCornerShape(15.dp),
            )
            .padding(9.dp),
        contentAlignment = Alignment.Center,
    ) {
        DialogHen(item.image)
    }
    Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        GameText(item.name, 1.15f.rem, weight = 800, lineHeight = 1.2f)
        Para(item.note, size = 0.83f.rem, color = css("#f7dbbf"))
    }
    GemButton({ vm.onAct(Act.BuyOutfit(index)) }, Wide, Gem.Gold) { spec ->
        Label(spec, "Unlock")
        Currency(spec, item.cost)
    }
}
