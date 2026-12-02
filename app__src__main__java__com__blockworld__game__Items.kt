package com.blockworld.game

/**
 * Everything that can sit in a slot. Ids 1..99 are blocks (the same number as in Blk),
 * ids from 100 up are items: materials, food, tools, weapons and armor.
 *
 * v0.9: the old tools and armor keep their ids (saved worlds stay valid). Everything new is described by a
 * small table (class Gear) that is filled in buildGear(), so adding one more item is one line there.
 * Item pictures live in their own half of atlas.png: the picture of item N is tile N - 100.
 */
object Items {
    const val STICK = 100
    const val COAL = 101
    const val IRON_INGOT = 102
    const val GOLD_INGOT = 103
    const val DIAMOND = 104
    const val EMERALD = 105
    const val RAW_MEAT = 106
    const val COOKED_MEAT = 107
    const val HIDE = 108
    const val BONE = 109
    const val TOOTH = 110
    const val CLAW = 111
    const val APPLE = 112
    const val ARROW = 113
    const val BOW = 114
    const val TOOTH_SWORD = 115
    const val CLAW_DAGGER = 116
    const val IRON_RING = 117
    const val FROST_SHARD = 118
    const val OBSIDIAN_SHARD = 119

    /** 120 + tier * 4 + kind. Tiers: wood, stone, iron, gold, diamond. Kinds: pickaxe, axe, shovel, sword. */
    const val TOOL_BASE = 120

    /** 140 + material * 4 + piece. Materials: leather, iron, gold, diamond, scale. Pieces: helmet, chest, legs, boots. */
    const val ARMOR_BASE = 140
    const val ARMOR_LAST = 159

    /** Spears 160..164, hammers 165..169, battle axes 170..174 (5 tiers each). */
    const val SPEAR_BASE = 160
    const val HAMMER_BASE = 165
    const val BATTLE_AXE_BASE = 170
    const val CROSSBOW = 175
    const val SHIELD = 176
    const val GOLD_APPLE = 177
    const val FEATHER = 178
    const val SCALE = 179

    // ---- v0.9 ----
    const val AMBER_SHARD = 180
    const val IRON_ARROW = 181
    const val DIAMOND_ARROW = 182
    const val LONGBOW = 183
    const val BONE_BOW = 184
    const val HEAVY_CROSSBOW = 185
    const val SHEARS = 186
    const val BONE_SWORD = 187
    const val BONE_CLUB = 188
    const val TOOTH_AXE = 189
    const val CLAW_SICKLE = 190
    const val AMBER_SWORD = 191
    const val FROST_BLADE = 192
    const val TRIDENT = 193
    const val SHIELD_IRON = 194
    const val SHIELD_SCALE = 195
    const val SHIELD_DIAMOND = 196
    const val SHIELD_OBSIDIAN = 197

    /** 198 + family * 2 + (tier - 5): obsidian and emerald versions of the first 7 families. */
    const val HIGH_BASE = 198

    /** 212 + (family - 7) * 7 + tier: the 6 new weapon families with 7 tiers each. */
    const val FAM_BASE = 212

    /** 254 + set * 4 + piece. Sets: chain, bone, amber, frost, obsidian, emerald. */
    const val ARMOR2_BASE = 254
    const val LAST = 277

    const val PICKAXE = 0
    const val AXE = 1
    const val SHOVEL = 2
    const val SWORD = 3

    // kinds of table entries
    const val G_MELEE = 1
    const val G_TOOL = 2
    const val G_ARMOR = 3
    const val G_SHIELD = 4
    const val G_RANGED = 5
    const val G_SHEARS = 6

    /** One entry of the table of new gear. Not every field means something for every kind. */
    class Gear(
        val name: String,
        val cls: Int,
        val dmg: Float = 0f,
        val reach: Double = 3.8,
        val cd: Float = 0.3f,
        val kb: Float = 1f,
        val dur: Int = 0,
        val crit: Float = 1.5f,
        val kind: Int = -1,
        val tier: Int = 0,
        val piece: Int = 0,
        val pts: Int = 0,
        val kbRes: Float = 0f,
        val pass: Float = 1f,
        val range: Double = 50.0,
        val cross: Boolean = false
    )

    private val TIER_NAMES_F = arrayOf("خشبية", "حجرية", "حديدية", "ذهبية", "ألماسية", "سبجية", "زمردية")
    private val TIER_NAMES_M = arrayOf("خشبي", "حجري", "حديدي", "ذهبي", "ألماسي", "سبجي", "زمردي")
    private val KIND_NAMES = arrayOf("معول", "فأس", "مجرفة", "سيف")
    private val KIND_FEM = booleanArrayOf(false, false, true, false)
    private val MAT_NAMES_F = arrayOf("جلدية", "حديدية", "ذهبية", "ألماسية", "قشرية")
    private val MAT_NAMES_M = arrayOf("جلدي", "حديدي", "ذهبي", "ألماسي", "قشري")
    private val PIECE_NAMES = arrayOf("خوذة", "صدرية", "سروال", "حذاء")
    private val PIECE_FEM = booleanArrayOf(true, true, false, false)

