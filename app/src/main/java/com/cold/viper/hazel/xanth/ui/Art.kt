package com.cold.viper.hazel.xanth.ui

import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cold.viper.hazel.xanth.R

/** Raster artwork from the original game, by its web file name (without extension). */
object Art {
    private val ids = mapOf(
        "badge-chests" to R.drawable.badge_chests, "badge-master" to R.drawable.badge_master,
        "badge-merges" to R.drawable.badge_merges, "badge-perfect" to R.drawable.badge_perfect,
        "badge-stars" to R.drawable.badge_stars, "badge-wins" to R.drawable.badge_wins,
        "button-blue" to R.drawable.button_blue,
        "chest" to R.drawable.chest, "chest-open" to R.drawable.chest_open,
        "chest-blue" to R.drawable.chest_blue, "chest-blue-open" to R.drawable.chest_blue_open,
        "chest-daily" to R.drawable.chest_daily, "chest-daily-open" to R.drawable.chest_daily_open,
        "coins" to R.drawable.coins, "day-calendar" to R.drawable.day_calendar,
        "egg-2" to R.drawable.egg_2, "egg-4" to R.drawable.egg_4, "egg-8" to R.drawable.egg_8,
        "egg-16" to R.drawable.egg_16, "egg-32" to R.drawable.egg_32, "egg-cup" to R.drawable.egg_cup,
        "forge-art" to R.drawable.forge_art, "hold-art" to R.drawable.hold_art,
        "hen-0" to R.drawable.hen_0, "hen-1" to R.drawable.hen_1, "hen-2" to R.drawable.hen_2,
        "hen-3" to R.drawable.hen_3, "hen-4" to R.drawable.hen_4, "hen-5" to R.drawable.hen_5,
        "hen-driver" to R.drawable.hen_driver, "hen-mechanic" to R.drawable.hen_mechanic,
        "map-art" to R.drawable.map_art, "title-ruby" to R.drawable.title_ruby,
        "tray-jewel" to R.drawable.tray_jewel, "trophy-art" to R.drawable.trophy_art,
        "wardrobe-art" to R.drawable.wardrobe_art,
        "ui-boost" to R.drawable.ui_boost, "ui-close" to R.drawable.ui_close, "ui-gear" to R.drawable.ui_gear,
        "ui-hint" to R.drawable.ui_hint, "ui-home" to R.drawable.ui_home, "ui-map" to R.drawable.ui_map,
        "ui-music" to R.drawable.ui_music, "ui-reset" to R.drawable.ui_reset, "ui-sound" to R.drawable.ui_sound,
        "ui-undo" to R.drawable.ui_undo,
        "bg-menu" to R.drawable.bg_menu,
        "bg-room-1" to R.drawable.bg_room_1, "bg-room-2" to R.drawable.bg_room_2, "bg-room-3" to R.drawable.bg_room_3,
        "bg-room-4" to R.drawable.bg_room_4, "bg-room-5" to R.drawable.bg_room_5,
        "bg-road-1" to R.drawable.bg_road_1, "bg-road-2" to R.drawable.bg_road_2, "bg-road-3" to R.drawable.bg_road_3,
        "bg-road-4" to R.drawable.bg_road_4, "bg-road-5" to R.drawable.bg_road_5,
    )

    @DrawableRes
    fun id(name: String): Int = ids[name] ?: error("Missing art: $name")

    fun shell(value: Int) = when {
        value <= 8 -> "egg-2"
        value <= 16 -> "egg-4"
        value <= 30 -> "egg-8"
        value <= 45 -> "egg-16"
        else -> "egg-32"
    }
}

data class DropShadow(val color: Color, val dy: Dp, val blur: Dp)

fun tone(saturation: Float = 1f, brightness: Float = 1f): ColorFilter {
    val matrix = ColorMatrix().apply { setToSaturation(saturation) }
    matrix *= ColorMatrix().apply { setToScale(brightness, brightness, brightness, 1f) }
    return ColorFilter.colorMatrix(matrix)
}

/**
 * An artwork image. [shadow] mimics CSS drop-shadow(): a tinted copy under the art,
 * blurred where the platform supports it (Android 12+).
 */
