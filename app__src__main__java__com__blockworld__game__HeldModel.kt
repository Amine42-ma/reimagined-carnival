package com.blockworld.game

/**
 * The 3D shape of an item in the hand (since 0.9.1).
 *
 * The 64 x 64 picture of the item is turned into a thin slab with a real thickness:
 *  - the front and the back of the slab are the picture itself (two quads, the empty pixels are cut out by the shader),
 *  - every edge where a solid pixel meets an empty one becomes a one pixel wide side face, coloured like that pixel,
 *    so the item has a solid silhouette and a visible edge from every side.
 * Weapons and tools are stood upright and held by the handle; short items (food, armor, shields) are shown face on.
 * The model is built once per item and kept; only the transform changes every frame.
 */
object HeldModel {
    class Model(
        val tile: Int,
        val solidCount: Int,
        val n: Int,
        val col: IntArray,
        val row: IntArray,
        val dir: IntArray,
        val cosR: Float,
        val sinR: Float,
        val pivotX: Float,
        val pivotY: Float,
        val k: Float,
        val half: Float,
        val upright: Boolean
    )

    private val cache = HashMap<Int, Model>()
    private const val UVS = 65535f / Atlas.SIZE

    /** Vertex positions of the hand are written in 1/4096 block, relative to the eye. */
    private const val SCALE = 4096f
    private val QX = floatArrayOf(-1f, 1f, 1f, -1f)
    private val QY = floatArrayOf(-1f, -1f, 1f, 1f)
    private val TRI = intArrayOf(0, 1, 2, 0, 2, 3)
    private val SIDE_SHADE = intArrayOf(176, 150, 214, 128)
    private val sqx = FloatArray(4)
    private val sqy = FloatArray(4)
    private val sqz = FloatArray(4)

    fun get(id: Int): Model {
        val c = cache[id]
        if (c != null) return c
        val m = build(id)
        cache[id] = m
        return m
    }

    private fun solidAt(s: BooleanArray, i: Int, j: Int, t: Int): Boolean =
        i >= 0 && j >= 0 && i < t && j < t && s[j * t + i]

    private fun build(id: Int): Model {
        val block = Items.isBlock(id)
        val tile = if (block) Blk.tile(id, 0) else Items.tile(id)
        val src = if (block) Atlas.pixels else Atlas.items
        val t = Atlas.T
        val tx = (tile and Atlas.MASK) * t
        val ty = (tile shr Atlas.SHIFT) * t
        val mid = t / 2.0
        val solid = BooleanArray(t * t)
        var cnt = 0
        var sx = 0.0
        var sy = 0.0
        for (j in 0 until t) {
            for (i in 0 until t) {
                val p = src[(ty + j) * Atlas.SIZE + tx + i]
                if (((p ushr 24) and 255) >= 128) {
                    solid[j * t + i] = true
                    cnt++
                    sx += i + 0.5 - mid
                    sy += mid - (j + 0.5)
                }
            }
        }
        if (cnt == 0) {
            return Model(tile, 0, 0, IntArray(0), IntArray(0), IntArray(0), 1f, 0f, 0f, 0f, 0.0075f, 2.5f, false)
        }

        // principal axis of the shape: tells how long and thin the item is and which way it points
        val mx = sx / cnt
        val my = sy / cnt
        var cxx = 0.0
        var cyy = 0.0
        var cxy = 0.0
        for (j in 0 until t) {
            for (i in 0 until t) {
                if (solid[j * t + i]) {
                    val dx = i + 0.5 - mid - mx
                    val dy = mid - (j + 0.5) - my
                    cxx += dx * dx
                    cyy += dy * dy
                    cxy += dx * dy
                }
            }
        }
        cxx /= cnt
        cyy /= cnt
        cxy /= cnt
        val tr2 = (cxx + cyy) * 0.5
        val df = (cxx - cyy) * 0.5
        val rt = Math.sqrt(df * df + cxy * cxy)
        val l1 = tr2 + rt
        val l2 = Math.max(0.0001, tr2 - rt)
        val elong = Math.sqrt(l1 / l2)

        // Every weapon and tool picture has the handle at the lower left and the head at the upper right,
        // so a quarter turn stands it upright. Bows, arrows and other long things use their own axis.
        var roll = 0.0
        var upright = false
        if (!block && Items.isMelee(id)) {
            roll = Math.PI / 4.0
            upright = true
        } else if (!block && (Items.isRanged(id) || elong > 1.8)) {
            val theta = 0.5 * Math.atan2(2.0 * cxy, cxx - cyy)
            roll = Math.PI / 2.0 - theta
            while (roll > Math.PI / 2.0) roll -= Math.PI
            while (roll < -Math.PI / 2.0) roll += Math.PI
            upright = true
        }
        val cr = Math.cos(roll)
        val sr = Math.sin(roll)

        var ymin = 1e9
        var ymax = -1e9
        var sxr = 0.0
        for (j in 0 until t) {
            for (i in 0 until t) {
                if (solid[j * t + i]) {
                    val x = i + 0.5 - mid
                    val y = mid - (j + 0.5)
                    val xr = x * cr - y * sr
                    val yr = x * sr + y * cr
                    sxr += xr
                    if (yr < ymin) ymin = yr
                    if (yr > ymax) ymax = yr
                }
            }
        }
        val pivX = sxr / cnt
        // upright items are held near the lower end (the handle), the others at their middle
        val pivY = if (upright) ymin + 0.28 * (ymax - ymin) else (ymin + ymax) * 0.5

        // side faces
        val cc = IntArray(cnt * 4)
        val rr = IntArray(cnt * 4)
        val dd = IntArray(cnt * 4)
        var n = 0
        for (j in 0 until t) {
            for (i in 0 until t) {
                if (!solid[j * t + i]) continue
                if (!solidAt(solid, i - 1, j, t)) {
                    cc[n] = i
                    rr[n] = j
                    dd[n] = 0
                    n++
                }
                if (!solidAt(solid, i + 1, j, t)) {
                    cc[n] = i
                    rr[n] = j
                    dd[n] = 1
                    n++
                }
                if (!solidAt(solid, i, j - 1, t)) {
                    cc[n] = i
                    rr[n] = j
                    dd[n] = 2
                    n++
                }
                if (!solidAt(solid, i, j + 1, t)) {
                    cc[n] = i
                    rr[n] = j
                    dd[n] = 3
                    n++
                }
            }
        }
        val k = if (upright) 0.0078f else 0.0070f
        return Model(
            tile, cnt, n, cc.copyOf(n), rr.copyOf(n), dd.copyOf(n),
            cr.toFloat(), sr.toFloat(), pivX.toFloat(), pivY.toFloat(), k, 2.5f, upright
        )
    }

