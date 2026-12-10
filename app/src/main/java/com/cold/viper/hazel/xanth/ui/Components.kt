package com.cold.viper.hazel.xanth.ui

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.BasicText
import java.util.Locale

// ---- sizing: the CSS used container units (cqw/cqh) and media queries on the game box ------

/** Size of the game box in dp. Mirrors #game { width: min(100vw, 540px); height: 100dvh }. */
class Dims(val w: Float, val h: Float) {
    fun cqw(percent: Float) = w * percent / 100f
    fun cqh(percent: Float) = h * percent / 100f
    fun clamp(min: Float, value: Float, max: Float) = value.coerceIn(min, max)

    /** CSS clamp() with a cqw middle term, in dp. */
    fun cw(min: Float, percent: Float, max: Float) = clamp(min, cqw(percent), max)
    fun ch(min: Float, percent: Float, max: Float) = clamp(min, cqh(percent), max)

    val maxH730 get() = h <= 730f
    val maxH620 get() = h <= 620f
    val narrow get() = w <= 345f
}

val LocalDims = staticCompositionLocalOf { Dims(360f, 640f) }
val LocalMotion = compositionLocalOf { true }

/** Gem labels stay on one line, except in dialog action rows, where they wrap like the web buttons. */
val LocalLabelLines = compositionLocalOf { 1 }

/** rem → dp/sp (1rem = 16px, and font scaling is pinned so sp == dp). */
val Float.rem: Float get() = this * 16f

val Float.tsp: TextUnit get() = this.sp

fun formatNumber(value: Int): String = String.format(Locale.US, "%,d", value)

// ---- modifiers ---------------------------------------------------------------------------

fun Modifier.translateY(dy: Dp): Modifier = offset(y = dy)

fun Modifier.flipX(): Modifier = graphicsLayer { scaleX = -1f }

/** CSS filter: grayscale()/brightness() for disabled controls. */
fun Modifier.dimmed(active: Boolean, grayscale: Float = 0.56f, brightness: Float = 0.74f): Modifier =
    if (!active) this else this
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            if (grayscale > 0f && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                drawRect(Color.Gray.copy(alpha = grayscale), blendMode = BlendMode.Saturation)
            }
            drawRect(Color.Black.copy(alpha = 1f - brightness), blendMode = BlendMode.SrcAtop)
        }

/** The cyan selection ring used for picked, available and guided targets. */
fun Modifier.selectionRing(active: Boolean, glow: Float = 4f, color: Color = Color(0xFF9CF5FF), radius: Dp = 16.dp): Modifier =
    if (!active) this else drawWithContent {
        drawContent()
        val inset = -3.dp.toPx()
        val r = radius.toPx()
        val size = Size(size.width - inset * 2, size.height - inset * 2)
        drawRoundRect(
            Color(0xFF29CDDA).copy(alpha = 0.45f), Offset(inset, inset), size, CornerRadius(r, r),
            style = Stroke(glow.dp.toPx()),
        )
        drawRoundRect(color, Offset(inset, inset), size, CornerRadius(r, r), style = Stroke(2.dp.toPx()))
    }

/** Rounded card with a hard bottom lip and a gradient border, like the CSS panels. */
fun Modifier.framed(
    radius: Dp,
    background: Brush,
    border: Brush? = null,
    borderWidth: Dp = 1.dp,
    lip: Color? = null,
    lipHeight: Dp = 4.dp,
): Modifier = drawBehind {
    val r = radius.toPx()
    if (lip != null) {
        drawRoundRect(lip, Offset(0f, lipHeight.toPx()), size, CornerRadius(r, r))
    }
    drawRoundRect(background, cornerRadius = CornerRadius(r, r))
    if (border != null) {
        val half = borderWidth.toPx() / 2f
        drawRoundRect(
            border, Offset(half, half), Size(size.width - half * 2, size.height - half * 2),
            CornerRadius(r - half, r - half), style = Stroke(borderWidth.toPx()),
        )
    }
}

fun goldBorder(top: Color = Color(0xFFFFF1A5), bottom: Color = Color(0xFFDF983C)) =
    Brush.verticalGradient(listOf(top, bottom))

