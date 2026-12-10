package com.cold.viper.hazel.xanth.game

import android.app.Application
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cold.viper.hazel.xanth.audio.SoundManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Page { Home, Map, Wardrobe, Daily, Weekly, Challenges, Play }

enum class Pref { Music, Sound, Motion }

data class Chapter(val name: String, val backdrop: String)
data class Milestone(val wins: Int, val coins: Int)
data class Challenge(val id: String, val name: String, val details: String, val target: Int, val coins: Int)
data class Feedback(val text: String, val warn: Boolean, val id: Int)

sealed interface GameDialog {
    data object Settings : GameDialog
    data object Help : GameDialog
    data object Hint : GameDialog
    data object Restart : GameDialog
    data object Boosters : GameDialog
    data object Stuck : GameDialog
    data class TryAnother(val reason: String) : GameDialog
    data class Complete(val rank: Int, val coins: Int, val final: Boolean) : GameDialog
    data class Reward(val title: String, val coins: Int, val picture: String, val animate: Boolean, val id: Int) : GameDialog
    data class UnlockOutfit(val index: Int) : GameDialog
}

/** Every button in the game maps to one of these, like the data-act attributes of the web version. */
sealed interface Act {
    data object Home : Act
    data object Map : Act
    data object Wardrobe : Act
    data object Daily : Act
    data object Weekly : Act
    data object Challenges : Act
    data object Continue : Act
    data class Chapter(val delta: Int) : Act
    data class PickLevel(val index: Int) : Act
    data class Start(val index: Int) : Act
    data object Next : Act
    data object Retry : Act
    data class Source(val ref: Ref) : Act
    data class Target(val ref: Ref) : Act
    data object Settings : Act
    data object Help : Act
    data object Close : Act
    data class Toggle(val pref: Pref) : Act
    data object Undo : Act
    data object Replay : Act
    data object Hint : Act
    data object UseHint : Act
    data object Boosters : Act
    data object More : Act
    data object Unseal : Act
    data object DailyClaim : Act
    data class WeekClaim(val index: Int) : Act
    data class ChallengeClaim(val index: Int) : Act
    data class PreviewOutfit(val index: Int) : Act
    data class OutfitStep(val delta: Int) : Act
    data class Outfit(val index: Int) : Act
    data class BuyOutfit(val index: Int) : Act
}

class GameViewModel(app: Application) : AndroidViewModel(app) {
    val levels: List<Level> = Levels.load(app)
    private val store = ProfileStore(app)
    private val sounds = SoundManager(app)

    var profile by mutableStateOf(store.load())
        private set
    var page by mutableStateOf(Page.Home)
        private set
    var selected by mutableStateOf<Ref?>(null)
        private set
    var hint by mutableStateOf<Move?>(null)
        private set
    var pose by mutableIntStateOf(0)
        private set
    var speech by mutableStateOf("")
        private set
    var speechTick by mutableIntStateOf(0)
        private set
    var flourish by mutableStateOf<Ref?>(null)
        private set
    var flourishTick by mutableIntStateOf(0)
        private set
    var feedback by mutableStateOf<Feedback?>(null)
        private set
    var dialog by mutableStateOf<GameDialog?>(null)
        private set
    var dialogStatus by mutableStateOf<String?>(null)
        private set
    var rewardRevealing by mutableStateOf(false)
        private set
    var mapSelection by mutableIntStateOf(0)
        private set
    var mapChapter by mutableIntStateOf(0)
        private set
    var outfitPreview by mutableIntStateOf(0)
        private set
    var outfitRailTick by mutableIntStateOf(0)
        private set

    private var foreground = false
    private var counter = 0
    private var speechJob: Job? = null
    private var feedbackJob: Job? = null
    private var rewardJob: Job? = null
    private var searching = false

