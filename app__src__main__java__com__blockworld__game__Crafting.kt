package com.blockworld.game

/** One recipe. A shaped recipe is a w x h picture of item ids (0 = empty place); a shapeless one only lists what is needed. */
class Recipe(
    val w: Int,
    val h: Int,
    val pattern: IntArray,
    val shapeless: Boolean,
    val result: Int,
    val count: Int
)

object Crafting {
    val recipes = ArrayList<Recipe>()

    /** The shapes of the weapon families (index = family, see Items.meleeId). M = material, S = stick, R = iron ring. */
    private val FAM_PATTERN = arrayOf(
        arrayOf("MMM", " S ", " S "),
        arrayOf("MM", "MS", " S"),
        arrayOf("M", "S", "S"),
        arrayOf("M", "M", "S"),
        arrayOf("  M", " S ", "S  "),
        arrayOf("MMM", "MMM", " S "),
        arrayOf("MM ", "MSM", " S "),
        arrayOf("M", "S"),
        arrayOf("M", "R", "S"),
        arrayOf("MM", "M ", "S "),
        arrayOf("MMM", "MSM", " S "),
        arrayOf("RMM", " S ", " S "),
        arrayOf("MM", "MM", "RS")
    )

    /** Logs, planks and cobblestones of different kinds count as one kind. */
    fun norm(id: Int): Int = when (id) {
        Blk.JUNGLELOG -> Blk.WOOD
        Blk.DARKPLANKS -> Blk.PLANKS
        Blk.MOSSCOBBLE -> Blk.COBBLE
        else -> id
    }

    private fun shaped(result: Int, n: Int, rows: Array<String>, keys: String) {
        val map = HashMap<Char, Int>()
        for (part in keys.split(",")) {
            val kv = part.split(":")
            map[kv[0][0]] = kv[1].trim().toInt()
        }
        val h = rows.size
        var w = 0
        for (r in rows) {
            if (r.length > w) w = r.length
        }
        val pat = IntArray(w * h)
        for (y in 0 until h) {
            for (x in 0 until w) {
                val ch = if (x < rows[y].length) rows[y][x] else ' '
                pat[y * w + x] = if (ch == ' ') 0 else (map[ch] ?: 0)
            }
        }
        recipes.add(Recipe(w, h, pat, false, result, n))
    }

    private fun shapeless(result: Int, n: Int, vararg ids: Int) {
        recipes.add(Recipe(ids.size, 1, ids.copyOf(), true, result, n))
    }

