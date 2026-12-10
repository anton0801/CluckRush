package com.cold.viper.hazel.xanth.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cold.viper.hazel.xanth.game.Act
import com.cold.viper.hazel.xanth.game.GameViewModel
import com.cold.viper.hazel.xanth.game.ProfileRules
import com.cold.viper.hazel.xanth.game.Status
import kotlin.math.max

// ---- shared layout -----------------------------------------------------------------------

/** .subscreen: padded column over a soft purple wash; scrolls when the screen is short. */
@Composable
fun Subscreen(
    minHeight: Float? = null,
    gap: Dp = LocalDims.current.cw(8f, 2.6f, 15f).dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val dims = LocalDims.current
    Column(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(css("#34184066"), css("#1a0c33a9"))))
            .verticalScroll(rememberScrollState()),
    ) {
        val sized = if (minHeight != null) Modifier.height(max(dims.h, minHeight).dp) else Modifier
        Column(
            Modifier.fillMaxWidth().then(sized).padding(start = 11.dp, end = 11.dp, top = 11.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(gap),
            content = content,
        )
    }
}

@Composable
fun Heading(text: String, size: Float, modifier: Modifier = Modifier, letterSpacing: Float = -0.025f, color: Color = Cream, align: TextAlign = TextAlign.Start) {
    GameText(text, size, modifier, color = color, weight = 900, letterSpacing = letterSpacing, lineHeight = 1.1f, align = align)
}

@Composable
fun Body(text: String, size: Float, color: Color, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start, weight: Int = 600) {
    GameText(text, size, modifier, color = color, weight = weight, lineHeight = 1.26f, align = align)
}

private val dockModifier = Modifier
    .border(1.dp, css("#bb805e"), RoundedCornerShape(17.dp))
    .background(
        Brush.linearGradient(0f to css("#5d2e55"), 0.7f to css("#321a43"), start = Offset.Zero, end = Offset(900f, 330f)),
        RoundedCornerShape(17.dp),
    )
    .padding(horizontal = 10.dp, vertical = 9.dp)

// ---- home --------------------------------------------------------------------------------

@Composable
fun HomeScreen(vm: GameViewModel) {
    val dims = LocalDims.current
    val profile = vm.profile
    val unlocked = vm.unlocked()
    val current = profile.game
    val continuing = current != null && current.status != Status.Won
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Column(
            Modifier
                .fillMaxWidth()
                .height(max(dims.h, 510f).dp)
                .padding(start = 13.dp, end = 13.dp, top = 11.dp, bottom = 13.dp),
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Balance(profile.coins)
                IconButton("gear", { vm.onAct(Act.Settings) }, size = if (dims.narrow) 44.dp else 48.dp)
            }
            HeroHen(vm.henImage(0), Modifier.weight(1f).fillMaxWidth().heightIn(min = 150.dp))
            Column(
                Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.4.dp),
            ) {
                val playSize = dims.cw(1.5f.rem, 6.4f, 2.2f.rem)
                GemButton(
                    { vm.onAct(Act.Continue) },
                    Modifier.fillMaxWidth(0.72f).widthIn(max = 330.dp),
                    gem = Gem.Teal,
                    minHeight = dims.cw(56f, 16f, 74f).dp,
                    fontSize = playSize,
                ) { spec ->
                    Glyph("play", Modifier.size((spec.size * 1.45f).dp))
                    Label(spec, if (continuing) "Continue" else "Play", letterSpacing = 0.03f)
                }
                val stage = if (continuing) {
                    "Level ${current!!.index + 1}"
                } else {
                    "Level $unlocked · ${vm.chapters[(unlocked - 1) / 6].name}"
                }
                GameText(stage, 0.8f.rem, color = css("#ffdfaa"), weight = 780, shadow = shadow(css("#251131"), 2f, 3f))
                Row(Modifier.fillMaxWidth().padding(top = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val ready = ProfileRules.dailyStatus(profile).available
                    MenuTile("Levels", "map-art", 0, false, Modifier.weight(1f)) { vm.onAct(Act.Map) }
                    MenuTile("Wardrobe", "wardrobe-art", 1, false, Modifier.weight(1f)) { vm.onAct(Act.Wardrobe) }
                    MenuTile("Rewards", "day-calendar", 2, ready, Modifier.weight(1f)) { vm.onAct(Act.Daily) }
                    MenuTile("Challenges", "trophy-art", 3, false, Modifier.weight(1f)) { vm.onAct(Act.Challenges) }
                }
            }
        }
    }
}