/** Press feedback shared by every button: scale(.96) for 125 ms. */
@Composable
fun Modifier.pressable(
    enabled: Boolean,
    onClick: () -> Unit,
    scaleOnPress: Boolean = true,
): Modifier {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && scaleOnPress && enabled) 0.96f else 1f, tween(125), label = "press")
    return this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
}

// ---- text --------------------------------------------------------------------------------

val Cream = Color(0xFFFFF3D7)

@Composable
fun shadow(color: Color, dy: Float, blur: Float, dx: Float = 0f): Shadow {
    val density = LocalDensity.current.density
    return Shadow(color, Offset(dx * density, dy * density), blur * density)
}

@Composable
fun GameText(
    text: String,
    size: Float,
    modifier: Modifier = Modifier,
    color: Color = Cream,
    weight: Int = 850,
    shadow: Shadow? = null,
    align: TextAlign = TextAlign.Center,
    lineHeight: Float = 1.15f,
    letterSpacing: Float = 0f,
    maxLines: Int = Int.MAX_VALUE,
    outline: Color? = null,
    outlineWidth: Float = 2f,
) {
    val style = TextStyle(
        color = color,
        fontSize = size.sp,
        fontWeight = FontWeight(weight),
        shadow = shadow,
        textAlign = align,
        lineHeight = lineHeight.em,
        letterSpacing = letterSpacing.em,
    )
    if (outline == null) {
        BasicText(text, modifier, style, maxLines = maxLines, softWrap = maxLines > 1)
    } else {
        val density = LocalDensity.current.density
        Box(modifier, contentAlignment = Alignment.Center) {
            BasicText(
                text, Modifier,
                style.copy(
                    color = outline, shadow = null,
                    drawStyle = Stroke(outlineWidth * density, join = StrokeJoin.Round),
                ),
                maxLines = maxLines, softWrap = maxLines > 1,
            )
            BasicText(text, Modifier, style, maxLines = maxLines, softWrap = maxLines > 1)
        }
    }
}

// ---- buttons -----------------------------------------------------------------------------

/**
 * The bezel "gem" button (.gem). Content is laid out in a row with a 0.3em gap,
 * the label in cream with the ruby text shadow (dark brown on gold).
 */
