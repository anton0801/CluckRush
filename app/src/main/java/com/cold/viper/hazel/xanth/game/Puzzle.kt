package com.cold.viper.hazel.xanth.game

/**
 * Rules of the egg puzzle and the hint solver (A* search over board states).
 * A straight port of the original puzzle.js, so hints and move checks behave the same.
 */
object Puzzle {
    private const val INF = Int.MAX_VALUE / 4

    fun recipe(level: Level, index: Int): List<Int> =
        level.recipes?.getOrNull(index) ?: listOf(level.orders[index])

    fun initial(level: Level) = PuzzleState(
        stacks = level.trays.map { it.toList() },
        forge = level.initialForge,
        hold = 0,
        open = level.orders.map { false },
        delivered = level.orders.map { 0 },
        left = level.cap,
    )

    fun source(state: PuzzleState, from: Ref): Int = when (from) {
        Ref.Hold -> state.hold
        Ref.Forge -> state.forge
        is Ref.Tray -> state.stacks.getOrNull(from.index)?.lastOrNull() ?: 0
        is Ref.Chest -> 0
    }

    fun sealed(level: Level, state: PuzzleState, index: Int, opened: Int = state.open.count { it }): Boolean {
        val key = level.links.getOrNull(index)
        return opened < (level.unlocks.getOrNull(index) ?: 0) ||
            (key != null && key >= 0 && !state.open.getOrElse(key) { false })
    }

    fun pending(level: Level, state: PuzzleState, index: Int): List<Int> =
        if (state.open[index]) emptyList() else recipe(level, index).drop(state.delivered[index])

    fun moves(level: Level, state: PuzzleState): List<Move> {
        if (state.left <= 0 || state.open.all { it }) return emptyList()
        val available = ArrayList<Move>()
        val opens = state.open.count { it }
        val needs = state.open.indices.map { pending(level, state, it) }
        val max = needs.flatten().maxOrNull() ?: return emptyList()
        val first = state.open.indexOf(false)
        val live = state.stacks.indices.map { !sealed(level, state, it, opens) }
        val sources = state.stacks.indices.map { Ref.Tray(it) } + Ref.Hold + Ref.Forge
        for (from in sources) {
            if (from is Ref.Tray && !live[from.index]) continue
            val egg = source(state, from)
            if (egg == 0) continue
            for (index in needs.indices) {
                val dispatch = level.delivery?.getOrNull(index) ?: -1
                if (egg == needs[index].firstOrNull() &&
                    (dispatch < 0 || (from is Ref.Tray && from.index == dispatch)) &&
                    (!level.sequence || index == first)
                ) {
                    available += Move(from, Ref.Chest(index))
                }
            }
            if (from != Ref.Forge && egg + state.forge <= max) {
                available += Move(from, Ref.Forge)
            }
            val slots = level.slots
            if (slots != null) {
                for (index in live.indices) {
                    val stack = state.stacks[index]
                    val same = from is Ref.Tray && from.index == index
                    if (!same && live[index] && stack.size < (slots.getOrNull(index) ?: 0) &&
                        (stack.isEmpty() || stack.last() >= egg)
                    ) {
                        available += Move(from, Ref.Tray(index))
                    }
                }
            }
            if (from != Ref.Hold && state.hold == 0) available += Move(from, Ref.Hold)
        }
        return available
    }

    fun apply(level: Level, state: PuzzleState, action: Move): PuzzleState {
        val egg = source(state, action.from)
        val stacks = state.stacks.toMutableList()
        var forge = state.forge
        var hold = state.hold
        val open = state.open.toMutableList()
        val delivered = state.delivered.toMutableList()
        when (val from = action.from) {
            Ref.Forge -> forge = 0
            Ref.Hold -> hold = 0
            is Ref.Tray -> stacks[from.index] = stacks[from.index].dropLast(1)
            is Ref.Chest -> Unit
        }
        when (val to = action.to) {
            Ref.Forge -> forge += egg
            Ref.Hold -> hold = egg
            is Ref.Tray -> stacks[to.index] = stacks[to.index] + egg
            is Ref.Chest -> {
                delivered[to.index] = delivered[to.index] + 1
                open[to.index] = delivered[to.index] == recipe(level, to.index).size
            }
        }
        return PuzzleState(stacks, forge, hold, open, delivered, state.left - 1)
    }

    fun play(level: Level, state: PuzzleState, action: Move): PuzzleState? =
        if (moves(level, state).any { it == action }) apply(level, state, action) else null