@Composable
fun ArtImage(
    name: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Fit,
    alignment: Alignment = Alignment.Center,
    shadow: DropShadow? = null,
    colorFilter: ColorFilter? = null,
    alpha: Float = 1f,
) {
    val painter = painterResource(Art.id(name))
    if (shadow == null) {
        Image(painter, null, modifier, alignment, contentScale, alpha, colorFilter)
        return
    }
    Box(modifier) {
        val blur = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.blur(shadow.blur, BlurredEdgeTreatment.Unbounded)
        } else {
            Modifier
        }
        Image(
            painter, null,
            Modifier.matchParentSize().translateY(shadow.dy).then(blur),
            alignment, contentScale, alpha,
            ColorFilter.tint(shadow.color, BlendMode.SrcIn),
        )
        Image(painter, null, Modifier.matchParentSize(), alignment, contentScale, alpha, colorFilter)
    }
}

// ---- vector art from the original SVG files, drawn directly --------------------------------

private val webpIcons = setOf("gear", "home", "close", "undo", "reset", "hint", "boost", "map", "music", "sound")

private val iconPaths = mapOf(
    "arrow" to "m35 7 23 25-23 25-8-8 11-11H6V26h32L27 15z",
    "help" to "M15 20C15 5 49 4 49 22c0 12-13 14-13 22h-9c0-13 12-15 12-22 0-7-14-7-14-2zm12 29h10v10H27z",
    "lock" to "M16 28v-9a16 16 0 1 1 32 0v9h6v30H10V28zm8 0h16v-9a8 8 0 0 0-16 0zm8 10a5 5 0 0 0-2 10v4h4v-4a5 5 0 0 0-2-10z",
    "play" to "M20 9q0-5 5-2l32 20q6 4 0 8L25 56q-5 3-5-2z",
    "star" to "M32 4 41 23l21 3-15 15 4 21-19-10-19 10 4-21L2 26l21-3z",
)

private val pathCache = HashMap<String, Path>()

fun svgPath(data: String, evenOdd: Boolean = false): Path = pathCache.getOrPut(data + evenOdd) {
    PathParser().parsePathString(data).toPath().apply {
        if (evenOdd) fillType = PathFillType.EvenOdd
    }
}

/** A gold glyph with its dark drop, like the ui-*.svg icons. */
@Composable
fun Glyph(name: String, modifier: Modifier = Modifier, colorFilter: ColorFilter? = null, flip: Boolean = false) {
    val flipped = if (flip) modifier.flipX() else modifier
    if (name in webpIcons) {
        ArtImage("ui-$name", flipped, colorFilter = colorFilter)
        return
    }
    val path = remember(name) { svgPath(iconPaths.getValue(name), evenOdd = name == "lock") }
    Canvas(flipped) {
        val scale = minOf(size.width, size.height) / 72f
        val left = (size.width - 72f * scale) / 2f
        val top = (size.height - 72f * scale) / 2f
        if (colorFilter != null) {
            drawContext.canvas.saveLayer(
                androidx.compose.ui.geometry.Rect(Offset.Zero, size),
                androidx.compose.ui.graphics.Paint().apply { this.colorFilter = colorFilter },
            )
        }
        withTransform({
            translate(left, top)
            scale(scale, scale, Offset.Zero)
        }) {
            translate(4f, 6f) {
                drawPath(path, Color(0xFF3B1C35))
                drawPath(path, Color(0xFF3B1C35), style = Stroke(2.5f, join = StrokeJoin.Round))
            }
            translate(4f, 3f) {
                val bounds = path.getBounds()
                val gold = Brush.linearGradient(
                    0f to Color(0xFFFFF9D4), 0.48f to Color(0xFFFFE3A1),
                    0.76f to Color(0xFFF0AA4E), 1f to Color(0xFFFFE49A),
                    start = Offset(bounds.left, bounds.top),
                    end = Offset(bounds.left + bounds.width * 0.22f, bounds.bottom),
                )
                drawPath(path, gold)
                drawPath(path, Color(0xFF8D4C22), style = Stroke(1.3f, join = StrokeJoin.Round))
            }
        }
        if (colorFilter != null) drawContext.canvas.restore()
    }
}