@Composable
fun GemButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    gem: Gem = Gem.Ruby,
    enabled: Boolean = true,
    minHeight: Dp = 47.dp,
    minWidth: Dp = 46.dp,
    fontSize: Float = 16f,
    horizontalPadding: Dp = 11.5.dp,
    content: @Composable RowScope.(TextStyleSpec) -> Unit,
) {
    val spec = if (gem == Gem.Gold) {
        TextStyleSpec(fontSize, Color(0xFF421A17), shadow(Color(0xFFFFEC9E), 1f, 0f))
    } else {
        TextStyleSpec(fontSize, Cream, shadow(Color(0xFF401523), 2f, 1f))
    }
    Row(
        modifier
            .sizeIn(minWidth = minWidth, minHeight = minHeight)
            .pressable(enabled, onClick)
            .dimmed(!enabled)
            .drawBehind { drawBezel(gem) }
            .padding(start = horizontalPadding, end = horizontalPadding, top = 4.dp, bottom = 6.4.dp),
        horizontalArrangement = Arrangement.spacedBy((fontSize * 0.3f).dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        content(spec)
    }
}

data class TextStyleSpec(val size: Float, val color: Color, val shadow: Shadow)

@Composable
fun RowScope.Label(spec: TextStyleSpec, text: String, weight: Int = 850, letterSpacing: Float = 0f) {
    GameText(text, spec.size, color = spec.color, shadow = spec.shadow, weight = weight, lineHeight = 1f, letterSpacing = letterSpacing, maxLines = LocalLabelLines.current)
}

@Composable
fun RowScope.Currency(spec: TextStyleSpec, amount: Int) {
    ArtImage("coins", Modifier.size((spec.size * 1.36f).dp))
    Label(spec, formatNumber(amount))
}

/** Gem button with optional glyph and text label: the button() helper of game.js. */
@Composable
fun ActionButton(
    label: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    gem: Gem = Gem.Ruby,
    glyph: String? = null,
    enabled: Boolean = true,
    compact: Boolean = false,
    fontSize: Float = if (compact) 0.92f.rem else 16f,
    coins: Int? = null,
    glyphFlip: Boolean = false,
    minHeight: Dp = if (compact) 44.dp else 47.dp,
    horizontalPadding: Dp = 11.5.dp,
) {
    GemButton(
        onClick, modifier, gem, enabled,
        minHeight = minHeight, fontSize = fontSize, horizontalPadding = horizontalPadding,
    ) { spec ->
        if (glyph != null) Glyph(glyph, Modifier.size((spec.size * 1.45f).dp), flip = glyphFlip)
        if (label != null) Label(spec, label)
        if (coins != null) Currency(spec, coins)
    }
}

/** Square icon button on the blue jewel (button-blue.webp stretched). */
@Composable
fun IconButton(
    glyph: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    iconSize: Dp = 29.dp,
    enabled: Boolean = true,
    flip: Boolean = false,
    disabledBrightnessOnly: Boolean = false,
) {
    Box(
        modifier
            .size(size)
            .pressable(enabled, onClick)
            .dimmed(!enabled, grayscale = if (disabledBrightnessOnly) 0f else 0.56f, brightness = if (disabledBrightnessOnly) 0.76f else 0.74f),
        contentAlignment = Alignment.Center,
    ) {
        ArtImage("button-blue", Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds)
        Glyph(glyph, Modifier.padding(bottom = 3.dp).size(iconSize), flip = flip)
    }
}

// ---- plaques -----------------------------------------------------------------------------

/** .plaque: ruby bezel with bold cream text. */
@Composable
fun Plaque(
    modifier: Modifier = Modifier,
    minHeight: Dp = 38.dp,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier
            .sizeIn(minHeight = minHeight)
            .drawBehind { drawBezel(Gem.Ruby) }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
fun Balance(coins: Int) {
    val dims = LocalDims.current
    val size = dims.clamp(0.82f.rem, dims.cqw(4f), 1.12f.rem)
    val spec = TextStyleSpec(size, Color(0xFFFFF1BA), shadow(Color(0xFF4C111F), 2f, 2f))
    Plaque(
        Modifier.widthIn(min = if (dims.narrow) 62.dp else 74.dp, max = 130.dp),
        minHeight = 41.dp,
    ) {
        ArtImage("coins", Modifier.size((size * 1.36f).dp))
        GameText(formatNumber(coins), size, color = spec.color, shadow = spec.shadow, weight = 900, maxLines = 1)
    }
}

/** header.topbar: home button, title plaque, balance (or a custom right side). */
@Composable
fun TopBar(title: String, coins: Int, onHome: () -> Unit) {
    val dims = LocalDims.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).sizeIn(minWidth = 58.dp), contentAlignment = Alignment.CenterStart) {
            IconButton("home", onHome, size = if (dims.narrow) 44.dp else 48.dp)
        }
        val size = dims.clamp(1f.rem, dims.cqw(5f), 1.6f.rem)
        Plaque(Modifier.widthIn(min = dims.cw(120f, 37f, 215f).dp).padding(horizontal = if (dims.narrow) 3.dp else 5.6.dp)) {
            GameText(title, size, weight = 900, shadow = shadow(Color(0xFF4C111F), 2f, 2f), lineHeight = 1f, maxLines = 1)
        }
        Box(Modifier.weight(1f).sizeIn(minWidth = 58.dp), contentAlignment = Alignment.CenterEnd) {
            Balance(coins)
        }
    }
}

// ---- misc --------------------------------------------------------------------------------

@Composable
fun Stars(count: Int, size: Dp = 19.dp, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        for (star in 1..3) {
            val lit = star <= count
            Glyph(
                "star",
                Modifier.size(size).graphicsLayer { alpha = if (lit) 1f else 0.35f },
                colorFilter = if (lit) null else tone(saturation = 0.3f),
            )
        }
    }
}

/** <progress> with the gold accent colour. */
@Composable
fun ProgressBar(value: Int, max: Int, modifier: Modifier = Modifier, height: Dp = 8.5.dp) {
    val fraction = if (max <= 0) 0f else (value.toFloat() / max).coerceIn(0f, 1f)
    Canvas(modifier.height(height)) {
        val r = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(Color(0xFF4A3A55), cornerRadius = r)
        drawRoundRect(Color(0x33FFFFFF), cornerRadius = r, style = Stroke(1f))
        if (fraction > 0f) {
            drawRoundRect(Color(0xFFFFD265), size = Size(size.width * fraction, size.height), cornerRadius = r)
        }
    }
}

