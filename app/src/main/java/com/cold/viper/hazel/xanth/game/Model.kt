package com.cold.viper.hazel.xanth.game

import android.content.Context
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json

/** A place an egg can come from or go to: a tray, the Forge, the Hold or a chest. */
@Serializable(with = RefSerializer::class)
sealed interface Ref {
    data class Tray(val index: Int) : Ref
    data class Chest(val index: Int) : Ref
    data object Forge : Ref
    data object Hold : Ref

    val code: String
        get() = when (this) {
            is Tray -> "T$index"
            is Chest -> "C$index"
            Forge -> "F"
            Hold -> "H"
        }

    companion object {
        fun parse(code: String): Ref = when {
            code == "F" -> Forge
            code == "H" -> Hold
            code.startsWith("T") -> Tray(code.substring(1).toInt())
            code.startsWith("C") -> Chest(code.substring(1).toInt())
            else -> error("Unknown ref $code")
        }
    }
}

object RefSerializer : KSerializer<Ref> {
    override val descriptor = PrimitiveSerialDescriptor("Ref", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: Ref) = encoder.encodeString(value.code)
    override fun deserialize(decoder: Decoder): Ref = Ref.parse(decoder.decodeString())
}

@Serializable
data class Move(val from: Ref, val to: Ref)

@Serializable
data class Level(
    val trays: List<List<Int>>,
    val orders: List<Int>,
    val recipes: List<List<Int>>? = null,
    val guide: String? = null,
    val links: List<Int>,
    val unlocks: List<Int>,
    val sequence: Boolean = false,
    val slots: List<Int>? = null,
    val delivery: List<Int>? = null,
    val initialForge: Int = 0,
    val rewardBase: Int,
    val edition: Int,
    val theme: Int,
    val cap: Int,
    val solution: List<Move>,
    val minimum: Int? = null,
    val name: String? = null,
)

@Serializable
data class PuzzleState(
    val stacks: List<List<Int>>,
    val forge: Int,
    val hold: Int,
    val open: List<Boolean>,
    val delivered: List<Int>,
    val left: Int,
)

val GameJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    explicitNulls = false
}

object Levels {
    @Volatile
    private var cache: List<Level>? = null

    fun load(context: Context): List<Level> = cache ?: synchronized(this) {
        cache ?: context.assets.open("levels.json").bufferedReader().use { reader ->
            GameJson.decodeFromString<List<Level>>(reader.readText())
        }.also { cache = it }
    }
}