// ---- bezels and plaques (bezel-*.svg, ivory-plaque.svg) ------------------------------------

enum class Gem(val top: Color, val mid: Color, val low: Color) {
    Ruby(Color(0xFFFD748F), Color(0xFFB70B47), Color(0xFF460926)),
    Teal(Color(0xFF7DF7FF), Color(0xFF078797), Color(0xFF003441)),
    Blue(Color(0xFF82DDFF), Color(0xFF1764C8), Color(0xFF112253)),
    Purple(Color(0xFFD78BFD), Color(0xFF792C9A), Color(0xFF381249)),
    Green(Color(0xFFB8F581), Color(0xFF38792B), Color(0xFF143B21)),
    Gold(Color(0xFFFFF4B9), Color(0xFFEF9B2F), Color(0xFF7E360C)),
}

private fun goldRim(top: Float, height: Float) = Brush.verticalGradient(
    0f to Color(0xFFFFF7BD), 0.29f to Color(0xFFFFCE51), 0.5f to Color(0xFFFFEF90),
    0.77f to Color(0xFF9F4813), 1f to Color(0xFFF9A831),
    startY = top, endY = top + height,
)

private fun DrawScope.roundRect(
    x: Float, y: Float, w: Float, h: Float, r: Float,
    fill: Brush, stroke: Color?, strokeWidth: Float,
) {
    drawRoundRect(fill, Offset(x, y), Size(w, h), androidx.compose.ui.geometry.CornerRadius(r, r))
    if (stroke != null) {
        drawRoundRect(
            stroke, Offset(x, y), Size(w, h), androidx.compose.ui.geometry.CornerRadius(r, r),
            style = Stroke(strokeWidth),
        )
    }
}

/** bezel-*.svg: drawn with preserveAspectRatio="none", so it stretches to the button. */
fun DrawScope.drawBezel(gem: Gem) {
    withTransform({ scale(size.width / 240f, size.height / 72f, Offset.Zero) }) {
        roundRect(1f, 3f, 238f, 67f, 29f, Brush.linearGradient(listOf(Color(0xFF3B140E), Color(0xFF3B140E))), Color(0xFF1C0F22), 2f)
        roundRect(2f, 1f, 236f, 65f, 28f, goldRim(1f, 65f), Color(0xFF754318), 2f)
        val color = Brush.verticalGradient(
            0f to gem.top, 0.36f to gem.mid, 0.87f to gem.low, 1f to gem.mid,
            startY = 7f, endY = 60f,
        )
        roundRect(8f, 7f, 224f, 53f, 23f, color, Color(0xFF723710), 1.6f)
        val shine = Path().apply {
            moveTo(25f, 16f)
            relativeQuadraticTo(7f, -4f, 24f, -4f)
            relativeLineTo(143f, 0f)
            relativeQuadraticTo(15f, 0f, 23f, 5f)
        }
        drawPath(shine, Color(0xFFFFF8D8).copy(alpha = 0.65f), style = Stroke(2.5f, cap = StrokeCap.Round))
    }
}

/** ivory-plaque.svg, fitted inside the box like an SVG background (xMidYMid meet). */
fun DrawScope.drawIvoryPlaque() {
    val scale = minOf(size.width / 240f, size.height / 80f)
    withTransform({
        translate((size.width - 240f * scale) / 2f, (size.height - 80f * scale) / 2f)
        scale(scale, scale, Offset.Zero)
    }) {
        roundRect(2f, 5f, 236f, 70f, 30f, Brush.linearGradient(listOf(Color(0xFF6A351F), Color(0xFF6A351F))), null, 0f)
        val metal = Brush.verticalGradient(
            0f to Color(0xFFFFF4B9), 0.35f to Color(0xFFF9B643), 0.55f to Color(0xFF974912),
            0.78f to Color(0xFFFFCC60), 1f to Color(0xFFB26C21), startY = 1f, endY = 71f,
        )
        roundRect(2f, 1f, 236f, 70f, 31f, metal, Color(0xFF764417), 2f)
        val ivory = Brush.verticalGradient(
            0f to Color(0xFFFFFBED), 0.69f to Color(0xFFFFEFC5), 1f to Color(0xFFF4C57B), startY = 8f, endY = 63f,
        )
        roundRect(9f, 8f, 222f, 55f, 25f, ivory, Color(0xFFB67424), 2f)
        drawLine(Color(0xFFFFFDF0).copy(alpha = 0.76f), Offset(41f, 13f), Offset(194f, 13f), 2f, StrokeCap.Round)
    }
}