    val chapters = listOf(
        Chapter("Jewel Workshop", "room-1"), Chapter("Blossom Lane", "road-1"), Chapter("Amber Vault", "room-2"),
        Chapter("Canyon Drive", "road-2"), Chapter("Pearl Workshop", "room-3"), Chapter("Frost Highway", "road-3"),
        Chapter("Emerald Conservatory", "room-4"), Chapter("Jungle Road", "road-4"),
        Chapter("Starlight Observatory", "room-5"), Chapter("Lantern Avenue", "road-5"),
    )
    val milestones = listOf(Milestone(1, 180), Milestone(3, 420), Milestone(6, 850))
    val challenges = listOf(
        Challenge("merges", "Forge Apprentice", "Merge 12 eggs on first clears.", 12, 180),
        Challenge("chests", "Chest Keeper", "Open 30 chests on first clears.", 30, 280),
        Challenge("stars", "Star Collector", "Earn 45 campaign stars.", 45, 460),
        Challenge("wins", "Road to Riches", "Clear 30 different levels.", 30, 650),
        Challenge("perfect", "Golden Touch", "Earn three stars on 25 levels.", 25, 1100),
        Challenge("master", "Master of the Forge", "Clear all 60 levels.", 60, 1650),
    )

    init {
        mapSelection = unlocked() - 1
        mapChapter = mapSelection / 6
        outfitPreview = profile.outfit
        val saved = profile.game
        if (saved != null && saved.status != Status.Won && levels.getOrNull(saved.index)?.edition != saved.edition) {
            profile = profile.copy(game = if (saved.index in levels.indices) newAttempt(saved.index) else null)
            save()
        }
        navigate(Page.Home)
    }

    // ---- derived values -------------------------------------------------------------------

    fun unlocked() = ProfileRules.unlocked(profile, levels.size)

    val game: Attempt? get() = profile.game

    fun baseLevel(): Level = levels[profile.game!!.index]

    /** The current level with the trays the player paid to unseal opened up. */
    fun levelNow(): Level {
        val session = profile.game!!
        val base = levels[session.index]
        return base.copy(
            unlocks = base.unlocks.mapIndexed { index, need -> if (index in session.unsealed) 0 else need },
            links = base.links.mapIndexed { index, key -> if (index in session.unsealed) -1 else key },
        )
    }

    fun weeklyStatus(): Week = profile.weekly[ProfileRules.weekKey()] ?: Week()

    fun challengeProgress(id: String): Int {
        val badges = profile.stars.values
        return when (id) {
            "merges" -> profile.totals.merges
            "chests" -> profile.totals.chests
            "stars" -> badges.sum()
            "perfect" -> badges.count { it == 3 }
            else -> badges.size
        }
    }

    fun henImage(kind: Int): String =
        if (profile.outfit != 0) ProfileRules.outfits[profile.outfit].image else "hen-$kind"

    fun sceneName(): String = when (page) {
        Page.Home -> "menu"
        Page.Map -> chapters[mapChapter].backdrop
        Page.Wardrobe -> "room-4"
        Page.Daily, Page.Weekly -> "room-2"
        Page.Challenges -> "room-5"
        Page.Play -> profile.game?.let { chapters[levels[it.index].theme].backdrop } ?: "menu"
    }

    fun describe(ref: Ref): String = when (ref) {
        Ref.Forge -> "Forge"
        Ref.Hold -> "Hold"
        is Ref.Tray -> "tray ${ref.index + 1}"
        is Ref.Chest -> "chest ${ref.index + 1}"
    }

    // ---- lifecycle ------------------------------------------------------------------------

    fun setForeground(visible: Boolean) {
        foreground = visible
        syncAudio()
    }

    /** System back: close a dialog, then return to the menu, then leave the app. */
    fun onBack(): Boolean = when {
        dialog != null -> {
            closeModal(); true
        }
        page != Page.Home -> {
            sound("tap"); navigate(Page.Home); true
        }
        else -> false
    }

    override fun onCleared() {
        sounds.release()
    }

    // ---- helpers --------------------------------------------------------------------------

    private fun save() = store.save(profile)

    private fun setGame(attempt: Attempt?) {
        profile = profile.copy(game = attempt)
    }

    private fun sound(name: String) {
        if (profile.sound) sounds.play(name)
    }

    private fun syncAudio() = sounds.setMusic(profile.music && foreground)

