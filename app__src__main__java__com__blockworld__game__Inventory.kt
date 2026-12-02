package com.blockworld.game

/** A row of slots: item id, how many, and the remaining uses of a tool. */
class ItemSlots(val size: Int) {
    val ids = IntArray(size)
    val counts = IntArray(size)
    val durs = IntArray(size)

    fun empty(i: Int): Boolean = ids[i] == 0 || counts[i] <= 0

    @Synchronized
    fun clear(i: Int) {
        ids[i] = 0
        counts[i] = 0
        durs[i] = 0
    }

    @Synchronized
    fun clearAll() {
        for (i in 0 until size) clear(i)
    }

    @Synchronized
    fun set(i: Int, id: Int, n: Int, dur: Int) {
        ids[i] = id
        counts[i] = n
        durs[i] = dur
    }

    @Synchronized
    fun copyFrom(o: ItemSlots) {
        val n = Math.min(size, o.size)
        for (i in 0 until n) set(i, o.ids[i], o.counts[i], o.durs[i])
    }

    /** Puts items into the first places that fit. Returns how many did not fit. */
    @Synchronized
    fun add(id: Int, n: Int, dur: Int): Int {
        if (id == 0 || n <= 0) return 0
        var left = n
        val max = Items.maxStack(id)
        if (max > 1) {
            for (i in 0 until size) {
                if (left <= 0) break
                if (ids[i] == id && counts[i] > 0 && counts[i] < max) {
                    val k = Math.min(left, max - counts[i])
                    counts[i] += k
                    left -= k
                }
            }
        }
        var i = 0
        while (left > 0 && i < size) {
            if (empty(i)) {
                val k = Math.min(left, max)
                ids[i] = id
                counts[i] = k
                durs[i] = if (max == 1) (if (dur > 0) dur else Items.maxDur(id)) else 0
                left -= k
            }
            i++
        }
        return left
    }

    @Synchronized
    fun count(id: Int): Int {
        var c = 0
        for (i in 0 until size) {
            if (ids[i] == id && counts[i] > 0) c += counts[i]
        }
        return c
    }

    /** Takes n items of this id away. Returns false (and takes nothing) when there are not enough. */
    @Synchronized
    fun remove(id: Int, n: Int): Boolean {
        if (count(id) < n) return false
        var left = n
        for (i in 0 until size) {
            if (left <= 0) break
            if (ids[i] == id && counts[i] > 0) {
                val k = Math.min(left, counts[i])
                counts[i] -= k
                left -= k
                if (counts[i] <= 0) clear(i)
            }
        }
        return true
    }

    @Synchronized
    fun takeOne(i: Int) {
        if (empty(i)) return
        counts[i] -= 1
        if (counts[i] <= 0) clear(i)
    }
}

/** The backpack: 9 quick slots (0..8) and 27 more (9..35), plus 4 armor places (helmet, chest, legs, boots). */
class Inventory {
    val slots = ItemSlots(36)
    val armor = ItemSlots(4)
    @Volatile var selected = 0
    /** Furnace fuel that is already lit and not yet used up (smelts left). */
    @Volatile var fuel = 0

    fun held(): Int {
        val s = selected
        return if (slots.empty(s)) 0 else slots.ids[s]
    }

    /** Defense points of everything that is worn. */
    fun defense(): Int {
        var d = 0
        for (i in 0 until 4) {
            if (!armor.empty(i)) d += Items.defense(armor.ids[i])
        }
        return d
    }

    /** How much the worn armor lessens being pushed back by a hit (0 = not at all, at most 0.6). */
    fun kbResist(): Float {
        var k = 0f
        for (i in 0 until 4) {
            if (!armor.empty(i)) k += Items.kbResist(armor.ids[i])
        }
        return if (k > 0.6f) 0.6f else k
    }

    fun copyFrom(o: Inventory) {
        slots.copyFrom(o.slots)
        armor.copyFrom(o.armor)
        selected = o.selected
        fuel = o.fuel
    }

    /** What a new world starts with. */
    fun starterKit() {
        slots.clearAll()
        armor.clearAll()
        slots.add(Items.TOOL_BASE + 0, 1, 0)
        slots.add(Items.TOOL_BASE + 1, 1, 0)
        slots.add(Items.TOOL_BASE + 3, 1, 0)
        slots.add(Blk.CRAFTING_TABLE, 1, 0)
        slots.add(Blk.TORCH, 8, 0)
        slots.add(Items.COOKED_MEAT, 6, 0)
        selected = 0
        fuel = 0
    }
}
