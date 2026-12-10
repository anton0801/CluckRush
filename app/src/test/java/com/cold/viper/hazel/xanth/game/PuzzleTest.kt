package com.cold.viper.hazel.xanth.game

import org.junit.Assert.assertEquals
import kotlinx.serialization.Serializable
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Calendar

class PuzzleTest {
    private val levels: List<Level> = GameJson.decodeFromString(
        File("src/main/assets/levels.json").readText(),
    )

    @Test
    fun allSixtyLevelsLoad() {
        assertEquals(60, levels.size)
    }

    @Test
    fun everyStoredSolutionIsLegalAndOpensAllChests() {
        levels.forEachIndexed { index, level ->
            var state = Puzzle.initial(level)
            level.solution.forEachIndexed { step, move ->
                state = Puzzle.play(level, state, move)
                    ?: throw AssertionError("Level ${index + 1}: move $step ($move) is not allowed")
            }
            assertTrue("Level ${index + 1} not finished", state.open.all { it })
            assertTrue("Level ${index + 1} over the move cap", state.left >= 0)
        }
    }

    @Serializable
    private data class SolverCase(val level: Int, val after: Int, val path: List<String>?, val unfinished: Boolean)

    /**
     * solver_reference.json holds what the original puzzle.js search returned (limit 24000, as the
     * hint button uses) from the start of each level and after two moves of its stored solution.
     * The port must give the same route, move for move, and the same give-ups.
     */
    @Test
    fun solverMatchesTheOriginalMoveForMove() {
        val cases: List<SolverCase> = GameJson.decodeFromString(File("src/test/resources/solver_reference.json").readText())
        assertEquals(120, cases.size)
        cases.forEach { case ->
            val level = levels[case.level]
            var state = Puzzle.initial(level)
            level.solution.take(case.after).forEach { state = Puzzle.play(level, state, it)!! }
            val result = Puzzle.search(level, state, 24_000)
            val label = "Level ${case.level + 1} after ${case.after} moves"
            assertEquals(label, case.path, result.path?.map { "${it.from.code}>${it.to.code}" })
            assertEquals(label, case.unfinished, result.unfinished)
            result.path?.let { path ->
                path.forEach { state = Puzzle.play(level, state, it)!! }
                assertTrue(label, state.open.all { it })
            }
        }
    }

    @Test
    fun ranksAndUnlocksMatchTheWebRules() {
        assertEquals(3, ProfileRules.rank(5, 7))
        assertEquals(2, ProfileRules.rank(6, 7))
        assertEquals(1, ProfileRules.rank(7, 7))
        assertEquals(1, ProfileRules.unlocked(Profile(), 60))
        assertEquals(4, ProfileRules.unlocked(Profile(stars = mapOf(1 to 3, 3 to 1)), 60))
        assertEquals(60, ProfileRules.unlocked(Profile(stars = mapOf(60 to 2)), 60))
    }

    @Test
    fun weekStartsOnMonday() {
        val sunday = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 6, 15, 0) }
        val monday = Calendar.getInstance().apply { set(2026, Calendar.NOVEMBER, 30, 9, 0) }
        assertEquals("2026-11-30", ProfileRules.weekKey(sunday))
        assertEquals("2026-11-30", ProfileRules.weekKey(monday))
    }

    @Test
    fun dailyStreakAdvancesAndResets() {
        val today = Calendar.getInstance().apply { set(2026, Calendar.DECEMBER, 5, 12, 0) }
        val fresh = ProfileRules.dailyStatus(Profile(), today)
        assertEquals(1, fresh.day)
        assertTrue(fresh.available)
        val streak = ProfileRules.dailyStatus(Profile(daily = Daily("2026-12-04", 3)), today)
        assertEquals(4, streak.day)
        assertEquals(260, streak.amount)
        val broken = ProfileRules.dailyStatus(Profile(daily = Daily("2026-12-01", 5)), today)
        assertEquals(1, broken.day)
        val done = ProfileRules.dailyStatus(Profile(daily = Daily("2026-12-05", 2)), today)
        assertTrue(done.done)
        assertEquals(2, done.day)
    }

    @Test
    fun profileSurvivesASaveRoundTrip() {
        val level = levels[4]
        val attempt = Attempt(edition = 3, index = 4, plan = level.solution, state = Puzzle.initial(level))
        val profile = Profile(coins = 999, stars = mapOf(1 to 3), game = attempt)
        val text = GameJson.encodeToString(Profile.serializer(), profile)
        assertEquals(profile, GameJson.decodeFromString(Profile.serializer(), text))
    }
}