    private fun systemReducedMotion(): Boolean = Settings.Global.getFloat(
        getApplication<Application>().contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f,
    ) == 0f

    private fun showFeedback(message: String, warn: Boolean = false) {
        feedbackJob?.cancel()
        feedback = Feedback(message, warn, ++counter)
        feedbackJob = viewModelScope.launch {
            delay(1550)
            feedback = null
        }
    }

    private fun encourage(line: String, emotion: Int) {
        speech = line
        pose = emotion
        speechTick++
        speechJob?.cancel()
        speechJob = viewModelScope.launch {
            delay(4000)
            speech = ""
            pose = 0
        }
    }

    private fun showDialog(next: GameDialog) {
        dialog = next
        dialogStatus = null
    }

    private fun modalNotice() {
        dialogStatus = "Not enough coins."
    }

    /** Closing a dialog over a finished level leads to the level map, as in the original. */
    private fun closeModal() {
        dialog = null
        dialogStatus = null
        rewardJob?.cancel()
        rewardRevealing = false
        if (page == Page.Play && profile.game?.status == Status.Won) navigate(Page.Map)
    }

    private fun navigate(next: Page) {
        dialog = null
        dialogStatus = null
        rewardJob?.cancel()
        rewardRevealing = false
        page = next
        selected = null
        hint = null
        flourish = null
        feedbackJob?.cancel()
        feedback = null
        when (next) {
            Page.Map -> renderMap()
            Page.Play -> renderPlay()
            else -> Unit
        }
    }

    private fun renderMap() {
        val first = mapChapter * 6
        if (mapSelection / 6 != mapChapter) {
            mapSelection = maxOf(first, minOf(first + 5, unlocked() - 1))
        }
    }

    /** First three levels walk the player through the solution move by move. */
    private fun renderPlay() {
        val session = profile.game ?: return navigate(Page.Home)
        val level = levelNow()
        val guide = level.guide != null && session.status == Status.Playing
        if (guide && hint == null && session.index < 3) {
            hint = session.plan?.firstOrNull() ?: Puzzle.solve(level, session.state, 10_000)?.firstOrNull()
        }
    }

    private fun newAttempt(index: Int): Attempt {
        val level = levels[index]
        return Attempt(
            edition = level.edition, index = index, plan = level.solution,
            state = Puzzle.initial(level),
        )
    }

    private fun start(index: Int) {
        if (index !in levels.indices || index >= unlocked()) return
        profile = profile.copy(game = newAttempt(index))
        mapChapter = index / 6
        mapSelection = index
        speech = ""
        pose = 0
        save()
        navigate(Page.Play)
    }

    // ---- puzzle ---------------------------------------------------------------------------

    private fun choose(ref: Ref) {
        val session = profile.game ?: return
        if (session.status != Status.Playing) return
        if (Puzzle.moves(levelNow(), session.state).none { it.from == ref }) {
            showFeedback("That egg is blocked", warn = true)
            sound("error")
            return
        }
        selected = if (selected == ref) null else ref
        flourish = null
        sound("tap")
        renderPlay()
    }