private const val ROUTE = "M20 79 C33 86 45 83 52 70 S81 68 77 52 S64 40 53 43 S23 50 23 32 S42 16 68 16"

/** journey-route.svg: the dotted road between the six level stops. */
fun DrawScope.drawRoute() {
    val path = svgPath(ROUTE)
    withTransform({ scale(size.width / 100f, size.height / 100f, Offset.Zero) }) {
        drawPath(path, Color(0xFF221334).copy(alpha = 0.72f), style = Stroke(4.8f))
        drawPath(path, Color(0xFFE6A267).copy(alpha = 0.92f), style = Stroke(2f))
        drawPath(
            path, Color(0xFFFFF1C1).copy(alpha = 0.83f),
            style = Stroke(0.7f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(1.9f, 1.3f))),
        )
    }
}

private val grainDark = "M-60 8c80 4 130-9 180-7s100 10 201 5M-44 39c66-5 99 5 159 1s84-12 184-5m-330 38c95-4 100-11 168-7s73 7 161 5"
private val grainLight = "M-40 24c47-3 96 6 163 0s88-8 171-6M-45 54c97 4 120-10 177-7s61 7 151 4"

/** workbench.svg: the lacquered counter under the puzzle, scaled to cover the area. */
fun DrawScope.drawWorkbench(width: Float = size.width, height: Float = size.height) {
    val scale = maxOf(width / 720f, height / 240f)
    withTransform({
        clipRect(0f, 0f, width, height)
        translate((width - 720f * scale) / 2f, (height - 240f * scale) / 2f)
        scale(scale, scale, Offset.Zero)
    }) {
        drawRect(
            Brush.verticalGradient(
                0f to Color(0xFF632333), 0.27f to Color(0xFF9C443D), 0.6f to Color(0xFFAD5F45),
                0.76f to Color(0xFF6B2D38), 1f to Color(0xFF362039), startY = 0f, endY = 240f,
            ),
            size = Size(720f, 240f),
        )
        withTransform({ scale(1f, 1f / 3f, Offset.Zero) }) {
            drawRect(
                Brush.radialGradient(
                    0f to Color(0x54FFAE64), 1f to Color(0x00E86E68),
                    center = Offset(0.32f * 720f, 0.34f * 720f), radius = 0.72f * 720f,
                ),
                size = Size(720f, 720f),
            )
        }
        val dark = svgPath(grainDark)
        val light = svgPath(grainLight)
        var y = 0f
        while (y < 240f) {
            var x = 0f
            while (x < 720f) {
                clipRectTile(x, y) {
                    drawPath(dark, Color(0xFF402339).copy(alpha = 0.28f), style = Stroke(2f, cap = StrokeCap.Round))
                    drawPath(light, Color(0xFFFF9E63).copy(alpha = 0.19f), style = Stroke(1f, cap = StrokeCap.Round))
                }
                x += 260f
            }
            y += 81f
        }
        val upper = Path().apply { moveTo(3f, 192f); relativeQuadraticTo(354f, 32f, 714f, 0f) }
        val lower = Path().apply { moveTo(0f, 198f); relativeQuadraticTo(360f, 33f, 720f, 0f) }
        drawPath(upper, Color(0xFFFFD081).copy(alpha = 0.57f), style = Stroke(3f))
        drawPath(lower, Color(0xFF341328).copy(alpha = 0.68f), style = Stroke(5f))
    }
}

private inline fun DrawScope.clipRectTile(x: Float, y: Float, block: DrawScope.() -> Unit) {
    withTransform({
        clipRect(x, y, x + 260f, y + 81f)
        translate(x, y)
    }) { block() }
}
