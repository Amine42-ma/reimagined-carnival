package com.blockworld.game

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** One square place of an inventory screen. It only draws; the screen decides what a tap does. */
class SlotView(
    ctx: Context,
    val store: ItemSlots?,
    val index: Int,
    val role: Int,
    val sizePx: Int,
    private val inv: Inventory,
    private val hideCounts: Boolean
) : View(ctx) {
    companion object {
        const val NORMAL = 0
        const val ARMOR = 1
        const val RESULT = 2
        const val CURSOR = 3
    }

    private val d = ctx.resources.displayMetrics.density
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG)
    private val hint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val hints = arrayOf("خوذة", "صدرية", "سروال", "حذاء")

    init {
        line.style = Paint.Style.STROKE
        hint.color = Color.argb(90, 255, 255, 255)
        hint.textAlign = Paint.Align.CENTER
        hint.textSize = sizePx * 0.22f
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(sizePx, sizePx)
    }

    override fun onDraw(c: Canvas) {
        rect.set(d, d, sizePx - d, sizePx - d)
        bg.color = if (role == SlotView.RESULT) Color.argb(200, 56, 84, 40) else Color.argb(175, 16, 18, 24)
        c.drawRoundRect(rect, 5f * d, 5f * d, bg)
        val st = store
        if (st != null && !st.empty(index)) {
            SlotPaint.draw(c, d, st.ids[index], st.counts[index], st.durs[index], !hideCounts, 0f, 0f, sizePx.toFloat())
        } else if (role == SlotView.ARMOR && index in 0..3) {
            c.drawText(hints[index], sizePx / 2f, sizePx / 2f + hint.textSize * 0.35f, hint)
        }
        val sel = st != null && st === inv.slots && index == inv.selected
        line.color = if (sel) Color.WHITE else Color.argb(110, 255, 255, 255)
        line.strokeWidth = if (sel) 2.5f * d else 1f * d
        c.drawRoundRect(rect, 5f * d, 5f * d, line)
    }
}

/**
 * The full screens of the game: backpack with a 2 x 2 crafting grid, crafting table (3 x 3),
 * furnace, chest, and the block picker of the creative mode.
 * Tap a place to pick the stack up, tap another to put it down. A long tap takes half / puts one.
 */
