package com.blockworld.game

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LightingColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View

/** Block pictures (small isometric cubes) built from the texture atlas. */
object BlockIcons {
    private val cache = HashMap<Int, Bitmap>()

    fun get(block: Int, size: Int): Bitmap {
        val key = block * 4096 + size
        val c = cache[key]
        if (c != null) return c
        val bmp = render(block, size)
        cache[key] = bmp
        return bmp
    }

    private fun tileBmp(tile: Int): Bitmap =
        Bitmap.createBitmap(Atlas.tilePixels(tile), Atlas.T, Atlas.T, Bitmap.Config.ARGB_8888)

    private fun face(cv: Canvas, bmp: Bitmap, dst: FloatArray, paint: Paint) {
        val w = Atlas.T.toFloat()
        val src = floatArrayOf(0f, 0f, w, 0f, 0f, w)
        val m = Matrix()
        m.setPolyToPoly(src, 0, dst, 0, 3)
        cv.drawBitmap(bmp, m, paint)
    }

    private fun render(b: Int, size: Int): Bitmap {
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val cv = Canvas(out)
        val paint = Paint()
        paint.isFilterBitmap = true // 64 px tiles are shrunk into small icons, so smooth them
        paint.isAntiAlias = false
        val s = size.toFloat()
        if (b >= 100) {
            val tb = Bitmap.createBitmap(Atlas.itemTilePixels(Items.tile(b)), Atlas.T, Atlas.T, Bitmap.Config.ARGB_8888)
            val m = Matrix()
            val k = s * 0.94f / Atlas.T
            m.setScale(k, k)
            m.postTranslate(s * 0.03f, s * 0.03f)
            cv.drawBitmap(tb, m, paint)
            return out
        }
        if (Blk.cross(b)) {
            val tb = tileBmp(Blk.tile(b, 0))
            val m = Matrix()
            val k = s * 0.9f / Atlas.T
            m.setScale(k, k)
            m.postTranslate(s * 0.05f, s * 0.05f)
            cv.drawBitmap(tb, m, paint)
            return out
        }
        // top
        face(cv, tileBmp(Blk.tile(b, 0)), floatArrayOf(0f, 0.25f * s, 0.5f * s, 0f, 0.5f * s, 0.5f * s), paint)
        // left (south) side, a bit darker
        paint.colorFilter = LightingColorFilter(0xCCCCCC, 0)
        face(cv, tileBmp(Blk.tile(b, 3)), floatArrayOf(0f, 0.25f * s, 0.5f * s, 0.5f * s, 0f, 0.75f * s), paint)
        // right (east) side, darker still
        paint.colorFilter = LightingColorFilter(0x9E9E9E, 0)
        face(cv, tileBmp(Blk.tile(b, 5)), floatArrayOf(0.5f * s, 0.5f * s, s, 0.25f * s, 0.5f * s, s), paint)
        return out
    }
}

/** Draws what is in a slot: the picture, the number of items and the wear bar of a tool. */
object SlotPaint {
    private val txt = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bar = Paint()
    private val icon = Paint()
    private val r = RectF()

    init {
        txt.color = Color.WHITE
        txt.typeface = android.graphics.Typeface.DEFAULT_BOLD
        txt.setShadowLayer(3f, 1f, 1f, Color.BLACK)
        txt.textAlign = Paint.Align.RIGHT
        icon.isFilterBitmap = false
    }

    fun draw(c: Canvas, d: Float, id: Int, count: Int, dur: Int, showCount: Boolean, x: Float, y: Float, size: Float) {
        if (id == 0 || count <= 0) return
        val pad = 4f * d
        val px = (size - pad * 2f).toInt().coerceAtLeast(8)
        val bmp = BlockIcons.get(id, px)
        r.set(x + pad, y + pad, x + size - pad, y + size - pad)
        c.drawBitmap(bmp, null, r, icon)
        if (showCount && count > 1) {
            txt.textSize = size * 0.30f
            c.drawText(count.toString(), x + size - 3f * d, y + size - 4f * d, txt)
        }
        val md = Items.maxDur(id)
        if (md > 0 && dur in 1 until md) {
            val f = dur.toFloat() / md.toFloat()
            val bx0 = x + 5f * d
            val bx1 = x + size - 5f * d
            val by = y + size - 5f * d
            bar.color = Color.argb(200, 0, 0, 0)
            c.drawRect(bx0, by - 3f * d, bx1, by, bar)
            bar.color = if (f > 0.5f) Color.rgb(90, 220, 80) else if (f > 0.25f) Color.rgb(240, 200, 40) else Color.rgb(230, 60, 50)
            c.drawRect(bx0, by - 3f * d, bx0 + (bx1 - bx0) * f, by, bar)
        }
    }
}

/** The row of 9 quick slots at the bottom of the screen. It shows the first 9 places of the backpack. */
class HotbarView(ctx: Context, slotDp: Float, val inv: Inventory) : View(ctx) {
    var onSelect: ((Int) -> Unit)? = null
    @Volatile var showCounts = true

    private val d = ctx.resources.displayMetrics.density
    private val slot = slotDp * d
    private val gap = 4f * d
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    init {
        bg.color = Color.argb(140, 0, 0, 0)
        line.style = Paint.Style.STROKE
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension((slot * 9 + gap * 10).toInt(), (slot + gap * 2).toInt())
    }