@Composable
private fun HeroHen(image: String, modifier: Modifier) {
    val motion = LocalMotion.current
    val breathe = rememberInfiniteTransition(label = "breathe")
    val lift by breathe.animateFloat(
        0f, -4f,
        infiniteRepeatable(tween(2800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "lift",
    )
    BoxWithConstraints(modifier) {
        val height = minOf(maxHeight.value * 0.76f, 410f)
        ArtImage(
            image,
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = (maxHeight.value * 0.01f).dp)
                .graphicsLayer { translationY = if (motion) lift * density else 0f }
                .width(maxWidth * 0.7f)
                .height(height.dp),
            alignment = Alignment.BottomCenter,
            shadow = DropShadow(css("#1609239e"), 12.dp, 10.dp),
        )
    }
}

private val tileFills = listOf(
    Triple(css("#bef5ffab"), listOf(css("#4267c2"), css("#302451"), css("#673994")), 0.7f),
    Triple(css("#deafff"), listOf(css("#7f339f"), css("#361441"), css("#80215e")), 0.8f),
    Triple(css("#ffbc6f"), listOf(css("#c65549"), css("#511032"), css("#9e2756")), 0.8f),
    Triple(css("#aaffdf"), listOf(css("#157c91"), css("#173262"), css("#3b568c")), 0.8f),
)

@Composable
private fun MenuTile(label: String, picture: String, index: Int, ready: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val dims = LocalDims.current
    val (glow, colors, mid) = tileFills[index]
    Box(modifier.pressable(true, onClick)) {
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 70.dp)
                .drawBehind {
                    val r = CornerRadius(15.dp.toPx())
                    drawRoundRect(css("#582a24"), Offset(0f, 3.dp.toPx()), size, r)
                    drawRoundRect(Brush.verticalGradient(0f to colors[0], mid to colors[1], 1f to colors[2]), cornerRadius = r)
                    drawRoundRect(
                        Brush.radialGradient(
                            0f to glow, 0.66f to Color.Transparent,
                            center = Offset(size.width * 0.4f, -size.height * 0.12f), radius = size.width * 1.05f,
                        ),
                        cornerRadius = r,
                    )
                    val stroke = 2.dp.toPx()
                    drawRoundRect(
                        Brush.verticalGradient(listOf(css("#fff0a8"), css("#f7c464"))),
                        Offset(stroke / 2, stroke / 2),
                        androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke),
                        CornerRadius(15.dp.toPx() - stroke / 2), style = Stroke(stroke),
                    )
                }
                .padding(start = 3.dp, end = 3.dp, top = 6.dp, bottom = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
        ) {
            ArtImage(
                picture,
                Modifier.fillMaxWidth(0.82f).height(dims.cw(33f, 11f, 57f).dp),
                shadow = DropShadow(css("#2517337d"), 2.dp, 2.dp),
            )
            GameText(
                label, dims.cw(0.61f.rem, 2.65f, 0.9f.rem), weight = 850, lineHeight = 1f, maxLines = 1,
                shadow = shadow(css("#251131"), 2f, 2f),
            )
        }
        if (ready) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 5.dp, end = 6.dp)
                    .size(9.dp)
                    .drawBehind {
                        drawCircle(css("#ff4e52").copy(alpha = 0.55f), radius = size.minDimension)
                        drawCircle(css("#ff6c5e"))
                        drawCircle(css("#fff4bd"), style = Stroke(1.5.dp.toPx()))
                    },
            )
        }
    }
}

// ---- level map ---------------------------------------------------------------------------

private val stopPositions = listOf(
    0.224f to 0.75f, 0.518f to 0.67f, 0.749f to 0.503f,
    0.528f to 0.421f, 0.252f to 0.32f, 0.666f to 0.176f,
)

