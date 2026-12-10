package com.cold.viper.hazel.xanth.game

import android.content.Context
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.Calendar
import java.util.Locale

@Serializable
enum class Status {
    @SerialName("playing") Playing,
    @SerialName("stuck") Stuck,
    @SerialName("won") Won,
}

@Serializable
data class HistoryEntry(val state: PuzzleState, val merge: Boolean = false, val plan: List<Move>? = null)

@Serializable
data class WinResult(val rank: Int, val coins: Int)

/** The level being played. Saved after every move so the game resumes where it stopped. */
@Serializable
data class Attempt(
    val revision: Int = 2,
    val edition: Int,
    val index: Int,
    val plan: List<Move>? = null,
    val state: PuzzleState,
    val history: List<HistoryEntry> = emptyList(),
    val unsealed: List<Int> = emptyList(),
    val extra: Int = 0,
    val status: Status = Status.Playing,
    val result: WinResult? = null,
)

@Serializable
data class Week(val wins: List<Int> = emptyList(), val claimed: List<Int> = emptyList())

@Serializable
data class Daily(val last: String = "", val streak: Int = 0)

@Serializable
data class Totals(val merges: Int = 0, val chests: Int = 0)

@Serializable
data class Profile(
    val coins: Int = 140,
    val stars: Map<Int, Int> = emptyMap(),
    val owned: List<Int> = listOf(0),
    val outfit: Int = 0,
    val music: Boolean = true,
    val sound: Boolean = true,
    val motion: Boolean = true,
    val weekly: Map<String, Week> = emptyMap(),
    val daily: Daily = Daily(),
    val challenges: Map<String, Boolean> = emptyMap(),
    val totals: Totals = Totals(),
    val game: Attempt? = null,
)

data class Outfit(val name: String, val image: String, val cost: Int, val style: String, val note: String)

data class DailyStatus(val key: String, val day: Int, val done: Boolean, val amount: Int, val available: Boolean)

object ProfileRules {
    val outfits = listOf(
        Outfit("Classic Hen", "hen-0", 0, "classic", "The original workshop look."),
        Outfit("Ruby Aviator", "hen-3", 420, "ruby", "Racing goggles with a ruby finish."),
        Outfit("Little Monarch", "hen-4", 950, "gold", "A gold crown for the keeper of the vault."),
        Outfit("Star Wizard", "hen-5", 1700, "aura", "A star-studded hat for late-night forging."),
        Outfit("Midnight Driver", "hen-driver", 780, "blue", "A pit-crew vest and midnight goggles."),
        Outfit("Pearl Mechanic", "hen-mechanic", 1200, "copper", "A pearl cap and a workshop apron."),
    )

    val dailyCoins = listOf(100, 145, 200, 260, 330, 435, 650)

    private fun midnight(now: Calendar): Calendar = (now.clone() as Calendar).apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    private fun format(day: Calendar): String = String.format(
        Locale.US, "%04d-%02d-%02d",
        day.get(Calendar.YEAR), day.get(Calendar.MONTH) + 1, day.get(Calendar.DAY_OF_MONTH),
    )

    fun dateKey(now: Calendar = Calendar.getInstance()): String = format(midnight(now))

    /** Monday of the current week, as yyyy-mm-dd. */
    fun weekKey(now: Calendar = Calendar.getInstance()): String {
        val day = midnight(now)
        val sundayBased = day.get(Calendar.DAY_OF_WEEK) - 1
        day.add(Calendar.DAY_OF_MONTH, -((sundayBased + 6) % 7))
        return format(day)
    }

    fun dailyStatus(profile: Profile, now: Calendar = Calendar.getInstance()): DailyStatus {
        val key = dateKey(now)
        val daily = profile.daily
        val yesterday = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -1) }
        val done = daily.last == key
        val day = when {
            done -> daily.streak
            daily.last == dateKey(yesterday) -> daily.streak % 7 + 1
            else -> 1
        }.coerceIn(1, 7)
        return DailyStatus(key, day, done, dailyCoins[day - 1], !done && daily.last < key)
    }

    fun canBuy(profile: Profile, cost: Int) = cost >= 0 && profile.coins >= cost

    fun rank(used: Int, cap: Int) = when {
        used <= cap - 2 -> 3
        used == cap - 1 -> 2
        else -> 1
    }

    fun unlocked(profile: Profile, max: Int) = minOf(max, (profile.stars.keys.maxOrNull() ?: 0).coerceAtLeast(0) + 1)
}

class ProfileStore(context: Context) {
    private val prefs = context.getSharedPreferences("cluck_rush", Context.MODE_PRIVATE)

    fun load(): Profile = try {
        val saved = prefs.getString(KEY, null)?.let { GameJson.decodeFromString<Profile>(it) } ?: Profile()
        if (saved.game?.revision != 2) saved.copy(game = null) else saved
    } catch (_: Exception) {
        Profile()
    }

    fun save(profile: Profile) {
        prefs.edit().putString(KEY, GameJson.encodeToString(Profile.serializer(), profile)).apply()
    }

    private companion object {
        const val KEY = "cluck-rush-profile-v1"
    }
}