    override fun onDraw(c: Canvas) {
        for (i in 0 until 9) {
            val x = gap + i * (slot + gap)
            val y = gap
            rect.set(x, y, x + slot, y + slot)
            c.drawRoundRect(rect, 6f * d, 6f * d, bg)
            if (!inv.slots.empty(i)) {
                SlotPaint.draw(c, d, inv.slots.ids[i], inv.slots.counts[i], inv.slots.durs[i], showCounts, x, y, slot)
            }
            rect.set(x, y, x + slot, y + slot)
            if (i == inv.selected) {
                line.color = Color.WHITE
                line.strokeWidth = 3f * d
            } else {
                line.color = Color.argb(120, 255, 255, 255)
                line.strokeWidth = 1f * d
            }
            c.drawRoundRect(rect, 6f * d, 6f * d, line)
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        if (e.actionMasked == MotionEvent.ACTION_DOWN) {
            var i = ((e.x - gap / 2f) / (slot + gap)).toInt()
            if (i < 0) i = 0
            if (i > 8) i = 8
            inv.selected = i
            invalidate()
            val cb = onSelect
            if (cb != null) cb(i)
        }
        return true
    }
}

/** Crosshair and the floating joystick, drawn above the game. Does not take touches. */
class HudOverlay(ctx: Context) : View(ctx) {
    private val d = ctx.resources.displayMetrics.density
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    @Volatile private var active = false
    @Volatile private var bx = 0f
    @Volatile private var by = 0f
    @Volatile private var kx = 0f
    @Volatile private var ky = 0f

    @Volatile private var health = 20f
    @Volatile private var maxHealth = 20f
    @Volatile var showHearts = true
    private var flashUntil = 0L
    private val heart = Path()

    /** Hearts above the quick slots; hurt = true also flashes the screen red. */
    fun setHealth(h: Float, m: Float, hurt: Boolean) {
        health = h
        maxHealth = m
        if (hurt) flashUntil = SystemClock.uptimeMillis() + 450L
        postInvalidate()
    }

    private fun heartPath(cx: Float, cy: Float, s: Float): Path {
        heart.reset()
        heart.moveTo(cx, cy + s * 0.5f)
        heart.cubicTo(cx - s * 1.0f, cy - s * 0.05f, cx - s * 0.55f, cy - s * 0.65f, cx, cy - s * 0.22f)
        heart.cubicTo(cx + s * 0.55f, cy - s * 0.65f, cx + s * 1.0f, cy - s * 0.05f, cx, cy + s * 0.5f)
        heart.close()
        return heart
    }

    fun setJoystick(on: Boolean, baseX: Float, baseY: Float, knobX: Float, knobY: Float) {
        active = on
        bx = baseX
        by = baseY
        kx = knobX
        ky = knobY
        postInvalidate()
    }

    override fun onDraw(c: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val len = 9f * d
        p.style = Paint.Style.STROKE
        p.color = Color.argb(150, 0, 0, 0)
        p.strokeWidth = 4f * d
        c.drawLine(cx - len, cy, cx + len, cy, p)
        c.drawLine(cx, cy - len, cx, cy + len, p)
        p.color = Color.argb(230, 255, 255, 255)
        p.strokeWidth = 2f * d
        c.drawLine(cx - len, cy, cx + len, cy, p)
        c.drawLine(cx, cy - len, cx, cy + len, p)

        if (showHearts) drawHearts(c)

        val now = SystemClock.uptimeMillis()
        if (now < flashUntil) {
            p.style = Paint.Style.FILL
            p.color = Color.argb((130 * (flashUntil - now) / 450f).toInt(), 200, 0, 0)
            c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), p)
            postInvalidateOnAnimation()
        }

        if (active) {
            p.style = Paint.Style.FILL
            p.color = Color.argb(40, 255, 255, 255)
            c.drawCircle(bx, by, 60f * d, p)
            p.style = Paint.Style.STROKE
            p.strokeWidth = 2f * d
            p.color = Color.argb(120, 255, 255, 255)
            c.drawCircle(bx, by, 60f * d, p)
            p.style = Paint.Style.FILL
            p.color = Color.argb(150, 255, 255, 255)
            c.drawCircle(kx, ky, 24f * d, p)
        }
    }

    private fun drawHearts(c: Canvas) {
        val count = (maxHealth / 2f).toInt()
        val size = 10f * d
        val gap = 4f * d
        val total = count * (size * 2f + gap)
        var x = (width - total) / 2f + size
        val y = height - 108f * d
        val h = health
        for (i in 0 until count) {
            val full = h >= 2f * (i + 1)
            val half = !full && h >= 2f * i + 1f
            p.style = Paint.Style.FILL
            p.color = Color.argb(150, 40, 40, 44)
            c.drawPath(heartPath(x, y, size), p)
            if (full || half) {
                c.save()
                if (half) c.clipRect(x - size * 1.1f, y - size, x, y + size)
                p.color = Color.rgb(226, 40, 52)
                c.drawPath(heartPath(x, y, size), p)
                c.restore()
            }
            p.style = Paint.Style.STROKE
            p.strokeWidth = 1.5f * d
            p.color = Color.argb(210, 0, 0, 0)
            c.drawPath(heartPath(x, y, size), p)
            x += size * 2f + gap
        }
    }
}