    /**
     * Writes the model into buf.
     * bs (15 floats): 0..2 the eye (origin of the integer coordinates), 3..5 the place of the grip,
     * 6..8 world direction of the picture's right, 9..11 of its up, 12..14 of its thickness axis (towards the viewer).
     * sky and bl are the light values of the vertices.
     */
    fun emit(buf: VertexBuf, m: Model, bs: FloatArray, sky: Int, bl: Int) {
        if (m.solidCount == 0) return
        val t = Atlas.T
        val tx = (m.tile and Atlas.MASK) * t
        val ty = (m.tile shr Atlas.SHIFT) * t
        val hs = t / 2f
        val h = m.half

        // front and back: the whole picture on one quad
        for (side in 0 until 2) {
            val z = if (side == 0) h else -h
            val shade = if (side == 0) 235 else 196
            for (q in 0 until 6) {
                val c = TRI[q]
                val u = ((tx + (if (QX[c] > 0f) t - 0.04f else 0.04f)) * UVS + 0.5f).toInt()
                val v = ((ty + (if (QY[c] > 0f) 0.04f else t - 0.04f)) * UVS + 0.5f).toInt()
                vtx(buf, m, bs, QX[c] * hs, QY[c] * hs, z, u, v, shade, sky, bl)
            }
        }

        // edges
        for (s in 0 until m.n) {
            val i = m.col[s]
            val j = m.row[s]
            val d = m.dir[s]
            val xl = (i - t / 2).toFloat()
            val xr = xl + 1f
            val yb = (t / 2 - j - 1).toFloat()
            val yt = yb + 1f
            if (d == 0 || d == 1) {
                val x = if (d == 0) xl else xr
                sqx[0] = x
                sqx[1] = x
                sqx[2] = x
                sqx[3] = x
                sqy[0] = yb
                sqy[1] = yt
                sqy[2] = yt
                sqy[3] = yb
            } else {
                val y = if (d == 2) yt else yb
                sqy[0] = y
                sqy[1] = y
                sqy[2] = y
                sqy[3] = y
                sqx[0] = xl
                sqx[1] = xr
                sqx[2] = xr
                sqx[3] = xl
            }
            sqz[0] = -h
            sqz[1] = -h
            sqz[2] = h
            sqz[3] = h
            val u = ((tx + i + 0.5f) * UVS + 0.5f).toInt()
            val v = ((ty + j + 0.5f) * UVS + 0.5f).toInt()
            val shade = SIDE_SHADE[d]
            for (q in 0 until 6) {
                val c = TRI[q]
                vtx(buf, m, bs, sqx[c], sqy[c], sqz[c], u, v, shade, sky, bl)
            }
        }
    }

    private fun vtx(
        buf: VertexBuf, m: Model, bs: FloatArray,
        x: Float, y: Float, z: Float, u: Int, v: Int, shade: Int, sky: Int, bl: Int
    ) {
        val rx = x * m.cosR - y * m.sinR
        val ry = x * m.sinR + y * m.cosR
        val px = (rx - m.pivotX) * m.k
        val py = (ry - m.pivotY) * m.k
        val pz = z * m.k
        val wx = bs[3] + bs[6] * px + bs[9] * py + bs[12] * pz
        val wy = bs[4] + bs[7] * px + bs[10] * py + bs[13] * pz
        val wz = bs[5] + bs[8] * px + bs[11] * py + bs[14] * pz
        buf.vertex(
            Math.round((wx - bs[0]) * SCALE), Math.round((wy - bs[1]) * SCALE), Math.round((wz - bs[2]) * SCALE),
            u, v, 128, 128, 128, 255, sky, bl, shade, 0
        )
    }
}