@Composable
fun MapScreen(vm: GameViewModel) {
    val dims = LocalDims.current
    val profile = vm.profile
    val chapter = vm.chapters[vm.mapChapter]
    val unlocked = vm.unlocked()
    val first = vm.mapChapter * 6
    val chapterWins = (0 until 6).count { (profile.stars[first + it + 1] ?: 0) > 0 }
    val chosen = vm.levels[vm.mapSelection]
    val locked = vm.mapSelection >= unlocked
    val orders = chosen.orders.size
    val double = chosen.recipes?.any { it.size > 1 } == true
    val mechanic = when {
        chosen.delivery?.any { it >= 0 } == true -> "Dispatch trays"
        chosen.links.any { it >= 0 } -> "Linked seals"
        double -> "Multi-egg orders"
        chosen.slots != null -> "Tray transfers"
        else -> "Forge puzzle"
    }
    Subscreen(minHeight = 640f) {
        TopBar("Journey", profile.coins) { vm.onAct(Act.Home) }
        // Chapter card
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = dims.cw(152f, 45f, 233f).dp)
                .clip(RoundedCornerShape(22.dp))
                .border(2.dp, css("#e8b46b"), RoundedCornerShape(22.dp)),
        ) {
            ArtImage(
                "bg-${chapter.backdrop}", Modifier.matchParentSize(), ContentScale.Crop,
                alignment = BiasAlignment(0f, 0.34f),
            )
            Box(
                Modifier.matchParentSize().background(
                    Brush.verticalGradient(0.15f to css("#21143635"), 0.35f to Color.Transparent, 1f to css("#1d1029ed")),
                ),
            )
            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(dims.cw(11f, 4f, 21f).dp),
            ) {
                GameText(
                    "CHAPTER ${(vm.mapChapter + 1).toString().padStart(2, '0')} / 10",
                    dims.cw(0.65f.rem, 2.75f, 0.83f.rem), color = css("#ffda9a"), letterSpacing = 0.13f, align = TextAlign.Start,
                )
                Heading(
                    chapter.name, dims.cw(1.42f.rem, 6.6f, 2.24f.rem),
                    Modifier.padding(top = 3.dp, bottom = 6.dp), letterSpacing = -0.035f,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BoxWithConstraints(Modifier.weight(1f, fill = false)) {
                        ProgressBar(chapterWins, 6, Modifier.width(minOf(maxWidth.value * 0.38f, 112f).dp))
                    }
                    Spacer(Modifier.width(5.dp))
                    GameText("$chapterWins / 6 cleared", 0.75f.rem, color = css("#fff1cd"), weight = 790)
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton("arrow", { vm.onAct(Act.Chapter(-1)) }, enabled = vm.mapChapter > 0, flip = true)
                IconButton("arrow", { vm.onAct(Act.Chapter(1)) }, enabled = vm.mapChapter < vm.chapters.lastIndex)
            }
        }
        // Route with six stops
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .heightIn(min = 235.dp)
                .clip(RoundedCornerShape(21.dp))
                .background(css("#3b254e"))
                .border(1.dp, css("#d596689c"), RoundedCornerShape(21.dp)),
        ) {
            ArtImage(
                "bg-${chapter.backdrop}", Modifier.matchParentSize(), ContentScale.Crop,
                alignment = BiasAlignment(0f, 0.1f), colorFilter = tone(0.82f, 0.63f),
            )
            Box(
                Modifier.matchParentSize().drawBehind {
                    drawRect(
                        Brush.radialGradient(
                            0f to css("#4e326764"), 1f to css("#251538ca"),
                            center = Offset(size.width * 0.4f, size.height * 0.56f), radius = size.maxDimension * 0.75f,
                        ),
                    )
                },
            )
            Box(Modifier.matchParentSize().inset(0.04f, 0.03f, 0.04f, 0.06f).drawBehind { drawRoute() })
            for (offset in 0 until 6) {
                val index = first + offset
                val (left, top) = stopPositions[offset]
                Box(Modifier.matchParentSize().placeAt(left, top, 0.5f, 0.46f)) {
                    RouteStop(
                        number = index + 1,
                        stars = profile.stars[index + 1] ?: 0,
                        locked = index + 1 > unlocked,
                        next = index + 1 == unlocked,
                        current = index == vm.mapSelection,
                    ) { vm.onAct(Act.PickLevel(index)) }
                }
            }
        }
        // Dock with the chosen level
        Row(dockModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                Heading("Level ${vm.mapSelection + 1}", dims.cw(1.05f.rem, 5.1f, 1.45f.rem))
                Body(
                    "${chosen.name ?: mechanic} · $orders ${if (orders == 1) "chest" else "chests"}",
                    dims.cw(0.72f.rem, 3f, 0.86f.rem), css("#f7dbbf"), Modifier.padding(top = 3.dp),
                )
            }
            val label = if (locked) "Locked" else if ((profile.stars[vm.mapSelection + 1] ?: 0) > 0) "Replay" else "Play"
            GemButton(
                { vm.onAct(Act.Start(vm.mapSelection)) }, gem = Gem.Teal, enabled = !locked,
                minWidth = 80.dp, horizontalPadding = 12.8.dp,
            ) { spec ->
                Glyph(if (locked) "lock" else "play", Modifier.size((spec.size * 1.45f).dp))
                Label(spec, label)
            }
        }
    }
}