    init {
        val p = Blk.PLANKS
        val s = Items.STICK
        val c = Blk.COBBLE
        shapeless(Blk.PLANKS, 4, Blk.WOOD)
        shaped(Items.STICK, 4, arrayOf("P", "P"), "P:$p")
        shaped(Blk.CRAFTING_TABLE, 1, arrayOf("PP", "PP"), "P:$p")
        shaped(Blk.CHEST, 1, arrayOf("PPP", "P P", "PPP"), "P:$p")
        shaped(Blk.FURNACE, 1, arrayOf("CCC", "C C", "CCC"), "C:$c")
        shaped(Blk.TORCH, 4, arrayOf("C", "S"), "C:${Items.COAL},S:$s")

        val mats = intArrayOf(p, c, Items.IRON_INGOT, Items.GOLD_INGOT, Items.DIAMOND)
        for (t in 0 until 5) {
            val keys = "M:${mats[t]},S:$s"
            shaped(Items.TOOL_BASE + t * 4 + 0, 1, arrayOf("MMM", " S ", " S "), keys)
            shaped(Items.TOOL_BASE + t * 4 + 1, 1, arrayOf("MM", "MS", " S"), keys)
            shaped(Items.TOOL_BASE + t * 4 + 2, 1, arrayOf("M", "S", "S"), keys)
            shaped(Items.TOOL_BASE + t * 4 + 3, 1, arrayOf("M", "M", "S"), keys)
        }

        val armorMats = intArrayOf(Items.HIDE, Items.IRON_INGOT, Items.GOLD_INGOT, Items.DIAMOND, Items.SCALE)
        for (m in 0 until 5) {
            val keys = "M:${armorMats[m]}"
            shaped(Items.ARMOR_BASE + m * 4 + 0, 1, arrayOf("MMM", "M M"), keys)
            shaped(Items.ARMOR_BASE + m * 4 + 1, 1, arrayOf("M M", "MMM", "MMM"), keys)
            shaped(Items.ARMOR_BASE + m * 4 + 2, 1, arrayOf("MMM", "M M", "M M"), keys)
            shaped(Items.ARMOR_BASE + m * 4 + 3, 1, arrayOf("M M", "M M"), keys)
        }

        shaped(Items.BOW, 1, arrayOf(" SH", "S H", " SH"), "S:$s,H:${Items.HIDE}")
        shaped(Items.ARROW, 4, arrayOf("B", "S"), "B:${Items.BONE},S:$s")
        shaped(Items.TOOTH_SWORD, 1, arrayOf("T", "T", "S"), "T:${Items.TOOTH},S:$s")
        shaped(Items.CLAW_DAGGER, 1, arrayOf("C", "S"), "C:${Items.CLAW},S:$s")

        shaped(Blk.STONEBRICKS, 4, arrayOf("SS", "SS"), "S:${Blk.STONE}")
        shaped(Blk.SANDSTONE, 1, arrayOf("SS", "SS"), "S:${Blk.SAND}")
        shaped(Blk.BRICKS, 1, arrayOf("CC", "CC"), "C:${Blk.CLAY}")
        shaped(Blk.GLOW, 1, arrayOf("AA", "AA"), "A:${Blk.AMBER}")
        shaped(Blk.SANDBRICK, 4, arrayOf("SS", "SS"), "S:${Blk.SANDSTONE}")
        shaped(Blk.MARBLE, 2, arrayOf("SC", "CS"), "S:${Blk.STONE},C:${Items.COAL}")
        shaped(Blk.DARKPLANKS, 4, arrayOf("PC"), "P:$p,C:${Items.COAL}")

        // more weapons
        for (t in 0 until 5) {
            val keys = "M:${mats[t]},S:$s"
            shaped(Items.SPEAR_BASE + t, 1, arrayOf("  M", " S ", "S  "), keys)
            shaped(Items.HAMMER_BASE + t, 1, arrayOf("MMM", "MMM", " S "), keys)
            shaped(Items.BATTLE_AXE_BASE + t, 1, arrayOf("MM ", "MSM", " S "), keys)
        }
        shaped(Items.CROSSBOW, 1, arrayOf("SIS", "HSH", " S "), "S:$s,I:${Items.IRON_INGOT},H:${Items.HIDE}")
        shaped(Items.SHIELD, 1, arrayOf("PIP", "PPP", " P "), "P:$p,I:${Items.IRON_INGOT}")
        shaped(Items.GOLD_APPLE, 1, arrayOf("GGG", "GAG", "GGG"), "G:${Items.GOLD_INGOT},A:${Items.APPLE}")
        shaped(Items.ARROW, 6, arrayOf("B", "S", "F"), "B:${Items.BONE},S:$s,F:${Items.FEATHER}")

        // storage blocks and back
        shaped(Blk.IRON_BLOCK, 1, arrayOf("III", "III", "III"), "I:${Items.IRON_INGOT}")
        shaped(Blk.GOLD_BLOCK, 1, arrayOf("III", "III", "III"), "I:${Items.GOLD_INGOT}")
        shaped(Blk.DIAMOND_BLOCK, 1, arrayOf("III", "III", "III"), "I:${Items.DIAMOND}")
        shaped(Blk.COAL_BLOCK, 1, arrayOf("III", "III", "III"), "I:${Items.COAL}")
        shapeless(Items.IRON_INGOT, 9, Blk.IRON_BLOCK)
        shapeless(Items.GOLD_INGOT, 9, Blk.GOLD_BLOCK)
        shapeless(Items.DIAMOND, 9, Blk.DIAMOND_BLOCK)
        shapeless(Items.COAL, 9, Blk.COAL_BLOCK)
        shaped(Blk.LANTERN, 1, arrayOf(" G ", "GTG", " G "), "G:${Blk.GLASS},T:${Blk.TORCH}")

        addNewRecipes(p, c, s)
    }