    private val HARVEST = intArrayOf(1, 2, 3, 1, 4, 4, 4)
    private val POWER = floatArrayOf(2f, 3f, 4.5f, 6f, 8f, 9.5f, 11f)
    private val TOOL_DUR = intArrayOf(60, 130, 250, 32, 800, 1500, 560)
    private val ARMOR_DUR = intArrayOf(80, 170, 77, 340, 260)
    private val SPEAR_DMG = floatArrayOf(4f, 5f, 6.5f, 4.5f, 8f, 9.5f, 9f)
    private val HAMMER_DMG = floatArrayOf(8f, 10f, 12f, 9f, 15f, 17f, 15.5f)
    private val BATTLE_DMG = floatArrayOf(6f, 7.5f, 9f, 6.5f, 11f, 12.5f, 11.5f)
    private val SWORD_DMG = floatArrayOf(5f, 6f, 7f, 5f, 8f, 9.5f, 8.5f)
    private val AXE_DMG = floatArrayOf(4f, 5f, 6f, 4f, 7f, 8.5f, 7.5f)
    private val PICK_DMG = floatArrayOf(3f, 4f, 5f, 3f, 6f, 7f, 6.5f)
    private val SHOVEL_DMG = floatArrayOf(2.5f, 3.5f, 4.5f, 2.5f, 5.5f, 6.5f, 6f)

    /** Defense points per material and piece. A full diamond set has 20 points. */
    private val ARMOR_PTS = arrayOf(
        intArrayOf(1, 3, 2, 1),
        intArrayOf(2, 6, 5, 2),
        intArrayOf(2, 5, 3, 1),
        intArrayOf(3, 8, 6, 3),
        intArrayOf(3, 7, 5, 2)
    )

    /** Push-back resistance of one piece of the old sets (leather, iron, gold, diamond, scale). */
    private val ARMOR_KB = floatArrayOf(0f, 0.03f, 0f, 0.05f, 0.03f)