/** Places the content at a fraction of the parent, anchored at ([anchorX], [anchorY]) of itself. */
fun Modifier.placeAt(x: Float, y: Float, anchorX: Float, anchorY: Float): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(Constraints(maxWidth = constraints.maxWidth, maxHeight = constraints.maxHeight))
    layout(constraints.maxWidth, constraints.maxHeight) {
        placeable.place(
            (constraints.maxWidth * x - placeable.width * anchorX).toInt(),
            (constraints.maxHeight * y - placeable.height * anchorY).toInt(),
        )
    }
}

@Composable
private fun RouteStop(number: Int, stars: Int, locked: Boolean, next: Boolean, current: Boolean, onClick: () -> Unit) {
    val dims = LocalDims.current
    val numberSize = dims.cw(43f, 13f, 66f)
    Column(
        Modifier.width(dims.cw(48f, 17f, 81f).dp).pressable(true, onClick, scaleOnPress = false),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(
            Modifier
                .size(numberSize.dp)
                .drawBehind {
                    if (current) {
                        val inset = -2.dp.toPx()
                        drawRoundRect(
                            css("#81eeffba"), Offset(inset, inset),
                            androidx.compose.ui.geometry.Size(size.width - inset * 2, size.height - inset * 2),
                            CornerRadius(16.dp.toPx()), style = Stroke(5.dp.toPx()),
                        )
                        drawRoundRect(
                            css("#a6f3fd"), Offset(inset, inset),
                            androidx.compose.ui.geometry.Size(size.width - inset * 2, size.height - inset * 2),
                            CornerRadius(16.dp.toPx()), style = Stroke(2.dp.toPx()),
                        )
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            ArtImage("button-blue", Modifier.fillMaxSize(), colorFilter = if (locked) tone(0.65f, 0.83f) else null)
            GameText(
                number.toString(), dims.cw(1.07f.rem, 5f, 1.45f.rem), Modifier.padding(bottom = 3.dp),
                weight = 900, letterSpacing = -0.07f, lineHeight = 1f, shadow = shadow(css("#1a1037"), 1f, 0f),
            )
            if (locked) Glyph("lock", Modifier.align(Alignment.TopEnd).offset(4.dp, (-4).dp).size(17.dp))
        }
        val pill = Modifier
            .heightIn(min = 16.dp)
            .background(css("#251336d9"), RoundedCornerShape(6.dp))
            .padding(horizontal = 4.dp)
        if (stars > 0) {
            Stars(stars, 12.dp, pill.padding(vertical = 2.dp))
        } else {
            Box(pill, contentAlignment = Alignment.Center) {
                GameText(
                    if (locked) "Locked" else if (next) "Next" else "Replay", 0.71f.rem,
                    color = css("#f4dab6"), lineHeight = 1.3f, shadow = shadow(css("#1a1037"), 1f, 0f),
                )
            }
        }
    }
}

// ---- wardrobe ----------------------------------------------------------------------------

data class Look(val spot: Color, val floor: Color)

val looks = mapOf(
    "classic" to Look(css("#a15bca"), css("#5e3171")),
    "ruby" to Look(css("#e25979"), css("#80234a")),
    "gold" to Look(css("#e5a450"), css("#734125")),
    "aura" to Look(css("#796bea"), css("#372461")),
    "blue" to Look(css("#5aa9e1"), css("#233f80")),
    "copper" to Look(css("#e57d46"), css("#6b3754")),
)

@Composable
fun WardrobeScreen(vm: GameViewModel) {
    val dims = LocalDims.current
    val profile = vm.profile
    val outfits = ProfileRules.outfits
    val preview = vm.outfitPreview
    val item = outfits[preview]
    val look = looks.getValue(item.style)
    val equipped = profile.outfit == preview
    val owned = preview in profile.owned
    Subscreen {
        TopBar("Wardrobe", profile.coins) { vm.onAct(Act.Home) }
        Box(
            Modifier
                .fillMaxWidth()
                .height(dims.ch(225f, 37f, 370f).dp)
                .clip(RoundedCornerShape(24.dp))
                .drawBehind {
                    drawRect(
                        Brush.radialGradient(
                            0f to look.spot, 0.54f to look.floor, 0.84f to css("#2d1c44"),
                            center = Offset(size.width / 2f, size.height * 0.53f), radius = size.maxDimension * 0.62f,
                        ),
                    )
                }
                .border(2.dp, css("#e6af73"), RoundedCornerShape(24.dp)),
        ) {
            // fit-platform
            Box(
                Modifier.matchParentSize().inset(0.17f, 0.82f, 0.17f, 0.04f).drawBehind {
                    // radial-gradient(ellipse at center, …): the farthest-corner ellipse, so the gold
                    // ring at 64% sits just inside the rim all the way round.
                    drawOval(css("#1b0b334f"), Offset(0f, 9.dp.toPx()), size)
                    val rx = size.width / 2f
                    val reach = rx * 1.4142f
                    clipPath(Path().apply { addOval(Rect(Offset.Zero, size)) }) {
                        scale(1f, size.height / size.width, pivot = center) {
                            drawCircle(
                                Brush.radialGradient(
                                    0f to look.floor, 0.61f to css("#562f64"), 0.64f to css("#e4b56d"), 0.7f to css("#60304e"),
                                    center = center, radius = reach,
                                ),
                                radius = reach, center = center,
                            )
                        }
                    }
                },
            )
            Box(Modifier.matchParentSize().inset(0.14f, 0.075f, 0.14f, 0.075f)) {
                ArtImage(
                    item.image, Modifier.fillMaxSize(), alignment = BiasAlignment(0f, 0.8f),
                    shadow = DropShadow(css("#2b10298f"), 8.dp, 8.dp),
                )
            }
            Row(
                Modifier.matchParentSize().inset(0.05f, 0.04f, 0.05f, 0.8f),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                val tag = if (equipped) "EQUIPPED" else if (owned) "IN COLLECTION" else "TRY ON"
                val size = dims.cw(0.63f.rem, 2.8f, 0.8f.rem)
                Box(
                    Modifier
                        .background(css("#281033aa"), RoundedCornerShape(15.dp))
                        .border(1.dp, css("#eac58992"), RoundedCornerShape(15.dp))
                        .padding(horizontal = 7.dp, vertical = 4.dp),
                ) { GameText(tag, size, color = css("#ffe6bc"), letterSpacing = 0.12f) }
                GameText("${preview + 1} / ${outfits.size}", size, color = css("#ffe6bc"), letterSpacing = 0.12f)
            }
            Box(Modifier.matchParentSize().placeAt(0.02f, 0.47f, 0f, 0f)) {
                IconButton("arrow", { vm.onAct(Act.OutfitStep(-1)) }, flip = true)
            }
            Box(Modifier.matchParentSize().placeAt(0.98f, 0.47f, 1f, 0f)) {
                IconButton("arrow", { vm.onAct(Act.OutfitStep(1)) })
            }
        }
        // Thumbnail rail, centred on the previewed outfit.
        val rail = rememberScrollState()
        val thumb = dims.cw(55f, 14f, 72f)
        val density = LocalDensity.current.density
        LaunchedEffect(vm.outfitRailTick, preview) {
            val viewport = dims.w - 22f
            val target = (2f + preview * (thumb + 6f) - (viewport - thumb) / 2f) * density
            rail.animateScrollTo(target.toInt().coerceIn(0, rail.maxValue))
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rail).padding(start = 2.dp, end = 2.dp, top = 4.dp, bottom = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            outfits.forEachIndexed { index, style ->
                val thumbLook = looks.getValue(style.style)
                val pressed = preview == index
                Box(
                    Modifier
                        .size(thumb.dp)
                        .pressable(true, { vm.onAct(Act.PreviewOutfit(index)) })
                        .drawBehind {
                            if (pressed) {
                                drawRoundRect(css("#e9a95989"), Offset(0f, 2.dp.toPx()), size, CornerRadius(13.dp.toPx()))
                            }
                            drawRoundRect(
                                Brush.radialGradient(
                                    0f to thumbLook.spot, 0.75f to thumbLook.floor,
                                    center = Offset(size.width / 2f, size.height * 0.6f), radius = size.maxDimension * 0.7f,
                                ),
                                cornerRadius = CornerRadius(13.dp.toPx()),
                            )
                        }
                        .border(if (pressed) 2.dp else 1.dp, if (pressed) css("#ffe5a0") else css("#99687d"), RoundedCornerShape(13.dp))
                        .padding(4.dp),
                ) {
                    ArtImage(style.image, Modifier.fillMaxSize())
                    if (profile.outfit == index) {
                        GameText(
                            "✓", 0.77f.rem, Modifier.align(Alignment.BottomEnd).padding(end = 1.dp),
                            color = css("#c3ffbe"), shadow = shadow(css("#13242e"), 1f, 0f),
                        )
                    }
                }
            }
        }
        Row(dockModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f)) {
                Heading(item.name, dims.cw(1.05f.rem, 5.1f, 1.45f.rem))
                Body(item.note, dims.cw(0.72f.rem, 3f, 0.86f.rem), css("#f7dbbf"), Modifier.padding(top = 3.dp))
            }
            GemButton(
                { vm.onAct(Act.Outfit(preview)) },
                gem = if (owned) Gem.Teal else Gem.Gold,
                enabled = !equipped, minWidth = 80.dp, horizontalPadding = 12.8.dp,
            ) { spec ->
                if (equipped) Label(spec, "Wearing") else if (owned) Label(spec, "Wear it") else Currency(spec, item.cost)
            }
        }
    }
}