class InventoryScreen(
    ctx: Context,
    private val gr: GameRenderer,
    private val kind: Int,
    private val bx: Int,
    private val by: Int,
    private val bz: Int,
    private val onClose: () -> Unit
) : FrameLayout(ctx) {
    companion object {
        const val INVENTORY = 0
        const val TABLE = 1
        const val FURNACE = 2
        const val CHEST = 3
        const val CREATIVE = 4
        private val fuelOrder = intArrayOf(Blk.PLANKS, Blk.DARKPLANKS, Blk.WOOD, Blk.JUNGLELOG, Items.COAL)
    }

    private val inv = gr.inv
    private val d = ctx.resources.displayMetrics.density
    private val cursor = ItemSlots(1)
    private val grid = ItemSlots(9)
    private val resStore = ItemSlots(1)
    private val gw = if (kind == TABLE) 3 else 2
    private val chest: ItemSlots? = if (kind == CHEST) gr.chestAt(bx, by, bz) else null
    private val views = ArrayList<SlotView>()
    private var furnaceBox: LinearLayout? = null
    private var fuelLabel: TextView? = null
    private var info: TextView? = null
    private var defText: TextView? = null
    private var slotPx = 0
    private var closed = false

    init {
        setBackgroundColor(Color.argb(150, 0, 0, 0))
        setOnClickListener { close() }
        build()
        if (kind == CHEST) gr.sfx.playChest()
    }

    private fun dp(v: Float): Int = (v * d).toInt()

    private fun label(text: String, sp: Float): TextView {
        val t = TextView(context)
        t.text = text
        t.setTextColor(Color.WHITE)
        t.textSize = sp
        t.setShadowLayer(3f, 1f, 1f, Color.BLACK)
        return t
    }

    private fun roundBg(color: Int, rDp: Float, stroke: Boolean): GradientDrawable {
        val g = GradientDrawable()
        g.setColor(color)
        g.cornerRadius = dp(rDp).toFloat()
        if (stroke) g.setStroke(dp(1f), Color.argb(150, 255, 255, 255))
        return g
    }

    private fun button(text: String): Button {
        val b = Button(context)
        b.text = text
        b.isAllCaps = false
        b.setTextColor(Color.WHITE)
        b.textSize = 13f
        b.background = roundBg(Color.argb(170, 40, 46, 60), 8f, true)
        b.minWidth = 0
        b.minimumWidth = 0
        b.minHeight = 0
        b.minimumHeight = 0
        b.setPadding(dp(12f), dp(6f), dp(12f), dp(6f))
        return b
    }

    private fun addSlot(parent: LinearLayout, store: ItemSlots?, index: Int, role: Int): SlotView {
        val v = SlotView(context, store, index, role, slotPx, inv, kind == CREATIVE)
        val lp = LinearLayout.LayoutParams(slotPx, slotPx)
        lp.setMargins(dp(2f), dp(2f), dp(2f), dp(2f))
        v.setOnClickListener { tapSlot(v) }
        v.setOnLongClickListener {
            longTap(v)
            true
        }
        parent.addView(v, lp)
        views.add(v)
        return v
    }

    private fun slotRow(store: ItemSlots?, from: Int, count: Int, role: Int): LinearLayout {
        val row = LinearLayout(context)
        row.orientation = LinearLayout.HORIZONTAL
        for (i in 0 until count) addSlot(row, store, from + i, role)
        return row
    }

    private fun build() {
        val dm = context.resources.displayMetrics
        val wdp = dm.widthPixels / dm.density
        val hdp = dm.heightPixels / dm.density
        var s = (hdp - 24f - 70f) / 7.4f - 4f
        val sw = (wdp - 50f) / 9.6f - 4f
        if (sw < s) s = sw
        if (s > 42f) s = 42f
        if (s < 24f) s = 24f
        slotPx = dp(s)

        val panel = LinearLayout(context)
        panel.orientation = LinearLayout.VERTICAL
        panel.background = roundBg(Color.argb(240, 30, 34, 44), 14f, true)
        panel.setPadding(dp(12f), dp(8f), dp(12f), dp(10f))
        panel.setOnClickListener { }

        // ---- title row ----
        val titleRow = LinearLayout(context)
        titleRow.orientation = LinearLayout.HORIZONTAL
        titleRow.gravity = Gravity.CENTER_VERTICAL
        val titles = arrayOf("الحقيبة", "طاولة الصناعة", "الفرن", "صندوق", "العناصر (الوضع الإبداعي)")
        val title = label(titles[kind], 16f)
        titleRow.addView(title, LinearLayout.LayoutParams(0, -2, 1f))
        val inf = label("", 12f)
        inf.setTextColor(Color.rgb(255, 232, 150))
        info = inf
        titleRow.addView(inf, LinearLayout.LayoutParams(-2, -2))
        if (kind != CREATIVE) {
            val cv = SlotView(context, cursor, 0, SlotView.CURSOR, dp(s * 0.8f), inv, false)
            views.add(cv)
            val clp = LinearLayout.LayoutParams(dp(s * 0.8f), dp(s * 0.8f))
            clp.setMargins(dp(8f), 0, dp(8f), 0)
            titleRow.addView(cv, clp)
        }
        if (kind == INVENTORY || kind == TABLE) {
            val rb = button("الوصفات")
            rb.setOnClickListener { showRecipes() }
            val rlp = LinearLayout.LayoutParams(-2, -2)
            rlp.rightMargin = dp(6f)
            titleRow.addView(rb, rlp)
        }
        val cb = button("إغلاق")
        cb.setOnClickListener { close() }
        titleRow.addView(cb, LinearLayout.LayoutParams(-2, -2))
        panel.addView(titleRow, LinearLayout.LayoutParams(-1, -2))

        if (kind == CREATIVE) {
            buildCreative(panel)
        } else {
            buildSurvival(panel)
        }
        val fp = FrameLayout.LayoutParams(-2, -2, Gravity.CENTER)
        addView(panel, fp)
        if (kind == INVENTORY || kind == TABLE) updateResult()
        if (kind == FURNACE) rebuildFurnace()
        refresh()
    }

    private fun buildSurvival(panel: LinearLayout) {
        // ---- top part ----
        if (kind == INVENTORY || kind == TABLE) {
            val top = LinearLayout(context)
            top.orientation = LinearLayout.HORIZONTAL
            top.gravity = Gravity.CENTER_VERTICAL
            top.addView(slotRow(inv.armor, 0, 4, SlotView.ARMOR))
            val gap = View(context)
            top.addView(gap, LinearLayout.LayoutParams(dp(26f), 1))
            val g = LinearLayout(context)
            g.orientation = LinearLayout.VERTICAL
            for (y in 0 until gw) g.addView(slotRow(grid, y * gw, gw, SlotView.NORMAL))
            top.addView(g)
            val arrow = label("←", 22f)
            val alp = LinearLayout.LayoutParams(-2, -2)
            alp.setMargins(dp(10f), 0, dp(10f), 0)
            top.addView(arrow, alp)
            val rv = LinearLayout(context)
            rv.orientation = LinearLayout.HORIZONTAL
            addSlot(rv, resStore, 0, SlotView.RESULT)
            top.addView(rv)
            val dtv = label("", 13f)
            dtv.setTextColor(Color.rgb(150, 220, 255))
            defText = dtv
            val dlp = LinearLayout.LayoutParams(-2, -2)
            dlp.leftMargin = dp(16f)
            top.addView(dtv, dlp)
            val tlp = LinearLayout.LayoutParams(-2, -2)
            tlp.topMargin = dp(4f)
            tlp.bottomMargin = dp(6f)
            panel.addView(top, tlp)
        } else if (kind == FURNACE) {
            val fl = label("", 13f)
            fl.setTextColor(Color.rgb(255, 200, 120))
            fuelLabel = fl
            val flp = LinearLayout.LayoutParams(-2, -2)
            flp.topMargin = dp(4f)
            panel.addView(fl, flp)
            val sv = ScrollView(context)
            val box = LinearLayout(context)
            box.orientation = LinearLayout.VERTICAL
            sv.addView(box)
            furnaceBox = box
            val slp = LinearLayout.LayoutParams(-1, slotPx * 3 + dp(10f))
            slp.bottomMargin = dp(6f)
            panel.addView(sv, slp)
        } else if (kind == CHEST) {
            val ch = chest
            val cv = LinearLayout(context)
            cv.orientation = LinearLayout.VERTICAL
            for (y in 0 until 3) cv.addView(slotRow(ch, y * 9, 9, SlotView.NORMAL))
            val clp = LinearLayout.LayoutParams(-2, -2)
            clp.topMargin = dp(4f)
            clp.bottomMargin = dp(6f)
            panel.addView(cv, clp)
        }
        // ---- backpack: 3 rows, then the quick row ----
        val bp = LinearLayout(context)
        bp.orientation = LinearLayout.VERTICAL
        for (y in 0 until 3) bp.addView(slotRow(inv.slots, 9 + y * 9, 9, SlotView.NORMAL))
        panel.addView(bp, LinearLayout.LayoutParams(-2, -2))
        val hb = slotRow(inv.slots, 0, 9, SlotView.NORMAL)
        val hlp = LinearLayout.LayoutParams(-2, -2)
        hlp.topMargin = dp(6f)
        panel.addView(hb, hlp)
    }

    private fun buildCreative(panel: LinearLayout) {
        val list = ArrayList<Int>()
        for (b in Blk.PALETTE) list.add(b)
        for (i in Items.creativeItems()) list.add(i)
        val sv = ScrollView(context)
        val box = LinearLayout(context)
        box.orientation = LinearLayout.VERTICAL
        var row: LinearLayout? = null
        for ((n, id) in list.withIndex()) {
            if (n % 9 == 0) {
                row = LinearLayout(context)
                row.orientation = LinearLayout.HORIZONTAL
                box.addView(row)
            }
            val pick = ItemSlots(1)
            pick.set(0, id, 1, 0)
            val v = SlotView(context, pick, 0, SlotView.NORMAL, slotPx, inv, true)
            val lp = LinearLayout.LayoutParams(slotPx, slotPx)
            lp.setMargins(dp(2f), dp(2f), dp(2f), dp(2f))
            v.setOnClickListener {
                val cnt = if (Items.maxStack(id) > 1) 64 else 1
                inv.slots.set(inv.selected, id, cnt, Items.maxDur(id))
                info?.text = Items.name(id)
                refresh()
            }
            row?.addView(v, lp)
        }
        sv.addView(box)
        val slp = LinearLayout.LayoutParams(-2, (slotPx + dp(4f)) * 4)
        slp.topMargin = dp(4f)
        panel.addView(sv, slp)
        val hint = label("الخانة المحددة في الأسفل: اضغط خانة ثم اختر عنصراً، وضغطة طويلة لتفريغها", 11f)
        panel.addView(hint, LinearLayout.LayoutParams(-2, -2))
        val hb = LinearLayout(context)
        hb.orientation = LinearLayout.HORIZONTAL
        for (i in 0 until 9) {
            val v = SlotView(context, inv.slots, i, SlotView.NORMAL, slotPx, inv, true)
            val lp = LinearLayout.LayoutParams(slotPx, slotPx)
            lp.setMargins(dp(2f), dp(2f), dp(2f), dp(2f))
            v.setOnClickListener {
                inv.selected = i
                refresh()
            }
            v.setOnLongClickListener {
                inv.slots.clear(i)
                refresh()
                true
            }
            hb.addView(v, lp)
            views.add(v)
        }
        panel.addView(hb, LinearLayout.LayoutParams(-2, -2))
    }

    // ---------- moving stacks ----------

    private fun merge(a: ItemSlots, ai: Int, b: ItemSlots, bi: Int) {
        if (a.empty(ai) && b.empty(bi)) return
        if (a.empty(ai)) {
            a.set(ai, b.ids[bi], b.counts[bi], b.durs[bi])
            b.clear(bi)
        } else if (b.empty(bi)) {
            b.set(bi, a.ids[ai], a.counts[ai], a.durs[ai])
            a.clear(ai)
        } else if (a.ids[ai] == b.ids[bi] && Items.maxStack(a.ids[ai]) > 1) {
            val max = Items.maxStack(a.ids[ai])
            val k = Math.min(a.counts[ai], max - b.counts[bi])
            if (k > 0) {
                b.counts[bi] += k
                a.counts[ai] -= k
                if (a.counts[ai] <= 0) a.clear(ai)
            }
        } else {
            val id = a.ids[ai]
            val n = a.counts[ai]
            val du = a.durs[ai]
            a.set(ai, b.ids[bi], b.counts[bi], b.durs[bi])
            b.set(bi, id, n, du)
        }
    }

    private fun armorOk(v: SlotView, id: Int): Boolean {
        if (v.role != SlotView.ARMOR) return true
        return Items.isArmor(id) && Items.armorPiece(id) == v.index
    }

    private fun tapSlot(v: SlotView) {
        if (v.role == SlotView.RESULT) {
            takeResult()
            return
        }
        val st = v.store ?: return
        val c = cursor
        if (!c.empty(0) && !armorOk(v, c.ids[0])) return
        merge(c, 0, st, v.index)
        if (v.role == SlotView.ARMOR && !st.empty(v.index)) gr.sfx.playEquip() else gr.sfx.playClick()
        showName(if (!c.empty(0)) c.ids[0] else if (!st.empty(v.index)) st.ids[v.index] else 0)
        afterChange()
    }

    private fun longTap(v: SlotView) {
        if (v.role == SlotView.RESULT) return
        val st = v.store ?: return
        val c = cursor
        val i = v.index
        if (c.empty(0)) {
            if (st.empty(i)) return
            val id = st.ids[i]
            if (Items.maxStack(id) <= 1) {
                merge(c, 0, st, i)
            } else {
                val n = (st.counts[i] + 1) / 2
                c.set(0, id, n, 0)
                st.counts[i] -= n
                if (st.counts[i] <= 0) st.clear(i)
            }
        } else {
            val id = c.ids[0]
            if (!armorOk(v, id)) return
            if (st.empty(i)) {
                st.set(i, id, 1, c.durs[0])
                c.takeOne(0)
            } else if (st.ids[i] == id && Items.maxStack(id) > 1 && st.counts[i] < Items.maxStack(id)) {
                st.counts[i] += 1
                c.takeOne(0)
            }
        }
        afterChange()
    }

    private fun showName(id: Int) {
        info?.text = if (id == 0) "" else Items.name(id)
    }

    private fun afterChange() {
        if (kind == INVENTORY || kind == TABLE) updateResult()
        if (kind == FURNACE) rebuildFurnace()
        refresh()
    }

    private fun refresh() {
        for (v in views) v.invalidate()
        defText?.text = "الدفاع: " + inv.defense() + " / 20"
    }

    // ---------- crafting ----------

    private fun updateResult() {
        val n = gw * gw
        val ids = IntArray(n)
        for (i in 0 until n) ids[i] = if (grid.empty(i)) 0 else grid.ids[i]
        val r = Crafting.match(ids, gw)
        if (r == null) {
            resStore.clear(0)
        } else {
            resStore.set(0, r.result, r.count, Items.maxDur(r.result))
        }
    }

    private fun takeResult() {
        if (resStore.empty(0)) return
        val id = resStore.ids[0]
        val n = resStore.counts[0]
        val c = cursor
        if (c.empty(0)) {
            c.set(0, id, n, resStore.durs[0])
        } else if (c.ids[0] == id && Items.maxStack(id) > 1 && c.counts[0] + n <= Items.maxStack(id)) {
            c.counts[0] += n
        } else {
            return
        }
        for (i in 0 until gw * gw) {
            if (!grid.empty(i)) grid.takeOne(i)
        }
        showName(id)
        gr.sfx.playCraft()
        updateResult()
        refresh()
    }

    // ---------- furnace ----------

    private fun lightFuel(): Boolean {
        for (f in fuelOrder) {
            if (inv.slots.count(f) > 0) {
                inv.slots.remove(f, 1)
                inv.fuel += Items.fuel(f)
                return true
            }
        }
        return false
    }

    private fun smeltOnce(id: Int): Boolean {
        if (inv.slots.count(id) < 1) return false
        if (inv.fuel <= 0 && !lightFuel()) {
            info?.text = "لا يوجد وقود"
            return false
        }
        if (inv.slots.count(id) < 1) return false
        val out = Items.smelt(id)
        inv.slots.remove(id, 1)
        if (inv.slots.add(out, 1, 0) > 0) {
            inv.slots.add(id, 1, 0)
            info?.text = "الحقيبة ممتلئة"
            return false
        }
        inv.fuel -= 1
        return true
    }

    private fun rebuildFurnace() {
        val box = furnaceBox ?: return
        box.removeAllViews()
        var fuelItems = 0
        for (f in fuelOrder) fuelItems += inv.slots.count(f) * Items.fuel(f)
        fuelLabel?.text = "الوقود: " + inv.fuel + " عملية جاهزة  +  " + fuelItems + " من الحقيبة (فحم أو خشب)"
        val seen = HashSet<Int>()
        for (i in 0 until inv.slots.size) {
            if (inv.slots.empty(i)) continue
            val id = inv.slots.ids[i]
            val out = Items.smelt(id)
            if (out == 0 || !seen.add(id)) continue
            val row = LinearLayout(context)
            row.orientation = LinearLayout.HORIZONTAL
            row.gravity = Gravity.CENTER_VERTICAL
            val tmp = ItemSlots(1)
            tmp.set(0, id, 1, 0)
            val ic = SlotView(context, tmp, 0, SlotView.NORMAL, slotPx, inv, true)
            val txt = label(Items.name(id) + " × " + inv.slots.count(id) + "   ←   " + Items.name(out), 13f)
            val b1 = button("صهر 1")
            val b2 = button("صهر الكل")
            b1.setOnClickListener {
                if (smeltOnce(id)) gr.sfx.playSizzle()
                afterChange()
            }
            b2.setOnClickListener {
                var n = 0
                while (n < 64 && smeltOnce(id)) n++
                if (n > 0) gr.sfx.playSizzle()
                afterChange()
            }
            row.addView(ic, LinearLayout.LayoutParams(slotPx, slotPx))
            row.addView(txt, LinearLayout.LayoutParams(0, -2, 1f))
            val bl = LinearLayout.LayoutParams(-2, -2)
            bl.setMargins(dp(4f), dp(2f), dp(4f), dp(2f))
            row.addView(b1, bl)
            row.addView(b2, bl)
            box.addView(row, LinearLayout.LayoutParams(-1, -2))
        }
        if (seen.isEmpty()) {
            box.addView(label("لا يوجد في الحقيبة ما يُصهر: خام الحديد أو الذهب، الرمل، الحجر المرصوف، الطين، اللحم النيء، الجذوع", 12f))
        }
    }

    // ---------- recipe guide ----------

    private fun showRecipes() {
        val sv = ScrollView(context)
        sv.setBackgroundColor(Color.argb(245, 20, 24, 32))
        val box = LinearLayout(context)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(dp(16f), dp(10f), dp(16f), dp(10f))
        box.addView(label("الوصفات (اضغط للإغلاق)", 16f))
        for (r in Crafting.recipes) {
            val counts = LinkedHashMap<Int, Int>()
            for (id in r.pattern) {
                if (id == 0) continue
                val k = Crafting.norm(id)
                counts[k] = (counts[k] ?: 0) + 1
            }
            val sb = StringBuilder()
            for ((id, n) in counts) {
                if (sb.isNotEmpty()) sb.append(" + ")
                sb.append(Items.name(id))
                if (n > 1) sb.append(" ×").append(n)
            }
            val shape = if (r.shapeless) "" else "  [" + r.w + "×" + r.h + "]"
            val line = label(Items.name(r.result) + (if (r.count > 1) " ×" + r.count else "") + "   ←   " + sb.toString() + shape, 12f)
            val lp = LinearLayout.LayoutParams(-2, -2)
            lp.topMargin = dp(3f)
            box.addView(line, lp)
        }
        sv.addView(box)
        sv.setOnClickListener { removeView(sv) }
        box.setOnClickListener { removeView(sv) }
        addView(sv, FrameLayout.LayoutParams(-1, -1))
    }

    // ---------- closing ----------

    /** Gives back what is lying in the crafting grid and in the hand. Safe to call twice. */
    fun release() {
        if (closed) return
        closed = true
        for (i in 0 until 9) {
            if (!grid.empty(i)) {
                inv.slots.add(grid.ids[i], grid.counts[i], grid.durs[i])
                grid.clear(i)
            }
        }
        if (!cursor.empty(0)) {
            inv.slots.add(cursor.ids[0], cursor.counts[0], cursor.durs[0])
            cursor.clear(0)
        }
    }

    fun close() {
        release()
        onClose()
    }
}