    // ---- the families of weapons and tools (index = family) ----
    // 0 pickaxe, 1 axe, 2 shovel, 3 sword, 4 spear, 5 hammer, 6 battle axe, 7 dagger, 8 rapier, 9 scimitar, 10 mace, 11 halberd, 12 greatsword
    private val FAM_NAMES = arrayOf(
        "معول", "فأس", "مجرفة", "سيف", "رمح", "مطرقة", "فأس حرب",
        "خنجر", "سيف رفيع", "سيف معقوف", "دبوس", "هالبرد", "سيف عظيم"
    )
    private val FAM_FEM = booleanArrayOf(false, false, true, false, false, true, false, false, false, false, false, false, false)
    private val FAM_MUL = floatArrayOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0.75f, 0.9f, 1.15f, 1.5f, 1.4f, 1.75f)
    private val FAM_REACH = doubleArrayOf(3.8, 3.8, 3.8, 3.8, 5.4, 3.7, 4.1, 3.4, 4.4, 3.9, 3.7, 5.0, 4.2)
    private val FAM_CD = floatArrayOf(0.4f, 0.55f, 0.4f, 0.3f, 0.45f, 0.95f, 0.7f, 0.17f, 0.22f, 0.34f, 0.65f, 0.8f, 0.9f)
    private val FAM_KB = floatArrayOf(1f, 1f, 1f, 1f, 0.8f, 2.4f, 1.4f, 0.5f, 0.6f, 1f, 1.9f, 1.3f, 1.6f)
    private val FAM_DUR = floatArrayOf(1f, 1f, 1f, 1f, 1f, 1.3f, 1.1f, 0.8f, 0.75f, 1f, 1.2f, 1.1f, 1.15f)
    private val FAM_CRIT = floatArrayOf(1.5f, 1.5f, 1.5f, 1.5f, 1.5f, 1.5f, 1.5f, 2f, 1.7f, 1.5f, 1.5f, 1.5f, 1.5f)

    // ---- the new armor sets (chain, bone, amber, frost, obsidian, emerald) ----
    private val SET2_NAMES_F = arrayOf("حلقية", "عظمية", "كهرمانية", "جليدية", "سبجية", "زمردية")
    private val SET2_NAMES_M = arrayOf("حلقي", "عظمي", "كهرماني", "جليدي", "سبجي", "زمردي")
    private val SET2_PTS = arrayOf(
        intArrayOf(2, 5, 4, 1),
        intArrayOf(2, 6, 4, 2),
        intArrayOf(3, 7, 4, 2),
        intArrayOf(2, 5, 4, 2),
        intArrayOf(4, 8, 6, 3),
        intArrayOf(3, 8, 5, 3)
    )
    private val SET2_DUR = intArrayOf(150, 200, 290, 220, 700, 300)
    private val SET2_KB = floatArrayOf(0.02f, 0.02f, 0.03f, 0.02f, 0.08f, 0.03f)

    /** Armor sets in the order of the creative picker: leather, chain, bone, iron, gold, amber, frost, scale, diamond, emerald, obsidian. */
    private val SET_BASE = intArrayOf(
        ARMOR_BASE, ARMOR2_BASE, ARMOR2_BASE + 4, ARMOR_BASE + 4, ARMOR_BASE + 8, ARMOR2_BASE + 8,
        ARMOR2_BASE + 12, ARMOR_BASE + 16, ARMOR_BASE + 12, ARMOR2_BASE + 20, ARMOR2_BASE + 16
    )
    const val ARMOR_SETS = 11

    private val SHEAR_BLOCKS = intArrayOf(
        Blk.LEAVES, Blk.SPRUCE, Blk.JUNGLELEAVES, Blk.TALLGRASS, Blk.FERN, Blk.DRYGRASS,
        Blk.WOOL_WHITE, Blk.WOOL_RED, Blk.WOOL_BLUE, Blk.WOOL_YELLOW, Blk.WOOL_GREEN, Blk.WOOL_BLACK
    )

    private val GEAR = HashMap<Int, Gear>()

    private val BASE_NAMES = HashMap<Int, String>()

    // ---- block hardness (number of hits with a bare hand) ----
    private val HARD = FloatArray(96)
    private val CLASS = IntArray(96)
    private val NEED = IntArray(96)

    private fun def(b: Int, hard: Float, cls: Int, need: Int) {
        HARD[b] = hard
        CLASS[b] = cls
        NEED[b] = need
    }

    init {
        BASE_NAMES[STICK] = "عصا"
        BASE_NAMES[COAL] = "فحم"
        BASE_NAMES[IRON_INGOT] = "سبيكة حديد"
        BASE_NAMES[GOLD_INGOT] = "سبيكة ذهب"
        BASE_NAMES[DIAMOND] = "ألماس"
        BASE_NAMES[EMERALD] = "زمرد"
        BASE_NAMES[RAW_MEAT] = "لحم نيء"
        BASE_NAMES[COOKED_MEAT] = "لحم مطبوخ"
        BASE_NAMES[HIDE] = "جلد"
        BASE_NAMES[BONE] = "عظمة"
        BASE_NAMES[TOOTH] = "سن ديناصور"
        BASE_NAMES[CLAW] = "مخلب"
        BASE_NAMES[APPLE] = "تفاحة"
        BASE_NAMES[ARROW] = "سهم"
        BASE_NAMES[BOW] = "قوس"
        BASE_NAMES[TOOTH_SWORD] = "سيف الأسنان"
        BASE_NAMES[CLAW_DAGGER] = "خنجر المخلب"
        BASE_NAMES[IRON_RING] = "حلقة حديد"
        BASE_NAMES[FROST_SHARD] = "شظية جليد"
        BASE_NAMES[OBSIDIAN_SHARD] = "شظية سبج"
        BASE_NAMES[CROSSBOW] = "قوس آلي"
        BASE_NAMES[SHIELD] = "ترس"
        BASE_NAMES[GOLD_APPLE] = "تفاحة ذهبية"
        BASE_NAMES[FEATHER] = "ريشة"
        BASE_NAMES[SCALE] = "قشرة ديناصور"
        BASE_NAMES[AMBER_SHARD] = "قطعة كهرمان"
        BASE_NAMES[IRON_ARROW] = "سهم حديدي"
        BASE_NAMES[DIAMOND_ARROW] = "سهم ألماسي"

        for (b in 1 until Blk.COUNT) def(b, 6f, -1, 0)
        for (b in intArrayOf(Blk.GRASS, Blk.DIRT, Blk.SAND, Blk.GRAVEL, Blk.SNOW, Blk.SNOWGRASS, Blk.CLAY, Blk.REDSAND, Blk.MUD)) def(b, 3f, 2, 0)
        for (b in intArrayOf(Blk.WOOD, Blk.JUNGLELOG)) def(b, 9f, 1, 0)
        for (b in intArrayOf(Blk.PLANKS, Blk.DARKPLANKS, Blk.CHEST)) def(b, 6f, 1, 0)
        def(Blk.CRAFTING_TABLE, 7f, 1, 0)
        def(Blk.CACTUS, 2f, -1, 0)
        for (b in intArrayOf(Blk.LEAVES, Blk.SPRUCE, Blk.JUNGLELEAVES)) def(b, 1.5f, -1, 0)
        for (b in intArrayOf(Blk.TALLGRASS, Blk.ROSE, Blk.DAISY, Blk.FERN, Blk.DRYGRASS, Blk.MUSHROOM, Blk.TORCH)) def(b, 1f, -1, 0)
        def(Blk.GLASS, 2f, -1, 0)
        def(Blk.ICE, 3f, 0, 0)
        for (b in intArrayOf(Blk.WOOL_WHITE, Blk.WOOL_RED, Blk.WOOL_BLUE, Blk.WOOL_YELLOW, Blk.WOOL_GREEN, Blk.WOOL_BLACK)) def(b, 3f, -1, 0)
        def(Blk.GLOW, 5f, -1, 0)
        def(Blk.AMBER, 5f, -1, 0)
        for (b in intArrayOf(Blk.STONE, Blk.COBBLE, Blk.MOSSCOBBLE, Blk.FOSSIL, Blk.MARBLE, Blk.STONEBRICKS, Blk.FURNACE)) def(b, 12f, 0, 1)
        for (b in intArrayOf(Blk.BASALT, Blk.BRICKS, Blk.SANDBRICK)) def(b, 14f, 0, 1)
        def(Blk.SANDSTONE, 8f, 0, 1)
        for (b in intArrayOf(Blk.TERRA_RED, Blk.TERRA_ORANGE, Blk.TERRA_YELLOW, Blk.TERRA_WHITE, Blk.TERRA_BROWN)) def(b, 9f, 0, 1)
        def(Blk.COAL, 14f, 0, 1)
        def(Blk.IRON, 18f, 0, 2)
        def(Blk.GOLD, 20f, 0, 3)
        def(Blk.REDSTONE, 20f, 0, 3)
        def(Blk.DIAMOND, 24f, 0, 3)
        def(Blk.EMERALD, 24f, 0, 3)
        def(Blk.OBSIDIAN, 90f, 0, 4)
        def(Blk.BEDROCK, -1f, -1, 0)
        def(Blk.IRON_BLOCK, 26f, 0, 2)
        def(Blk.GOLD_BLOCK, 24f, 0, 3)
        def(Blk.DIAMOND_BLOCK, 32f, 0, 3)
        def(Blk.COAL_BLOCK, 16f, 0, 1)
        def(Blk.LANTERN, 3f, -1, 0)

        buildGear()
    }

    // ---------- the table of new gear ----------

    private fun half(v: Float): Float = Math.round(v * 2f) / 2f

    private fun tierName(fam: Int, tier: Int): String =
        FAM_NAMES[fam] + " " + (if (FAM_FEM[fam]) TIER_NAMES_F[tier] else TIER_NAMES_M[tier])

    private fun baseDamage(fam: Int, tier: Int): Float = when (fam) {
        PICKAXE -> PICK_DMG[tier]
        AXE -> AXE_DMG[tier]
        SHOVEL -> SHOVEL_DMG[tier]
        SWORD -> SWORD_DMG[tier]
        4 -> SPEAR_DMG[tier]
        5 -> HAMMER_DMG[tier]
        6 -> BATTLE_DMG[tier]
        else -> half(SWORD_DMG[tier] * FAM_MUL[fam])
    }

    private fun buildGear() {
        // obsidian and emerald tools / weapons of the first seven families
        for (fam in 0..6) {
            for (tier in 5..6) {
                val id = meleeId(fam, tier)
                val dur = (TOOL_DUR[tier] * FAM_DUR[fam]).toInt()
                if (fam <= 3) {
                    GEAR[id] = Gear(tierName(fam, tier), G_TOOL, baseDamage(fam, tier), FAM_REACH[fam], FAM_CD[fam], FAM_KB[fam], dur, 1.5f, fam, tier)
                } else {
                    GEAR[id] = Gear(tierName(fam, tier), G_MELEE, baseDamage(fam, tier), FAM_REACH[fam], FAM_CD[fam], FAM_KB[fam], dur, FAM_CRIT[fam], -1, tier)
                }
            }
        }
        // the six new families, 7 tiers each
        for (fam in 7..12) {
            for (tier in 0..6) {
                val id = meleeId(fam, tier)
                val dur = (TOOL_DUR[tier] * FAM_DUR[fam]).toInt()
                GEAR[id] = Gear(tierName(fam, tier), G_MELEE, baseDamage(fam, tier), FAM_REACH[fam], FAM_CD[fam], FAM_KB[fam], dur, FAM_CRIT[fam], -1, tier)
            }
        }
        // special weapons of the dinosaur world
        GEAR[BONE_SWORD] = Gear("سيف العظم", G_MELEE, 6.5f, 3.9, 0.3f, 1f, 220)
        GEAR[BONE_CLUB] = Gear("هراوة العظم", G_MELEE, 9f, 3.7, 0.8f, 2f, 260)
        GEAR[TOOTH_AXE] = Gear("فأس الأسنان", G_MELEE, 10f, 3.9, 0.6f, 1.2f, 480)
        GEAR[CLAW_SICKLE] = Gear("منجل المخالب", G_MELEE, 7f, 3.8, 0.22f, 0.6f, 340, 2f)
        GEAR[AMBER_SWORD] = Gear("سيف الكهرمان", G_MELEE, 9.5f, 4.0, 0.3f, 1f, 700)
        GEAR[FROST_BLADE] = Gear("نصل الجليد", G_MELEE, 10.5f, 4.0, 0.32f, 1.3f, 600)
        GEAR[TRIDENT] = Gear("رمح ثلاثي", G_MELEE, 11f, 5.6, 0.55f, 0.9f, 900)
        // bows: dmg is the damage of one arrow, cd the time between shots
        GEAR[LONGBOW] = Gear("قوس طويل", G_RANGED, 11f, 3.8, 0.75f, 1f, 420, 1.5f, -1, 0, 0, 0, 0f, 1f, 70.0, false)
        GEAR[BONE_BOW] = Gear("قوس العظم", G_RANGED, 9.5f, 3.8, 0.4f, 1f, 300, 1.5f, -1, 0, 0, 0, 0f, 1f, 50.0, false)
        GEAR[HEAVY_CROSSBOW] = Gear("قوس آلي ثقيل", G_RANGED, 20f, 3.8, 1.6f, 1f, 640, 1.5f, -1, 0, 0, 0, 0f, 1f, 70.0, true)
        GEAR[SHEARS] = Gear("مقص", G_SHEARS, 1f, 3.8, 0.3f, 1f, 238)
        // shields: pass is the share of the damage that still gets through
        GEAR[SHIELD_IRON] = Gear("ترس حديدي", G_SHIELD, 0f, 3.8, 0.3f, 1f, 640, 1.5f, -1, 0, 0, 0, 0f, 0.28f)
        GEAR[SHIELD_SCALE] = Gear("ترس القشور", G_SHIELD, 0f, 3.8, 0.3f, 1f, 560, 1.5f, -1, 0, 0, 0, 0f, 0.25f)
        GEAR[SHIELD_DIAMOND] = Gear("ترس ألماسي", G_SHIELD, 0f, 3.8, 0.3f, 1f, 1000, 1.5f, -1, 0, 0, 0, 0f, 0.2f)
        GEAR[SHIELD_OBSIDIAN] = Gear("ترس السبج", G_SHIELD, 0f, 3.8, 0.3f, 1f, 1600, 1.5f, -1, 0, 0, 0, 0f, 0.15f)
        // the six new armor sets
        for (s in 0 until 6) {
            for (p in 0 until 4) {
                val nm = PIECE_NAMES[p] + " " + (if (PIECE_FEM[p]) SET2_NAMES_F[s] else SET2_NAMES_M[s])
                GEAR[ARMOR2_BASE + s * 4 + p] = Gear(nm, G_ARMOR, 0f, 3.8, 0.3f, 1f, SET2_DUR[s], 1.5f, -1, 0, p, SET2_PTS[s][p], SET2_KB[s])
            }
        }
    }

    /**
     * Id of a weapon or tool. Families: 0 pickaxe, 1 axe, 2 shovel, 3 sword, 4 spear, 5 hammer, 6 battle axe,
     * 7 dagger, 8 rapier, 9 scimitar, 10 mace, 11 halberd, 12 greatsword. Tiers 0..6: wood, stone, iron, gold, diamond, obsidian, emerald.
     */
    fun meleeId(fam: Int, tier: Int): Int {
        if (fam >= 7) return FAM_BASE + (fam - 7) * 7 + tier
        if (tier >= 5) return HIGH_BASE + fam * 2 + (tier - 5)
        return when (fam) {
            4 -> SPEAR_BASE + tier
            5 -> HAMMER_BASE + tier
            6 -> BATTLE_AXE_BASE + tier
            else -> TOOL_BASE + tier * 4 + fam
        }
    }

    /** Id of one armor piece. Sets: 0 leather, 1 chain, 2 bone, 3 iron, 4 gold, 5 amber, 6 frost, 7 scale, 8 diamond, 9 emerald, 10 obsidian. */
    fun armorId(set: Int, piece: Int): Int = SET_BASE[set] + piece

    /** Everything that is not a block, in the order of the creative picker. */
    fun creativeItems(): IntArray {
        val out = ArrayList<Int>()
        val mats = intArrayOf(
            STICK, COAL, IRON_INGOT, GOLD_INGOT, DIAMOND, EMERALD, IRON_RING, FROST_SHARD, OBSIDIAN_SHARD, AMBER_SHARD,
            RAW_MEAT, COOKED_MEAT, APPLE, GOLD_APPLE, HIDE, BONE, TOOTH, CLAW, FEATHER, SCALE
        )
        for (i in mats) out.add(i)
        for (t in 0..6) {
            for (f in 0..3) out.add(meleeId(f, t))
        }
        out.add(SHEARS)
        for (f in 4..12) {
            for (t in 0..6) out.add(meleeId(f, t))
        }
        val special = intArrayOf(TOOTH_SWORD, CLAW_DAGGER, BONE_SWORD, BONE_CLUB, TOOTH_AXE, CLAW_SICKLE, AMBER_SWORD, FROST_BLADE, TRIDENT)
        for (i in special) out.add(i)
        val ranged = intArrayOf(BOW, LONGBOW, BONE_BOW, CROSSBOW, HEAVY_CROSSBOW, ARROW, IRON_ARROW, DIAMOND_ARROW)
        for (i in ranged) out.add(i)
        val shields = intArrayOf(SHIELD, SHIELD_IRON, SHIELD_SCALE, SHIELD_DIAMOND, SHIELD_OBSIDIAN)
        for (i in shields) out.add(i)
        for (s in 0 until ARMOR_SETS) {
            for (p in 0 until 4) out.add(armorId(s, p))
        }
        return out.toIntArray()
    }

    // ---------- classification ----------

    fun isBlock(id: Int): Boolean = id >= 1 && id < Blk.COUNT

    fun isTool(id: Int): Boolean {
        if (id >= TOOL_BASE && id < TOOL_BASE + 20) return true
        val g = GEAR[id]
        return g != null && g.cls == G_TOOL
    }

    fun isArmor(id: Int): Boolean {
        if (id >= ARMOR_BASE && id <= ARMOR_LAST) return true
        val g = GEAR[id]
        return g != null && g.cls == G_ARMOR
    }

    fun isSpear(id: Int): Boolean = id >= SPEAR_BASE && id < SPEAR_BASE + 5

    fun isHammer(id: Int): Boolean = id >= HAMMER_BASE && id < HAMMER_BASE + 5

    fun isBattleAxe(id: Int): Boolean = id >= BATTLE_AXE_BASE && id < BATTLE_AXE_BASE + 5

    fun isMelee(id: Int): Boolean {
        if (isTool(id) || isSpear(id) || isHammer(id) || isBattleAxe(id) || id == TOOTH_SWORD || id == CLAW_DAGGER) return true
        val g = GEAR[id]
        return g != null && g.cls == G_MELEE
    }

    fun isShield(id: Int): Boolean {
        if (id == SHIELD) return true
        val g = GEAR[id]
        return g != null && g.cls == G_SHIELD
    }

    fun isRanged(id: Int): Boolean {
        if (id == BOW || id == CROSSBOW) return true
        val g = GEAR[id]
        return g != null && g.cls == G_RANGED
    }

    fun isCrossbow(id: Int): Boolean {
        if (id == CROSSBOW) return true
        val g = GEAR[id]
        return g != null && g.cross
    }

    fun toolKind(id: Int): Int {
        val g = GEAR[id]
        if (g != null) return if (g.cls == G_TOOL) g.kind else -1
        return if (isTool(id)) (id - TOOL_BASE) % 4 else -1
    }

    fun toolTier(id: Int): Int {
        val g = GEAR[id]
        if (g != null) return g.tier
        return if (isTool(id)) (id - TOOL_BASE) / 4 else 0
    }

    fun armorMat(id: Int): Int = (id - ARMOR_BASE) / 4

    fun armorPiece(id: Int): Int {
        val g = GEAR[id]
        if (g != null) return g.piece
        return (id - ARMOR_BASE) % 4
    }

    fun valid(id: Int): Boolean =
        isBlock(id) || (id in STICK..OBSIDIAN_SHARD) || isTool(id) || isArmor(id) || (id in SPEAR_BASE..LAST)

    fun hasDurability(id: Int): Boolean = maxDur(id) > 0

    fun maxStack(id: Int): Int = if (hasDurability(id)) 1 else 64

    fun maxDur(id: Int): Int {
        val g = GEAR[id]
        if (g != null) return g.dur
        if (isTool(id)) return TOOL_DUR[toolTier(id)]
        if (isArmor(id)) return ARMOR_DUR[armorMat(id)]
        if (isSpear(id)) return TOOL_DUR[id - SPEAR_BASE]
        if (isHammer(id)) return TOOL_DUR[id - HAMMER_BASE] * 13 / 10
        if (isBattleAxe(id)) return TOOL_DUR[id - BATTLE_AXE_BASE] * 11 / 10
        return when (id) {
            BOW -> 320
            CROSSBOW -> 480
            SHIELD -> 420
            TOOTH_SWORD -> 520
            CLAW_DAGGER -> 240
            else -> 0
        }
    }

    // ---------- names and pictures ----------

    fun name(id: Int): String {
        if (isBlock(id)) return Blk.name(id)
        val g = GEAR[id]
        if (g != null) return g.name
        if (isTool(id)) {
            val k = toolKind(id)
            val t = toolTier(id)
            return KIND_NAMES[k] + " " + (if (KIND_FEM[k]) TIER_NAMES_F[t] else TIER_NAMES_M[t])
        }
        if (isArmor(id)) {
            val m = armorMat(id)
            val p = armorPiece(id)
            return PIECE_NAMES[p] + " " + (if (PIECE_FEM[p]) MAT_NAMES_F[m] else MAT_NAMES_M[m])
        }
        if (isSpear(id)) return "رمح " + TIER_NAMES_M[id - SPEAR_BASE]
        if (isHammer(id)) return "مطرقة " + TIER_NAMES_F[id - HAMMER_BASE]
        if (isBattleAxe(id)) return "فأس حرب " + TIER_NAMES_M[id - BATTLE_AXE_BASE]
        return BASE_NAMES[id] ?: ""
    }

    /** Name with the numbers that matter: damage, defense, how much it heals. */
    fun describe(id: Int): String {
        var t = name(id)
        if (isMelee(id)) t += "  •  ضرر " + fmt(attack(id))
        if (isRanged(id)) t += "  •  ضرر " + fmt(shotDamage(id))
        if (isArmor(id)) t += "  •  دفاع " + defense(id)
        if (isShield(id)) t += "  •  يصدّ " + Math.round((1f - shieldPass(id)) * 100f) + "٪ من الضرر"
        if (id == SHEARS) t += "  •  يقصّ الأوراق والصوف بسرعة"
        if (id == IRON_ARROW) t += "  •  ضرر إضافي 3"
        if (id == DIAMOND_ARROW) t += "  •  ضرر إضافي 6"
        val h = foodHeal(id)
        if (h > 0f) t += "  •  يعالج " + fmt(h)
        return t
    }

    private fun fmt(f: Float): String = if (f == Math.floor(f.toDouble()).toFloat()) f.toInt().toString() else f.toString()

    /** Tile of the flat picture of an item in the item half of atlas.png (blocks use their own faces in the block atlas). */
    fun tile(id: Int): Int {
        if (id >= STICK && id <= LAST) return id - STICK
        return 0
    }

    // ---------- fighting ----------

    fun attack(id: Int): Float {
        val g = GEAR[id]
        if (g != null) return if (g.cls == G_MELEE || g.cls == G_TOOL || g.cls == G_SHEARS) g.dmg else 2f
        if (isTool(id)) {
            val t = toolTier(id)
            return when (toolKind(id)) {
                SWORD -> SWORD_DMG[t]
                AXE -> AXE_DMG[t]
                PICKAXE -> PICK_DMG[t]
                else -> SHOVEL_DMG[t]
            }
        }
        if (isSpear(id)) return SPEAR_DMG[id - SPEAR_BASE]
        if (isHammer(id)) return HAMMER_DMG[id - HAMMER_BASE]
        if (isBattleAxe(id)) return BATTLE_DMG[id - BATTLE_AXE_BASE]
        return when (id) {
            TOOTH_SWORD -> 9f
            CLAW_DAGGER -> 6f
            BOW -> 1.5f
            CROSSBOW -> 2f
            else -> 2f
        }
    }

    /** How far the player reaches with the item in the hand. */
    fun reach(id: Int): Double {
        val g = GEAR[id]
        if (g != null) return g.reach
        return when {
            isSpear(id) -> 5.4
            isHammer(id) -> 3.7
            isBattleAxe(id) -> 4.1
            id == CLAW_DAGGER -> 3.5
            else -> 3.8
        }
    }

    /** Seconds before the next swing may hit. Heavy weapons are slow. */
    fun cooldown(id: Int): Float {
        val g = GEAR[id]
        if (g != null) return g.cd
        if (isSpear(id)) return 0.45f
        if (isHammer(id)) return 0.95f
        if (isBattleAxe(id)) return 0.7f
        if (isTool(id)) {
            return when (toolKind(id)) {
                SWORD -> 0.3f
                AXE -> 0.55f
                else -> 0.4f
            }
        }
        return when (id) {
            CLAW_DAGGER -> 0.18f
            TOOTH_SWORD -> 0.35f
            else -> 0.25f
        }
    }

    /** Multiplier on the push a hit gives. */
    fun knockback(id: Int): Float {
        val g = GEAR[id]
        if (g != null) return g.kb
        if (isHammer(id)) return 2.4f
        if (isBattleAxe(id)) return 1.4f
        if (isSpear(id)) return 0.8f
        if (id == CLAW_DAGGER) return 0.5f
        return 1f
    }

    /** Multiplier on the damage of a falling (critical) hit. */
    fun critMul(id: Int): Float {
        val g = GEAR[id]
        if (g != null) return g.crit
        return 1.5f
    }

    // ---------- bows, arrows, shields ----------

    fun shotDamage(id: Int): Float {
        if (id == BOW) return 8f
        if (id == CROSSBOW) return 14f
        val g = GEAR[id]
        return if (g != null) g.dmg else 0f
    }

    fun shotCooldown(id: Int): Float {
        if (id == BOW) return 0.5f
        if (id == CROSSBOW) return 1.1f
        val g = GEAR[id]
        return if (g != null) g.cd else 0.5f
    }

    fun shotRange(id: Int): Double {
        val g = GEAR[id]
        return if (g != null && g.cls == G_RANGED) g.range else 50.0
    }

    /** Extra damage of the arrow that is used up. */
    fun arrowBonus(id: Int): Float = when (id) {
        IRON_ARROW -> 3f
        DIAMOND_ARROW -> 6f
        else -> 0f
    }

    /** Share of the damage that still gets through while the shield is held. */
    fun shieldPass(id: Int): Float {
        if (id == SHIELD) return 0.35f
        val g = GEAR[id]
        return if (g != null && g.cls == G_SHIELD) g.pass else 1f
    }

    // ---------- armor ----------

    fun defense(id: Int): Int {
        val g = GEAR[id]
        if (g != null) return if (g.cls == G_ARMOR) g.pts else 0
        return if (isArmor(id)) ARMOR_PTS[armorMat(id)][armorPiece(id)] else 0
    }

    /** How much a piece of armor lessens being pushed back (0.05 = 5 %). */
    fun kbResist(id: Int): Float {
        val g = GEAR[id]
        if (g != null) return if (g.cls == G_ARMOR) g.kbRes else 0f
        return if (isArmor(id)) ARMOR_KB[armorMat(id)] else 0f
    }

    // ---------- food and fuel ----------

    fun foodHeal(id: Int): Float = when (id) {
        RAW_MEAT -> 2f
        COOKED_MEAT -> 8f
        APPLE -> 4f
        GOLD_APPLE -> 12f
        else -> 0f
    }

    /** How many items a furnace can smelt with one of this fuel. */
    fun fuel(id: Int): Int = when (id) {
        COAL -> 8
        Blk.COAL_BLOCK -> 80
        Blk.WOOD, Blk.JUNGLELOG -> 2
        Blk.PLANKS, Blk.DARKPLANKS -> 1
        else -> 0
    }

    /** What a furnace makes of an item, or 0. */
    fun smelt(id: Int): Int = when (id) {
        Blk.IRON -> IRON_INGOT
        Blk.GOLD -> GOLD_INGOT
        Blk.SAND -> Blk.GLASS
        Blk.COBBLE -> Blk.STONE
        Blk.CLAY -> Blk.BRICKS
        Blk.REDSAND -> Blk.TERRA_RED
        RAW_MEAT -> COOKED_MEAT
        Blk.WOOD -> COAL
        Blk.JUNGLELOG -> COAL
        else -> 0
    }

    // ---------- breaking blocks ----------

    /** Hits needed with a bare hand; negative: cannot be broken. */
    fun hardness(b: Int): Float = if (b >= 1 && b < Blk.COUNT) HARD[b] else 6f

    /** How much one hit counts with the item in the hand. */
    fun breakPower(held: Int, b: Int): Float {
        if (held == SHEARS) return if (isShearBlock(b)) 6f else 1f
        if (!isTool(held)) return 1f
        val k = toolKind(held)
        if (k != SWORD && k == CLASS[b]) return POWER[toolTier(held)]
        if (k == SWORD && b in intArrayOf(Blk.LEAVES, Blk.SPRUCE, Blk.JUNGLELEAVES, Blk.TALLGRASS, Blk.FERN, Blk.DRYGRASS)) return 3f
        return 1f
    }

    private fun isShearBlock(b: Int): Boolean {
        for (x in SHEAR_BLOCKS) {
            if (x == b) return true
        }
        return false
    }

    /** True when the block gives its drop with this item in the hand. */
    fun canHarvest(held: Int, b: Int): Boolean {
        val need = NEED[b]
        if (need == 0) return true
        if (CLASS[b] == PICKAXE && toolKind(held) == PICKAXE) return HARVEST[toolTier(held)] >= need
        return false
    }

    fun dropId(b: Int, ok: Boolean, r: Float, held: Int = 0): Int {
        if (!ok) return 0
        // shears keep leaves, grass and ferns as they are
        if (held == SHEARS && (b == Blk.LEAVES || b == Blk.SPRUCE || b == Blk.JUNGLELEAVES || b == Blk.TALLGRASS || b == Blk.FERN || b == Blk.DRYGRASS)) return b
        return when (b) {
            Blk.GRASS -> Blk.DIRT
            Blk.SNOWGRASS -> Blk.DIRT
            Blk.STONE -> Blk.COBBLE
            Blk.COAL -> COAL
            Blk.DIAMOND -> DIAMOND
            Blk.EMERALD -> EMERALD
            Blk.FOSSIL -> BONE
            Blk.GLASS -> 0
            Blk.ICE -> FROST_SHARD
            Blk.TALLGRASS -> 0
            Blk.FERN -> 0
            Blk.DRYGRASS -> 0
            Blk.LEAVES -> if (r < 0.08f) APPLE else if (r < 0.25f) STICK else 0
            Blk.JUNGLELEAVES -> if (r < 0.2f) STICK else 0
            Blk.SPRUCE -> if (r < 0.2f) STICK else 0
            else -> b
        }
    }

    /** Kind of sound a block makes: 0 stone, 1 wood, 2 earth, 3 sand, 4 leaves and plants, 5 glass, 6 soft, 7 metal. */
    fun material(b: Int): Int = when (b) {
        Blk.WOOD, Blk.JUNGLELOG, Blk.PLANKS, Blk.DARKPLANKS, Blk.CRAFTING_TABLE, Blk.CHEST -> 1
        Blk.GRASS, Blk.DIRT, Blk.CLAY, Blk.MUD, Blk.SNOWGRASS -> 2
        Blk.SAND, Blk.REDSAND, Blk.GRAVEL -> 3
        Blk.LEAVES, Blk.SPRUCE, Blk.JUNGLELEAVES, Blk.TALLGRASS, Blk.ROSE, Blk.DAISY, Blk.FERN, Blk.DRYGRASS, Blk.MUSHROOM, Blk.TORCH, Blk.CACTUS -> 4
        Blk.GLASS, Blk.ICE, Blk.LANTERN -> 5
        Blk.WOOL_WHITE, Blk.WOOL_RED, Blk.WOOL_BLUE, Blk.WOOL_YELLOW, Blk.WOOL_GREEN, Blk.WOOL_BLACK, Blk.SNOW -> 6
        Blk.IRON_BLOCK, Blk.GOLD_BLOCK, Blk.DIAMOND_BLOCK, Blk.FURNACE -> 7
        else -> 0
    }

    fun dropCount(b: Int, r: Float): Int = when (b) {
        Blk.FOSSIL -> 1 + (r * 3f).toInt()
        Blk.COAL -> 1 + (r * 2f).toInt()
        Blk.ICE -> 1 + (r * 2f).toInt()
        else -> 1
    }
}