    private fun place(ref: Ref) {
        val session = profile.game ?: return
        if (session.status != Status.Playing) return
        val from = selected
        if (from == null) {
            showFeedback("Choose an egg first", warn = true)
            sound("error")
            return
        }
        val level = levelNow()
        val before = session.state
        val move = Move(from, ref)
        val next = Puzzle.play(level, before, move)
        if (next == null) {
            val dispatch = if (ref is Ref.Chest) level.delivery?.getOrNull(ref.index) ?: -1 else -1
            val message = when {
                ref == Ref.Forge -> "That total is too large for the remaining orders."
                ref == Ref.Hold -> "Hold is full"
                ref is Ref.Tray -> "Use an empty pocket above an equal or larger egg."
                dispatch >= 0 && !(from is Ref.Tray && from.index == dispatch) -> "Deliver through tray ${dispatch + 1}."
                else -> "Check the next egg for that chest."
            }
            showFeedback(message, warn = true)
            sound("error")
            return
        }
        val merge = ref == Ref.Forge && before.forge > 0
        val equation = if (merge) "${before.forge} + ${Puzzle.source(before, move.from)} = ${next.forge}" else ""
        val delivered = ref is Ref.Chest
        val chest = ref is Ref.Chest && next.open[ref.index]
        val follows = session.plan?.firstOrNull() == move
        val history = session.history + HistoryEntry(before, merge, session.plan)
        val plan = if (follows) session.plan!!.drop(1) else null
        var updated = session.copy(history = history, state = next, plan = plan)
        selected = null
        hint = null
        flourish = if (merge || chest) ref else null
        if (merge || chest) flourishTick++
        if (delivered || merge || plan != null) {
            val praises = listOf("Nice move!", "Well played!", "That’s it!", "Keep it up!", "Clever move!")
            showFeedback(
                when {
                    chest -> "Chest unlocked!"
                    delivered -> "Order updated!"
                    merge -> equation
                    else -> praises[(session.index + history.size) % praises.size]
                },
            )
            if (chest || merge || history.size % 4 == 0) {
                val lines = when {
                    chest -> listOf("That’s a keeper!" to "keeper", "One step closer!" to "closer")
                    merge -> listOf("Two eggs, twice the shine!" to "shine", "Look at that sparkle!" to "sparkle")
                    else -> listOf("You’re on a roll!" to "roll", "I like that move!" to "clever")
                }
                val (line, voice) = lines[(session.index + history.size) % lines.size]
                encourage(line, 1)
                if ((chest && !next.open.all { it }) || (merge && history.size % 4 == 2) ||
                    (!merge && !chest && history.size % 8 == 0)
                ) {
                    sound("voice-$voice")
                }
            }
        } else if (move.to is Ref.Tray && history.size % 5 == 0) {
            encourage("That freed another pocket.", 2)
        }
        sound(if (chest) "chest" else if (merge) "merge" else "move")
        when {
            next.open.all { it } -> {
                setGame(updated)
                complete()
            }
            next.left == 0 || Puzzle.moves(level, next).isEmpty() -> {
                updated = updated.copy(status = Status.Stuck)
                setGame(updated)
                save()
                renderPlay()
                showDialog(GameDialog.Stuck)
            }
            else -> {
                setGame(updated)
                save()
                renderPlay()
            }
        }
    }

    private fun complete() {
        val session = profile.game ?: return
        val level = levels[session.index]
        val used = level.cap + session.extra - session.state.left
        val rank = ProfileRules.rank(used, level.cap)
        val earnings = level.rewardBase + rank * 15
        val number = session.index + 1
        val previous = profile.stars[number] ?: 0
        val firstClear = previous == 0
        val coins = if (previous != 0) maxOf(0, rank - previous) * 15 else earnings
        val key = ProfileRules.weekKey()
        var week = weeklyStatus()
        if (session.index !in week.wins) week = week.copy(wins = week.wins + session.index)
        val totals = if (firstClear) {
            profile.totals.copy(
                merges = profile.totals.merges + session.history.count { it.merge },
                chests = profile.totals.chests + level.orders.size,
            )
        } else {
            profile.totals
        }
        profile = profile.copy(
            coins = profile.coins + coins,
            stars = profile.stars + (number to maxOf(rank, previous)),
            weekly = profile.weekly + (key to week),
            totals = totals,
            game = session.copy(status = Status.Won, result = WinResult(rank, coins)),
        )
        save()
        renderPlay()
        sound("win")
        showDialog(GameDialog.Complete(rank, coins, session.index == levels.lastIndex))
    }

    private fun undo() {
        val run = profile.game ?: return
        if (run.status == Status.Won) return
        val previous = run.history.lastOrNull() ?: return
        setGame(run.copy(history = run.history.dropLast(1), state = previous.state, plan = previous.plan, status = Status.Playing))
        selected = null
        hint = null
        flourish = null
        speech = ""
        save()
        if (dialog != null) closeModal()
        renderPlay()
        sound("move")
    }

    private fun spend(coins: Int): Boolean {
        if (!ProfileRules.canBuy(profile, coins)) {
            showFeedback("Not enough coins", warn = true)
            sound("error")
            return false
        }
        profile = profile.copy(coins = profile.coins - coins)
        return true
    }