/** An egg with its number, sized to fill the parent; [imageTop]/[imageHeight] position the shell. */
@Composable
fun Egg(
    value: Int,
    modifier: Modifier = Modifier,
    fontSize: Float,
    imageTop: Float = 0f,
    imageHeight: Float = 1f,
    numberShift: Float = 0f,
    covered: Float? = null,
) {
    if (value == 0) return
    Box(modifier, contentAlignment = Alignment.Center) {
        EggShell(value, imageTop, imageHeight, covered)
        val outline = Color(0xFF39142C)
        GameText(
            value.toString(), fontSize,
            Modifier.layout { measurable, constraints ->
                val placeable = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                layout(placeable.width, placeable.height) {
                    placeable.place(0, (constraints.maxHeight * numberShift).toInt())
                }
            },
            color = Color(0xFFFFF2C5), weight = 1000, lineHeight = 1f, letterSpacing = -0.055f,
            shadow = shadow(Color(0xFF311228), 1f, 2f), outline = outline, outlineWidth = 2f, maxLines = 1,
        )
    }
}

@Composable
private fun BoxScope.EggShell(value: Int, top: Float, height: Float, covered: Float?) {
    Box(
        Modifier
            .matchParentSize()
            .layout { measurable, constraints ->
                val h = (constraints.maxHeight * height).toInt()
                val placeable = measurable.measure(constraints.copy(minHeight = h, maxHeight = h))
                layout(constraints.maxWidth, constraints.maxHeight) {
                    placeable.place(0, (constraints.maxHeight * top).toInt())
                }
            },
    ) {
        val filter = covered?.let { if (it < 0.85f) tone(0.7f, 0.82f) else tone(0.82f, 0.87f) }
        ArtImage(
            Art.shell(value), Modifier.fillMaxSize(),
            shadow = DropShadow(Color(0xCB170A22), 3.dp, 2.dp),
            colorFilter = filter,
        )
    }
}

/** Small round badge used for seals, order numbers and tray addresses. */
@Composable
fun Badge(
    modifier: Modifier = Modifier,
    brush: Brush,
    border: Color,
    shape: RoundedCornerShape,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier
            .clip(shape)
            .background(brush, shape)
            .drawBehind {
                drawRoundRect(border, style = Stroke(1.dp.toPx()), cornerRadius = CornerRadius(size.height / 2.5f))
            }
            .padding(horizontal = 4.dp, vertical = 1.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

private val cssCache = HashMap<String, Color>()

/** A CSS hex colour (#rgb, #rrggbb or #rrggbbaa) as a Compose colour. */
fun css(hex: String): Color = cssCache.getOrPut(hex) {
    val raw = hex.removePrefix("#")
    val full = if (raw.length == 3) raw.map { "$it$it" }.joinToString("") else raw
    val rgb = full.substring(0, 6).toLong(16)
    val alpha = if (full.length == 8) full.substring(6, 8).toLong(16) else 0xFF
    Color(((alpha shl 24) or rgb).toInt())
}

/** CSS mask-image: linear-gradient(...) applied vertically. */
fun Modifier.verticalMask(vararg stops: Pair<Float, Float>): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        drawRect(
            Brush.verticalGradient(*stops.map { (at, alpha) -> at to Color.Black.copy(alpha = alpha) }.toTypedArray()),
            blendMode = BlendMode.DstIn,
        )
    }

/** Lays out the child at a fraction of the parent box, like position:absolute with % insets. */
fun Modifier.inset(left: Float, top: Float, right: Float, bottom: Float): Modifier = layout { measurable, constraints ->
    val w = constraints.maxWidth
    val h = constraints.maxHeight
    val cw = (w * (1f - left - right)).toInt().coerceAtLeast(0)
    val ch = (h * (1f - top - bottom)).toInt().coerceAtLeast(0)
    val placeable = measurable.measure(androidx.compose.ui.unit.Constraints.fixed(cw, ch))
    layout(w, h) { placeable.place((w * left).toInt(), (h * top).toInt()) }
}