// ---- rewards -----------------------------------------------------------------------------

@Composable
private fun RewardTabs(vm: GameViewModel, daily: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        ActionButton("Daily", { vm.onAct(Act.Daily) }, Modifier.weight(1f), gem = if (daily) Gem.Teal else Gem.Purple)
        ActionButton("Weekly", { vm.onAct(Act.Weekly) }, Modifier.weight(1f), gem = if (!daily) Gem.Teal else Gem.Purple)
    }
}

@Composable
fun DailyScreen(vm: GameViewModel) {
    val dims = LocalDims.current
    val profile = vm.profile
    val status = ProfileRules.dailyStatus(profile)
    Subscreen {
        TopBar("Rewards", profile.coins) { vm.onAct(Act.Home) }
        RewardTabs(vm, daily = true)
        Column(
            Modifier
                .fillMaxWidth()
                .drawBehind {
                    drawRoundRect(
                        Brush.radialGradient(
                            0f to css("#4e6a8d"), 0.51f to css("#493761"), 0.88f to css("#261639"),
                            center = Offset(size.width / 2f, size.height * 0.49f), radius = size.maxDimension * 0.7f,
                        ),
                        cornerRadius = CornerRadius(23.dp.toPx()),
                    )
                }
                .border(2.dp, css("#d3a36d"), RoundedCornerShape(23.dp))
                .padding(horizontal = 12.dp, vertical = 15.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            GameText("DAY ${status.day} / 7", 0.74f.rem, color = css("#ffdb97"), letterSpacing = 0.17f)
            Heading("Daily Chest", dims.cw(1.6f.rem, 7f, 2.64f.rem), letterSpacing = -0.045f, align = TextAlign.Center)
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = dims.cw(146f, 44f, 213f).dp)
                    .drawBehind {
                        drawRect(
                            Brush.radialGradient(
                                0f to css("#ffd08449"), 0.68f to Color.Transparent,
                                center = center, radius = size.maxDimension / 2f,
                            ),
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                ArtImage(
                    if (status.done) "chest-daily-open" else "chest-daily",
                    Modifier.fillMaxWidth(0.87f).height(dims.cw(142f, 44f, 214f).dp),
                    shadow = DropShadow(css("#271336b3"), 11.dp, 8.dp),
                )
            }
            val valueSize = dims.cw(1.22f.rem, 6f, 1.87f.rem)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy((valueSize * 0.3f).dp)) {
                ArtImage("coins", Modifier.size((valueSize * 1.36f).dp))
                GameText(formatNumber(status.amount), valueSize, color = css("#fff0af"), weight = 950)
            }
            Body(
                if (status.done) "Today’s coins are collected. Come back tomorrow." else "Open your chest today to keep your streak going.",
                dims.cw(0.76f.rem, 3.3f, 0.92f.rem), css("#f5e5cf"),
                Modifier.padding(top = 4.dp, bottom = 7.dp), align = TextAlign.Center,
            )
            ActionButton(
                if (status.done) "Collected" else "Open Chest", { vm.onAct(Act.DailyClaim) },
                Modifier.fillMaxWidth(0.6f), gem = Gem.Teal, enabled = status.available,
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .background(css("#3f224eea"), RoundedCornerShape(15.dp))
                .border(1.dp, css("#c58f66"), RoundedCornerShape(15.dp))
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            ProfileRules.dailyCoins.forEachIndexed { index, amount ->
                val day = index + 1
                val done = day < status.day || (status.done && day == status.day)
                val today = !done && day == status.day
                Column(Modifier.weight(1f).padding(vertical = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .size(dims.cw(23f, 7.4f, 36f).dp)
                            .background(if (today) css("#0a637e") else css("#502c60"), RoundedCornerShape(9.dp))
                            .border(1.dp, if (today) css("#8beaee") else css("#8d6393"), RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        GameText(
                            if (done) "✓" else day.toString(), 0.9f.rem,
                            color = if (done) css("#c1f18a") else if (today) css("#fff6d5") else css("#eed3b7"), weight = 800,
                        )
                    }
                    GameText(amount.toString(), dims.cw(0.59f.rem, 2.7f, 0.79f.rem), color = css("#eed3b7"), weight = 600)
                }
            }
        }
    }
}

/** .panel: the gold-rimmed purple card used for weekly rewards and dialogs. */
fun Modifier.goldPanel(radius: Dp = 24.dp): Modifier = this
    .framed(
        radius,
        Brush.verticalGradient(0f to css("#6f2d6a"), 0.46f to css("#321941"), 0.95f to css("#240e34")),
        goldBorder(css("#fff1a5"), css("#df983c")), 3.dp, css("#754521"), 4.dp,
    )

@Composable
fun WeeklyScreen(vm: GameViewModel) {
    val dims = LocalDims.current
    val profile = vm.profile
    val week = vm.weeklyStatus()
    Subscreen(gap = 13.dp) {
        TopBar("Rewards", profile.coins) { vm.onAct(Act.Home) }
        RewardTabs(vm, daily = false)
        Column(Modifier.fillMaxWidth().goldPanel().padding(9.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Body(
                "Win different levels this week. New chests arrive every Monday.", 0.85f.rem, css("#fce5b9"),
                Modifier.fillMaxWidth().padding(horizontal = 3.dp, vertical = 4.dp), align = TextAlign.Center,
            )
            vm.milestones.forEachIndexed { index, reward ->
                val claimed = index in week.claimed
                val ready = week.wins.size >= reward.wins
                val progress = minOf(week.wins.size, reward.wins)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                0f to css("#823e71"), 0.65f to css("#442258"), 1f to css("#34163c"),
                                start = Offset.Zero, end = Offset(700f, 520f),
                            ),
                            RoundedCornerShape(14.dp),
                        )
                        .border(1.dp, css("#d9a160"), RoundedCornerShape(14.dp))
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ArtImage(
                        if (claimed) "chest-open" else if (index == 1) "chest-blue" else "chest",
                        Modifier.weight(1f).height(dims.cw(86f, 29f, 140f).dp),
                    )
                    Column(Modifier.weight(1.24f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Heading(listOf("Bronze Chest", "Sapphire Chest", "Royal Chest")[index], dims.cw(0.78f.rem, 3.95f, 1.07f.rem))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            ArtImage("coins", Modifier.size(18.dp))
                            GameText(formatNumber(reward.coins), 0.83f.rem, color = css("#ffdf8c"), weight = 900)
                        }
                        ProgressBar(progress, reward.wins, Modifier.fillMaxWidth())
                        GameText("$progress / ${reward.wins} wins", 0.7f.rem, color = css("#ffe2ab"), weight = 600, align = TextAlign.Start)
                        ActionButton(
                            if (claimed) "Claimed" else if (!ready) "Locked" else "Claim",
                            { vm.onAct(Act.WeekClaim(index)) }, Modifier.fillMaxWidth(),
                            gem = Gem.Teal, enabled = !claimed && ready, compact = true,
                        )
                    }
                }
            }
        }
    }
}