    private fun key(state: PuzzleState): String =
        state.stacks.joinToString("/") { it.joinToString(",") } + "|" +
            listOf(state.forge, state.hold, state.delivered.joinToString("")).joinToString("|")

    /** Relax tray and order constraints to estimate the fewest remaining placements. */
    private fun estimate(level: Level, state: PuzzleState, cache: HashMap<String, Int>): Int {
        val demand = state.open.indices.flatMap { pending(level, state, it) }.sortedDescending()
        if (demand.isEmpty()) return 0
        val eggs = (state.stacks.flatten() + state.forge + state.hold).filter { it != 0 }.sortedDescending()
        val id = demand.joinToString(",") + "|" + eggs.joinToString(",")
        var requiredMerges = cache[id]
        if (requiredMerges == null) {
            val need = demand.sum()
            var capacity = 0
            var count = 0
            for ((index, value) in eggs.withIndex()) {
                capacity += value
                if (capacity >= need) {
                    count = index + 1
                    break
                }
            }
            val top = demand[0]
            val stock = HashMap<Int, Int>()
            val sums = BooleanArray(top + 1).also { it[0] = true }
            for (value in eggs) {
                if (value > top) continue
                stock[value] = (stock[value] ?: 0) + 1
                for (sum in top downTo value) if (sums[sum - value]) sums[sum] = true
            }
            var missing = 0
            for (value in demand) {
                if (!sums[value]) return INF
                val quantity = stock[value] ?: 0
                if (quantity > 0) stock[value] = quantity - 1 else missing++
            }
            requiredMerges = if (count > 0) maxOf(0, missing, count - demand.size) else INF
            cache[id] = requiredMerges
        }
        return demand.size + requiredMerges + if (requiredMerges != 0 && state.forge == 0) 1 else 0
    }

    private class Node(
        val state: PuzzleState,
        val parent: Node?,
        val action: Move?,
        val priority: Int,
        val depth: Int,
        val id: String,
    )

    /** Binary min-heap with the same tie-breaking as the original, so hints match. */
    private class Queue {
        val items = ArrayList<Node>()

        fun push(item: Node) {
            var index = items.size
            items.add(item)
            while (index > 0) {
                val parent = (index - 1) shr 1
                if (items[parent].priority <= item.priority) break
                items[index] = items[parent]
                index = parent
            }
            items[index] = item
        }

        fun pop(): Node {
            val first = items[0]
            val tail = items.removeAt(items.size - 1)
            if (items.isEmpty()) return first
            var index = 0
            while (2 * index + 1 < items.size) {
                var child = 2 * index + 1
                if (child + 1 < items.size && items[child + 1].priority < items[child].priority) child++
                if (tail.priority <= items[child].priority) break
                items[index] = items[child]
                index = child
            }
            items[index] = tail
            return first
        }
    }

    data class SearchResult(val path: List<Move>?, val unfinished: Boolean)

    fun search(level: Level, start: PuzzleState, limit: Int = 100_000): SearchResult {
        val queue = Queue()
        val seen = HashMap<String, Int>()
        val costs = HashMap<String, Int>()
        val startEstimate = estimate(level, start, costs)
        if (startEstimate > start.left) return SearchResult(null, false)
        val startKey = key(start)
        queue.push(Node(start, null, null, startEstimate * 128, 0, startKey))
        seen[startKey] = 0
        var expanded = 0
        while (queue.items.isNotEmpty() && expanded < limit) {
            val current = queue.pop()
            if (seen[current.id] != current.depth) continue
            expanded++
            if (current.state.open.all { it }) {
                val path = ArrayList<Move>()
                var node: Node? = current
                while (node?.parent != null) {
                    path.add(node.action!!)
                    node = node.parent
                }
                path.reverse()
                return SearchResult(path, false)
            }
            for (action in moves(level, current.state)) {
                val state = apply(level, current.state, action)
                val id = key(state)
                val depth = current.depth + 1
                if ((seen[id] ?: INF) <= depth) continue
                val lower = estimate(level, state, costs)
                if (lower > state.left) continue
                seen[id] = depth
                queue.push(Node(state, current, action, (depth + lower) * 128 - depth, depth, id))
            }
        }
        return SearchResult(null, queue.items.isNotEmpty())
    }

    fun solve(level: Level, start: PuzzleState, limit: Int = 100_000): List<Move>? =
        search(level, start, limit).path
}