    private fun useHint() {
        val run = profile.game ?: return
        val known = run.plan
        if (known != null) {
            finishHint(Puzzle.SearchResult(known, false))
            return
        }
        if (searching) return
        searching = true
        val level = levelNow()
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) { Puzzle.search(level, run.state, 24_000) }
            searching = false
            if (profile.game?.state == run.state) finishHint(result)
        }
    }

    private fun finishHint(result: Puzzle.SearchResult) {
        val plan = result.path
        if (plan.isNullOrEmpty()) {
            val reason = if (result.unfinished) {
                "The search could not find a route quickly. Try undoing a move."
            } else {
                "No solution from this position within the move limit."
            }
            showDialog(GameDialog.TryAnother(reason))
            return
        }
        setGame(profile.game?.copy(plan = plan))
        if (!spend(25)) {
            modalNotice()
            return
        }
        save()
        val first = plan[0]
        hint = first
        selected = first.from
        flourish = null
        if (dialog != null) closeModal()
        encourage("Try ${describe(first.to)}!", 2)
        renderPlay()
        showFeedback("Follow the glow")
        sound("cluck")
    }

    private fun addMoves() {
        val run = profile.game ?: return
        if (run.extra >= 6) return
        if (!spend(70)) return modalNotice()
        setGame(
            run.copy(
                extra = run.extra + 3,
                state = run.state.copy(left = run.state.left + 3),
                history = run.history.map { it.copy(state = it.state.copy(left = it.state.left + 3)) },
                status = Status.Playing,
            ),
        )
        save()
        closeModal()
        renderPlay()
        showFeedback("+3 moves")
        sound("merge")
    }

    private fun unseal() {
        val run = profile.game ?: return
        val configuration = levelNow()
        val slot = configuration.trays.indices.firstOrNull { Puzzle.sealed(configuration, run.state, it) } ?: -1
        if (slot < 0 || !spend(85)) {
            modalNotice()
            return
        }
        var updated = run.copy(unsealed = run.unsealed + slot)
        if (updated.state.left > 0) updated = updated.copy(status = Status.Playing)
        setGame(updated)
        save()
        closeModal()
        renderPlay()
        showFeedback("Tray unsealed!")
        sound("chest")
        if (updated.state.left == 0) showDialog(GameDialog.Stuck)
    }

    // ---- rewards and wardrobe -------------------------------------------------------------

    private fun reward(title: String, coins: Int, picture: String) {
        rewardJob?.cancel()
        val animate = profile.motion && !systemReducedMotion()
        val shown = GameDialog.Reward(title, coins, picture, animate, ++counter)
        showDialog(shown)
        rewardRevealing = animate
        if (!animate) {
            sound("chest")
            return
        }
        sound("merge")
        rewardJob = viewModelScope.launch {
            delay(1450)
            if (dialog != shown) return@launch
            rewardRevealing = false
            sound("chest")
        }
    }

    private fun dailyClaim() {
        val status = ProfileRules.dailyStatus(profile)
        if (!status.available) return
        profile = profile.copy(daily = Daily(status.key, status.day), coins = profile.coins + status.amount)
        save()
        reward("Daily Reward", status.amount, "chest-daily")
    }

    private fun weeklyClaim(index: Int) {
        val tier = milestones.getOrNull(index) ?: return
        val week = weeklyStatus()
        if (index in week.claimed || week.wins.size < tier.wins) return
        profile = profile.copy(
            weekly = profile.weekly + (ProfileRules.weekKey() to week.copy(claimed = week.claimed + index)),
            coins = profile.coins + tier.coins,
        )
        save()
        reward("Weekly Reward", tier.coins, if (index == 1) "chest-blue" else "chest")
    }

    private fun challengeClaim(index: Int) {
        val challenge = challenges.getOrNull(index) ?: return
        if (profile.challenges[challenge.id] == true || challengeProgress(challenge.id) < challenge.target) return
        profile = profile.copy(
            challenges = profile.challenges + (challenge.id to true),
            coins = profile.coins + challenge.coins,
        )
        save()
        reward("Challenge Reward", challenge.coins, "chest")
    }

    private fun selectOutfit(index: Int) {
        if (index !in ProfileRules.outfits.indices) return
        if (index in profile.owned) {
            profile = profile.copy(outfit = index)
            save()
            showFeedback("Outfit equipped!")
            sound("cluck")
        } else {
            showDialog(GameDialog.UnlockOutfit(index))
        }
    }

    private fun buyOutfit(index: Int) {
        val item = ProfileRules.outfits.getOrNull(index) ?: return
        if (index in profile.owned) return
        if (!spend(item.cost)) return modalNotice()
        profile = profile.copy(owned = profile.owned + index, outfit = index)
        outfitPreview = index
        save()
        closeModal()
        showFeedback("Outfit equipped!")
        sound("cluck")
    }

    private fun toggle(pref: Pref) {
        profile = when (pref) {
            Pref.Music -> profile.copy(music = !profile.music)
            Pref.Sound -> profile.copy(sound = !profile.sound)
            Pref.Motion -> profile.copy(motion = !profile.motion)
        }
        if (pref == Pref.Sound && !profile.sound) sounds.stopEffects()
        save()
        syncAudio()
        showDialog(GameDialog.Settings)
    }

    // ---- input ----------------------------------------------------------------------------

    fun onAct(act: Act) {
        if (act !is Act.Source && act !is Act.Target) sound("tap")
        when (act) {
            Act.Wardrobe -> {
                outfitPreview = profile.outfit
                outfitRailTick++
                navigate(Page.Wardrobe)
            }
            Act.Home -> navigate(Page.Home)
            Act.Daily -> navigate(Page.Daily)
            Act.Weekly -> navigate(Page.Weekly)
            Act.Challenges -> navigate(Page.Challenges)
            Act.Map -> {
                mapSelection = unlocked() - 1
                mapChapter = mapSelection / 6
                navigate(Page.Map)
            }
            Act.Continue -> {
                val current = profile.game
                if (current != null && current.status != Status.Won) {
                    navigate(Page.Play)
                    if (current.status == Status.Stuck) showDialog(GameDialog.Stuck)
                } else {
                    start(unlocked() - 1)
                }
            }
            is Act.Chapter -> {
                mapChapter = (mapChapter + act.delta).coerceIn(0, chapters.lastIndex)
                renderMap()
            }
            is Act.PickLevel -> {
                mapSelection = act.index
                renderMap()
            }
            is Act.Start -> {
                val current = profile.game
                if (current?.index == act.index && current.status != Status.Won) {
                    navigate(Page.Play)
                    if (current.status == Status.Stuck) showDialog(GameDialog.Stuck)
                } else {
                    start(act.index)
                }
            }
            Act.Next -> profile.game?.let { start(it.index + 1) }
            Act.Retry -> profile.game?.let { start(it.index) }
            is Act.Source -> choose(act.ref)
            is Act.Target -> place(act.ref)
            Act.Settings -> showDialog(GameDialog.Settings)
            Act.Help -> showDialog(GameDialog.Help)
            Act.Close -> closeModal()
            is Act.Toggle -> toggle(act.pref)
            Act.Undo -> undo()
            Act.Replay -> showDialog(GameDialog.Restart)
            Act.Hint -> showDialog(GameDialog.Hint)
            Act.UseHint -> useHint()
            Act.Boosters -> showDialog(GameDialog.Boosters)
            Act.More -> addMoves()
            Act.Unseal -> unseal()
            Act.DailyClaim -> dailyClaim()
            is Act.WeekClaim -> weeklyClaim(act.index)
            is Act.ChallengeClaim -> challengeClaim(act.index)
            is Act.PreviewOutfit -> {
                outfitPreview = act.index
                outfitRailTick++
            }
            is Act.OutfitStep -> {
                val count = ProfileRules.outfits.size
                outfitPreview = (outfitPreview + act.delta + count) % count
                outfitRailTick++
            }
            is Act.Outfit -> selectOutfit(act.index)
            is Act.BuyOutfit -> buyOutfit(act.index)
        }
    }
}