// ---- challenges --------------------------------------------------------------------------

private val badgeGlow = listOf("#8f314f", "#276781", "#374c9a", "#8b5146", "#316b55", "#673b92")

@Composable
fun ChallengesScreen(vm: GameViewModel) {
    val dims = LocalDims.current
    val profile = vm.profile
    Subscreen {
        TopBar("Challenges", profile.coins) { vm.onAct(Act.Home) }
        Row(Modifier.fillMaxWidth().padding(horizontal = 5.dp, vertical = 3.dp), Arrangement.SpaceBetween, Alignment.Bottom) {
            Heading("Badge Case", dims.cw(1.24f.rem, 5.6f, 1.8f.rem), letterSpacing = -0.035f)
            GameText("${profile.challenges.size} / ${vm.challenges.size} earned", 0.76f.rem, color = css("#f0d5b9"), weight = 750)
        }
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            vm.challenges.chunked(2).forEachIndexed { row, pair ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    pair.forEachIndexed { column, challenge ->
                        val index = row * 2 + column
                        val progress = minOf(vm.challengeProgress(challenge.id), challenge.target)
                        val claimed = profile.challenges[challenge.id] == true
                        Column(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(17.dp))
                                .drawBehind {
                                    drawRect(
                                        Brush.radialGradient(
                                            0f to css(badgeGlow[index]), 0.73f to css("#2d193f"),
                                            center = Offset(size.width / 2f, size.height * 0.28f), radius = size.maxDimension * 0.75f,
                                        ),
                                    )
                                }
                                .border(1.dp, css("#d4a27bba"), RoundedCornerShape(17.dp)),
                        ) {
                            Box(Modifier.fillMaxWidth().padding(start = 5.dp, end = 5.dp, top = 8.dp, bottom = 3.dp), contentAlignment = Alignment.Center) {
                                ArtImage(
                                    "badge-${challenge.id}",
                                    Modifier.fillMaxWidth(0.88f).height(dims.cw(66f, 21f, 111f).dp),
                                    shadow = DropShadow(css("#1108239b"), 4.dp, 4.dp),
                                )
                                if (claimed) {
                                    GameText("✓", 1f.rem, Modifier.align(Alignment.TopEnd).padding(end = 4.dp), color = css("#d6ffaf"), weight = 925)
                                }
                            }
                            Column(Modifier.weight(1f).padding(start = 7.dp, end = 7.dp, top = 4.dp, bottom = 6.dp)) {
                                Heading(challenge.name, dims.cw(0.82f.rem, 3.75f, 1.04f.rem), letterSpacing = -0.02f)
                                Body(
                                    challenge.details, dims.cw(0.68f.rem, 3f, 0.82f.rem), css("#fae3c7"),
                                    Modifier.padding(top = 4.dp, bottom = 2.dp),
                                )
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    ProgressBar(progress, challenge.target, Modifier.weight(0.64f), height = 7.dp)
                                    GameText("$progress/${challenge.target}", 0.63f.rem, Modifier.weight(0.36f), color = css("#f6d7ba"), weight = 600, align = TextAlign.Start)
                                }
                            }
                            Row(
                                Modifier.fillMaxWidth().background(css("#24123465")).padding(start = 5.dp, end = 5.dp, top = 2.dp, bottom = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                val strong = dims.cw(0.7f.rem, 3.14f, 0.9f.rem)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    ArtImage("coins", Modifier.size((strong * 1.36f).dp))
                                    GameText(formatNumber(challenge.coins), strong, color = css("#ffdf8c"), weight = 900)
                                }
                                ActionButton(
                                    if (claimed) "Claimed" else "Claim", { vm.onAct(Act.ChallengeClaim(index)) },
                                    gem = Gem.Teal, enabled = !claimed && progress >= challenge.target, compact = true,
                                    fontSize = dims.cw(0.62f.rem, 2.75f, 0.82f.rem), horizontalPadding = 8.dp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