    /** v0.9: new materials, tiers, weapon families, bows, shields, shears and armor sets. */
    private fun addNewRecipes(p: Int, c: Int, s: Int) {
        val iron = Items.IRON_INGOT
        val ring = Items.IRON_RING
        shaped(Items.IRON_RING, 6, arrayOf(" I ", "I I", " I "), "I:$iron")
        shapeless(Items.OBSIDIAN_SHARD, 4, Blk.OBSIDIAN)
        shapeless(Items.AMBER_SHARD, 4, Blk.AMBER)

        val mats7 = intArrayOf(p, c, iron, Items.GOLD_INGOT, Items.DIAMOND, Items.OBSIDIAN_SHARD, Items.EMERALD)
        // obsidian and emerald versions of the first seven families
        for (t in 5..6) {
            val keys = "M:${mats7[t]},S:$s"
            for (fam in 0..6) shaped(Items.meleeId(fam, t), 1, FAM_PATTERN[fam], keys)
        }
        // dagger, rapier, scimitar, mace, halberd, greatsword in all seven tiers
        for (t in 0..6) {
            val keys = "M:${mats7[t]},S:$s,R:$ring"
            for (fam in 7..12) shaped(Items.meleeId(fam, t), 1, FAM_PATTERN[fam], keys)
        }

        shaped(Items.SHEARS, 1, arrayOf(" I", "I "), "I:$iron")

        // weapons of the dinosaur world
        shaped(Items.BONE_SWORD, 1, arrayOf("B", "B", "S"), "B:${Items.BONE},S:$s")
        shaped(Items.BONE_CLUB, 1, arrayOf("BB", "BB", " S"), "B:${Items.BONE},S:$s")
        shaped(Items.TOOTH_AXE, 1, arrayOf("TT", "TS", " S"), "T:${Items.TOOTH},S:$s")
        shaped(Items.CLAW_SICKLE, 1, arrayOf("CC", " S", " S"), "C:${Items.CLAW},S:$s")
        shaped(Items.AMBER_SWORD, 1, arrayOf("A", "A", "S"), "A:${Items.AMBER_SHARD},S:$s")
        shaped(Items.FROST_BLADE, 1, arrayOf("F", "F", "S"), "F:${Items.FROST_SHARD},S:$s")
        shaped(Items.TRIDENT, 1, arrayOf("D D", "DSD", " S "), "D:${Items.DIAMOND},S:$s")

        // bows, arrows, crossbow
        shaped(Items.LONGBOW, 1, arrayOf(" SH", "SIH", " SH"), "S:$s,H:${Items.HIDE},I:$iron")
        shaped(Items.BONE_BOW, 1, arrayOf(" BH", "B H", " BH"), "B:${Items.BONE},H:${Items.HIDE}")
        shaped(Items.HEAVY_CROSSBOW, 1, arrayOf("SIS", "HRH", " I "), "S:$s,I:$iron,H:${Items.HIDE},R:$ring")
        shaped(Items.IRON_ARROW, 6, arrayOf("I", "S", "F"), "I:$iron,S:$s,F:${Items.FEATHER}")
        shaped(Items.DIAMOND_ARROW, 6, arrayOf("D", "S", "F"), "D:${Items.DIAMOND},S:$s,F:${Items.FEATHER}")

        // shields
        shaped(Items.SHIELD_IRON, 1, arrayOf("III", "IPI", " I "), "I:$iron,P:$p")
        shaped(Items.SHIELD_SCALE, 1, arrayOf("SSS", "SPS", " S "), "S:${Items.SCALE},P:$p")
        shaped(Items.SHIELD_DIAMOND, 1, arrayOf("DDD", "DID", " D "), "D:${Items.DIAMOND},I:$iron")
        shaped(Items.SHIELD_OBSIDIAN, 1, arrayOf("OOO", "ODO", " O "), "O:${Items.OBSIDIAN_SHARD},D:${Items.DIAMOND}")

        // the six new armor sets: chain, bone, amber, frost, obsidian, emerald
        val mats = intArrayOf(ring, Items.BONE, Items.AMBER_SHARD, Items.FROST_SHARD, Items.OBSIDIAN_SHARD, Items.EMERALD)
        for (m in 0 until 6) {
            val keys = "M:${mats[m]}"
            val base = Items.ARMOR2_BASE + m * 4
            shaped(base + 0, 1, arrayOf("MMM", "M M"), keys)
            shaped(base + 1, 1, arrayOf("M M", "MMM", "MMM"), keys)
            shaped(base + 2, 1, arrayOf("MMM", "M M", "M M"), keys)
            shaped(base + 3, 1, arrayOf("M M", "M M"), keys)
        }
    }

    /**
     * Finds the recipe for what lies in a square grid of gw x gw places (ids, row by row).
     * Returns null when nothing fits.
     */
    fun match(grid: IntArray, gw: Int): Recipe? {
        var minX = gw
        var minY = gw
        var maxX = -1
        var maxY = -1
        for (y in 0 until gw) {
            for (x in 0 until gw) {
                if (grid[y * gw + x] != 0) {
                    if (x < minX) minX = x
                    if (y < minY) minY = y
                    if (x > maxX) maxX = x
                    if (y > maxY) maxY = y
                }
            }
        }
        if (maxX < 0) return null
        val bw = maxX - minX + 1
        val bh = maxY - minY + 1
        val flat = ArrayList<Int>()
        for (y in 0 until gw) {
            for (x in 0 until gw) {
                val v = grid[y * gw + x]
                if (v != 0) flat.add(norm(v))
            }
        }
        flat.sort()
        for (r in recipes) {
            if (r.shapeless) {
                if (r.pattern.size != flat.size) continue
                val want = ArrayList<Int>()
                for (v in r.pattern) want.add(norm(v))
                want.sort()
                if (want == flat) return r
                continue
            }
            if (r.w != bw || r.h != bh) continue
            var ok = true
            var okMirror = true
            for (y in 0 until bh) {
                for (x in 0 until bw) {
                    val g = norm(grid[(minY + y) * gw + minX + x])
                    if (g != norm(r.pattern[y * bw + x])) ok = false
                    if (g != norm(r.pattern[y * bw + (bw - 1 - x)])) okMirror = false
                }
            }
            if (ok || okMirror) return r
        }
        return null
    }
}
