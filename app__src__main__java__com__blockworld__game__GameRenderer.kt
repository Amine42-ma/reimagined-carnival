package com.blockworld.game

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.util.Log
import java.nio.ByteBuffer
import java.nio.FloatBuffer
import java.util.concurrent.ConcurrentLinkedQueue
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

/** What the game tells the screen about the player (always called from the render thread). */
interface GameListener {
    fun onHealth(health: Float, hurt: Boolean)
    fun onDeath()
    fun onMessage(text: String)
    fun onStation(kind: Int, x: Int, y: Int, z: Int)
}

class GameRenderer(seed: Int) : GLSurfaceView.Renderer, CreatureHost {
    val world = World(seed)
    val player = Player(world)
    val sky = Sky()
    val particles = Particles()
    val sfx = Sfx()
    val creatures = Creatures(world, sfx)
    val inv = Inventory()
    val chests = java.util.concurrent.ConcurrentHashMap<Long, ItemSlots>()
    @Volatile var thirdPerson = false
    private val rnd = java.util.Random()
    private val playerType: EType? = CreatureData.types.firstOrNull { it.key == "PLAYER" }
    private val playerEnt: Entity? = if (playerType != null) Entity(playerType, 0.0, 0.0, 0.0) else null
    private var swing = 0f
    private var shakeAmp = 0f
    private var atkCd = 0f
    private var stepDist = 0f
    private var wasInWater = false
    private var lastPx = 0.0
    private var lastPz = 0.0
    private val handBuf = VertexBuf()
    private var handVbo = 0
    private var bkX = 0
    private var bkY = 0
    private var bkZ = 0
    private var bkProg = 0f
    private var bkIdle = 0f
    private var camBack = 0.0
    private var aimX = 0.0
    private var aimY = 0.0
    private var aimZ = 0.0
    private var aimFx = 0.0
    private var aimFy = 0.0
    private var aimFz = 1.0

    /** Where a finger rests on the screen (pixels), or -1 when no finger aims: then the crosshair aims. */
    @Volatile var aimSx = -1f
    @Volatile var aimSy = -1f

    /** True while the build button is held down (the block is placed again and again). */
    @Volatile var placeHeld = false
    private var placeTimer = 0.45f
    private var viewW = 1
    private var viewH = 1
    private val unIn = FloatArray(4)
    private val unOut = FloatArray(4)
    private val rotA = FloatArray(16)
    private val rotB = FloatArray(16)
    private val rotC = FloatArray(16)
    private val heldBasis = FloatArray(15)

    init {
        inv.starterKit()
    }

    fun chestKey(x: Int, y: Int, z: Int): Long =
        ((x and 0x3FFFFFF).toLong() shl 38) or ((z and 0x3FFFFFF).toLong() shl 12) or (y and 0xFFF).toLong()

    /** The storage of the chest at this place (made empty when it is new). */
    fun chestAt(x: Int, y: Int, z: Int): ItemSlots {
        val k = chestKey(x, y, z)
        var c = chests[k]
        if (c == null) {
            c = ItemSlots(27)
            chests[k] = c
        }
        return c
    }

    // Game state.
    @Volatile var creative = false
    @Volatile var dead = false
    @Volatile var targetInfo = ""
    var listener: GameListener? = null
    private var shownHealth = -1
    private var targetEntity: Entity? = null
    private var entVbo = 0
    private val entBuf = VertexBuf()

    // Controls (written by the UI thread, read by the render thread).
    @Volatile var joyX = 0f
    @Volatile var joyY = 0f
    @Volatile var jump = false
    @Volatile var down = false
    @Volatile var radius = 7
    @Volatile var holdAction = false
    /** Seconds between repeats while a finger is held on the screen (break / place speed). */
    @Volatile var holdInterval = 0.24f
    @Volatile var timeFrozen = false
    @Volatile var timeOfDay = 0.32f
    @Volatile var fps = 0

    private var lookDx = 0f
    private var lookDy = 0f
    private val lookLock = Any()

    fun addLook(dx: Float, dy: Float) {
        synchronized(lookLock) {
            lookDx += dx
            lookDy += dy
        }
    }

    /** A finger rests on the screen at (x, y): the block or creature under it is the target. */
    fun setAim(x: Float, y: Float) {
        aimSx = x
        aimSy = y
    }

    fun clearAim() {
        aimSx = -1f
        aimSy = -1f
    }

    private class MeshJob(val chunk: Chunk, val mesh: MeshData)

    private val uploads = ConcurrentLinkedQueue<MeshJob>()

    @Volatile private var running = false
    private var worker: Thread? = null
    @Volatile private var pChunkX = 0
    @Volatile private var pChunkZ = 0

    private var world3d: Prog? = null
    private var water3d: Prog? = null
    private var skyProg: Prog? = null
    private var flatProg: Prog? = null
    private var texId = 0
    /** The second texture: pictures of items (lower half of atlas.png). */
    private var itemTexId = 0
    private var quadVbo = 0
    private var partVbo = 0
    private var lineVbo = 0

    private val proj = FloatArray(16)
    private val view = FloatArray(16)
    private val vp = FloatArray(16)
    private val invVp = FloatArray(16)
    private val ident = FloatArray(16)
    private val frustum = Frustum()
    private var aspect = 1.8f
    private var lastNs = 0L
    private var frame = 0
    private var spawned = false
    private var simTime = 0.0
    private var fpsAcc = 0.0
    private var fpsFrames = 0
    private var holdTimer = 0f
    private var target: IntArray? = null
    private val waterList = ArrayList<Chunk>()
    private val waterCmp = Comparator<Chunk> { a, b -> b.d2.compareTo(a.d2) }
    private val fogUnder = floatArrayOf(0.05f, 0.20f, 0.36f)
    private val fogTmp = FloatArray(3)

    companion object {
        private const val MAX_R = 12
        private const val DAY_SECONDS = 600.0
        private const val CLOUD_H = 84f

        // Chunk offsets around the player, nearest first (two rings more than the view distance, for light and meshing).
        private val OFFSETS: List<IntArray> = run {
            val list = ArrayList<IntArray>()
            val m = MAX_R + 2
            for (dx in -m..m) {
                for (dz in -m..m) {
                    if (dx * dx + dz * dz <= m * m) list.add(intArrayOf(dx, dz))
                }
            }
            list.sortBy { it[0] * it[0] + it[1] * it[1] }
            list
        }

        private const val HUVS = 65535f / Atlas.SIZE
        private val HSHADE = intArrayOf(255, 128, 204, 204, 166, 166)
        private val HTRI = intArrayOf(0, 1, 2, 0, 2, 3)

        private val EDGES = intArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 0, 2, 1, 3, 4, 6, 5, 7, 0, 4, 1, 5, 2, 6, 3, 7)
    }

    fun applySave(d: SaveManager.Data) {
        timeOfDay = d.time
        player.restore(d.x, d.y, d.z, d.yaw, d.pitch, d.flying)
        player.health = d.health.coerceIn(1f, player.maxHealth)
        for ((k, m) in d.edits) {
            val cm = java.util.concurrent.ConcurrentHashMap<Int, Byte>()
            for ((i, v) in m) cm[i] = v
            world.edits[k] = cm
        }
        val sv = d.inv
        if (sv != null) inv.copyFrom(sv)
        val ch = d.chests
        if (ch != null) {
            for ((k, v) in ch) chests[k] = v
        }
        spawned = true
    }

    // ---------- background world builder ----------

    private fun startWorker() {
        if (worker?.isAlive == true) return
        running = true
        worker = Thread { workerLoop() }.also {
            it.name = "world-builder"
            it.isDaemon = true
            it.start()
        }
    }

    fun stopWorker() {
        running = false
        worker?.interrupt()
    }

    private fun neighborsReady(c: Chunk): Boolean {
        for (dx in -1..1) {
            for (dz in -1..1) {
                if (!world.chunks.containsKey(World.key(c.cx + dx, c.cz + dz))) return false
            }
        }
        return true
    }

    private fun remesh(c: Chunk) {
        c.dirty = false
        try {
            val data = Mesher.build(world, c)
            uploads.add(MeshJob(c, data))
        } catch (t: Throwable) {
            Log.e("BlockWorld", "mesh error", t)
        }
        c.meshed = true
    }

    private fun relightChunk(c: Chunk) {
        try {
            Lighting.compute(world, c)
        } catch (t: Throwable) {
            Log.e("BlockWorld", "light error", t)
            c.lit = true
        }
    }

    private fun workerLoop() {
        while (running) {
            try {
                val pcx = pChunkX
                val pcz = pChunkZ
                val r = radius
                val r2 = r * r + r
                val g2 = (r + 2) * (r + 2)   // two rings more than the view: light needs all 8 neighbours of a meshed chunk
                var did = false

                // 1. Chunks changed by the player (broken or placed blocks) come first.
                for (c in world.chunks.values) {
                    if (c.dirty && c.meshed && c.lit) {
                        remesh(c)
                        did = true
                        break
                    }
                }
                // 2. Light that has to be recalculated after a change.
                if (!did) {
                    for (c in world.chunks.values) {
                        if (c.relight && c.lit) {
                            c.relight = false
                            relightChunk(c)
                            if (c.meshed) remesh(c)
                            did = true
                            break
                        }
                    }
                }
                // 3. Generate, light and mesh the nearest chunk that still needs it.
                if (!did) {
                    for (o in OFFSETS) {
                        val d2 = o[0] * o[0] + o[1] * o[1]
                        if (d2 > g2) break
                        val cx = pcx + o[0]
                        val cz = pcz + o[1]
                        val k = World.key(cx, cz)
                        val c = world.chunks[k]
                        if (c == null) {
                            val nc = Chunk(cx, cz)
                            world.generate(nc)
                            world.chunks[k] = nc
                            did = true
                            break
                        }
                        if (d2 > r2) continue
                        if (!c.lit) {
                            if (neighborsReady(c)) {
                                relightChunk(c)
                                did = true
                                break
                            }
                        } else if (!c.meshed) {
                            remesh(c)
                            did = true
                            break
                        }
                    }
                }
                if (!did) Thread.sleep(25)
            } catch (e: InterruptedException) {
                return
            } catch (t: Throwable) {
                Log.e("BlockWorld", "builder error", t)
                try {
                    Thread.sleep(100)
                } catch (e: InterruptedException) {
                    return
                }
            }
        }
    }

    // ---------- OpenGL ----------

    private fun makeVbo(): Int {
        val ids = IntArray(1)
        GLES20.glGenBuffers(1, ids, 0)
        return ids[0]
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.53f, 0.81f, 0.92f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)

        val attrs = arrayOf("aPos", "aUV", "aCol", "aLit")
        world3d = Prog(Shaders.WORLD_VS, Shaders.WORLD_FS, attrs)
        water3d = Prog(Shaders.WORLD_VS, Shaders.WATER_FS, attrs)
        skyProg = Prog(Shaders.SKY_VS, Shaders.SKY_FS, arrayOf("aPos"))
        flatProg = Prog(Shaders.FLAT_VS, Shaders.FLAT_FS, arrayOf("aPos"))

        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        texId = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_NEAREST_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_NEAREST)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        Atlas.uploadToGL()

        // the pictures of the items live in their own texture
        val ids2 = IntArray(1)
        GLES20.glGenTextures(1, ids2, 0)
        itemTexId = ids2[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, itemTexId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_NEAREST_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_NEAREST)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        Atlas.uploadItemsToGL()
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)

        // full screen quad for the sky
        quadVbo = makeVbo()
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, quadVbo)
        val quad = floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, quad.size * 4, FloatBuffer.wrap(quad), GLES20.GL_STATIC_DRAW)
        partVbo = makeVbo()
        lineVbo = makeVbo()
        entVbo = makeVbo()
        handVbo = makeVbo()
        Matrix.setIdentityM(ident, 0)

        // The graphics context was (re)created: old buffers are gone, so every chunk needs a new mesh.
        uploads.clear()
        for (c in world.chunks.values) {
            c.vbo = 0
            c.vertCount = 0
            c.wvbo = 0
            c.wVertCount = 0
            c.meshed = false
        }
        if (!spawned) {
            player.spawn()
            spawned = true
        }
        startWorker()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        viewW = width.coerceAtLeast(1)
        viewH = height.coerceAtLeast(1)
        aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
    }

    private fun fill(vbo: Int, data: ByteArray): Int {
        var id = vbo
        if (id == 0) id = makeVbo()
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, id)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, data.size, ByteBuffer.wrap(data), GLES20.GL_STATIC_DRAW)
        return id
    }

    private fun upload(job: MeshJob) {
        val c = job.chunk
        if (world.chunks[World.key(c.cx, c.cz)] !== c) return
        val m = job.mesh
        c.vertCount = m.solidCount
        if (m.solidCount > 0) c.vbo = fill(c.vbo, m.solid)
        c.wVertCount = m.waterCount
        if (m.waterCount > 0) c.wvbo = fill(c.wvbo, m.water)
    }

    private fun freeBuffers(c: Chunk) {
        if (c.vbo != 0) {
            GLES20.glDeleteBuffers(1, intArrayOf(c.vbo), 0)
            c.vbo = 0
        }
        if (c.wvbo != 0) {
            GLES20.glDeleteBuffers(1, intArrayOf(c.wvbo), 0)
            c.wvbo = 0
        }
    }

    private fun unloadFar() {
        val r = radius + 3
        for (c in world.chunks.values) {
            val dx = c.cx - pChunkX
            val dz = c.cz - pChunkZ
            if (dx * dx + dz * dz > r * r) {
                world.chunks.remove(World.key(c.cx, c.cz))
                freeBuffers(c)
            }
        }
    }

    private fun setAttribs(count: Int) {
        for (i in 0 until 4) {
            if (i < count) GLES20.glEnableVertexAttribArray(i) else GLES20.glDisableVertexAttribArray(i)
        }
    }

    private fun pointers(vbo: Int) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vbo)
        GLES20.glVertexAttribPointer(0, 4, GLES20.GL_SHORT, false, 20, 0)
        GLES20.glVertexAttribPointer(1, 2, GLES20.GL_UNSIGNED_SHORT, true, 20, 8)
        GLES20.glVertexAttribPointer(2, 4, GLES20.GL_UNSIGNED_BYTE, true, 20, 12)
        GLES20.glVertexAttribPointer(3, 4, GLES20.GL_UNSIGNED_BYTE, true, 20, 16)
    }

    private fun worldUniforms(
        p: Prog, ex: Float, ey: Float, ez: Float, time: Float,
        fogC: FloatArray, fogS: Float, fogE: Float, bright: Float
    ) {
        GLES20.glUniformMatrix4fv(p.u("uVP"), 1, false, vp, 0)
        GLES20.glUniform3f(p.u("uCam"), ex, ey, ez)
        GLES20.glUniform1f(p.u("uTime"), time)
        GLES20.glUniform3f(p.u("uFogColor"), fogC[0], fogC[1], fogC[2])
        GLES20.glUniform1f(p.u("uFogStart"), fogS)
        GLES20.glUniform1f(p.u("uFogEnd"), fogE)
        GLES20.glUniform3f(p.u("uSkyLight"), sky.skyLight[0], sky.skyLight[1], sky.skyLight[2])
        GLES20.glUniform1f(p.u("uBright"), bright)
        GLES20.glUniform3f(p.u("uSunDir"), sky.sunDir[0], sky.sunDir[1], sky.sunDir[2])
        GLES20.glUniform1f(p.u("uDay"), sky.daylight)
        GLES20.glUniform1f(p.u("uScale"), 0.0625f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        var dt = if (lastNs == 0L) 0.016 else (now - lastNs) / 1e9
        lastNs = now
        if (dt > 0.05) dt = 0.05
        fpsAcc += dt
        fpsFrames++
        if (fpsAcc >= 1.0) {
            fps = (fpsFrames / fpsAcc).toInt()
            fpsAcc = 0.0
            fpsFrames = 0
        }
        startWorker()
        simTime += dt

        var dx = 0f
        var dy = 0f
        synchronized(lookLock) {
            dx = lookDx
            dy = lookDy
            lookDx = 0f
            lookDy = 0f
        }
        if (!dead) {
            player.yaw += dx * 0.0035f
            player.pitch = (player.pitch - dy * 0.0035f).coerceIn(-1.5f, 1.5f)
            player.update(dt, joyX, joyY, jump, down)
        } else {
            player.update(dt, 0f, 0f, false, false)
        }
        if (!creative && player.flying) player.flying = false
        val mdx = player.x - lastPx
        val mdz = player.z - lastPz
        lastPx = player.x
        lastPz = player.z
        val moved = Math.sqrt(mdx * mdx + mdz * mdz)
        if (moved < 3.0 && !dead && player.onGround && !player.flying && !player.inWater) {
            stepDist += moved.toFloat()
            if (stepDist > 2.1f) {
                stepDist = 0f
                val below = world.get(floorI(player.x), floorI(player.y - 0.2), floorI(player.z))
                sfx.playStep(Items.material(below), 0.5f)
            }
        }
        if (player.inWater != wasInWater) {
            if (player.inWater) sfx.playSplash()
            wasInWater = player.inWater
        }
        handleHealth(dt.toFloat())
        creatures.update(dt.toFloat(), player, creative || dead, this)
        pChunkX = Math.floorDiv(floorI(player.x), CS)
        pChunkZ = Math.floorDiv(floorI(player.z), CS)

        if (!timeFrozen) timeOfDay = (timeOfDay + (dt / DAY_SECONDS).toFloat()) % 1f
        sky.update(timeOfDay)
        particles.update(dt.toFloat(), world)

        var n = 0
        while (n < 3) {
            val job = uploads.poll() ?: break
            upload(job)
            n++
        }
        frame++
        if (frame % 90 == 0) unloadFar()

        val eyeX = player.x
        val eyeY = player.y + 1.62
        val eyeZ = player.z
        val cp = Math.cos(player.pitch.toDouble()).toFloat()
        val fx = (Math.sin(player.yaw.toDouble()) * cp).toFloat()
        val fy = Math.sin(player.pitch.toDouble()).toFloat()
        val fz = (-Math.cos(player.yaw.toDouble()) * cp).toFloat()
        var back = 0.0
        if (thirdPerson) {
            var t = 0.3
            while (t < 4.2) {
                val qx = eyeX - fx * t
                val qy = eyeY - fy * t
                val qz = eyeZ - fz * t
                if (Blk.solid(world.get(floorI(qx), floorI(qy), floorI(qz)))) break
                t += 0.1
            }
            back = Math.max(0.0, Math.min(4.2, t - 0.35))
        }
        camBack = back
        val ex = (eyeX - fx * back).toFloat()
        val ey = (eyeY - fy * back).toFloat()
        val ez = (eyeZ - fz * back).toFloat()
        val r = radius
        val far = (r + 3) * CS * 1.3f

        Matrix.perspectiveM(proj, 0, 70f, aspect, 0.12f, far)
        var shx = 0f
        var shy = 0f
        if (shakeAmp > 0.001f) {
            val tt = (System.nanoTime() / 1000000L % 100000L).toFloat() * 0.001f
            shx = Math.sin((tt * 63f).toDouble()).toFloat() * shakeAmp * 0.05f
            shy = Math.cos((tt * 71f).toDouble()).toFloat() * shakeAmp * 0.05f
            shakeAmp = Math.max(0f, shakeAmp - dt.toFloat() * 1.8f)
        }
        Matrix.setLookAtM(view, 0, ex, ey, ez, ex + fx + shx, ey + fy + shy, ez + fz + shx * 0.5f, 0f, 1f, 0f)
        Matrix.multiplyMM(vp, 0, proj, 0, view, 0)
        frustum.update(vp)

        if (swing > 0f) swing = Math.max(0f, swing - dt.toFloat() * 3.5f)
        if (atkCd > 0f) atkCd -= dt.toFloat()
        bkIdle += dt.toFloat()
        if (bkIdle > 1.2f) bkProg = 0f
        val pe = playerEnt
        if (pe != null) {
            pe.x = player.x
            pe.y = player.y
            pe.z = player.z
            pe.yaw = player.yaw
            val mv = Math.sqrt((joyX * joyX + joyY * joyY).toDouble()).toFloat().coerceIn(0f, 1f)
            val want = if (mv > 0.1f && !dead) mv else 0f
            pe.move += (want - pe.move) * Math.min(1f, 10f * dt.toFloat())
            pe.walk += dt.toFloat() * 8f * pe.move
            pe.life += dt.toFloat()
            if (pe.hurt > 0f) pe.hurt -= dt.toFloat()
        }

        // what the player looks at (for the outline and for breaking / placing)
        aimX = ex.toDouble()
        aimY = ey.toDouble()
        aimZ = ez.toDouble()
        aimFx = fx.toDouble()
        aimFy = fy.toDouble()
        aimFz = fz.toDouble()

        // The ray of the target: the crosshair, or the point of the screen a finger rests on.
        var tfx = aimFx
        var tfy = aimFy
        var tfz = aimFz
        val asx = aimSx
        val asy = aimSy
        if (asx >= 0f && asy >= 0f && !dead) {
            unIn[0] = asx / viewW.toFloat() * 2f - 1f
            unIn[1] = 1f - asy / viewH.toFloat() * 2f
            unIn[2] = 0.9f
            unIn[3] = 1f
            Matrix.invertM(invVp, 0, vp, 0)
            Matrix.multiplyMV(unOut, 0, invVp, 0, unIn, 0)
            val uw = unOut[3]
            if (uw != 0f) {
                val qx = (unOut[0] / uw).toDouble() - aimX
                val qy = (unOut[1] / uw).toDouble() - aimY
                val qz = (unOut[2] / uw).toDouble() - aimZ
                val ql = Math.sqrt(qx * qx + qy * qy + qz * qz)
                if (ql > 1e-6) {
                    tfx = qx / ql
                    tfy = qy / ql
                    tfz = qz / ql
                }
            }
        }
        target = raycast(aimX, aimY, aimZ, tfx, tfy, tfz, 6.0 + back)

        // a creature under the target ray (and in front of any block behind it) is what a tap hits
        val ent = creatures.pick(ex.toDouble(), ey.toDouble(), ez.toDouble(), tfx, tfy, tfz, Items.reach(inv.held()) + back)
        var entFront = ent != null
        val tg0 = target
        if (ent != null && tg0 != null) {
            val bdx = tg0[0] + 0.5 - ex
            val bdy = tg0[1] + 0.5 - ey
            val bdz = tg0[2] + 0.5 - ez
            val bd = Math.sqrt(bdx * bdx + bdy * bdy + bdz * bdz) - 0.5
            if (creatures.pickT > bd) entFront = false
        }
        targetEntity = if (entFront) ent else null
        if (frame % 6 == 0) {
            val te = targetEntity
            targetInfo = if (te == null) breakText() else te.type.name + "  " + Math.ceil(te.hp.toDouble()).toInt() + "/" + te.type.hp.toInt()
        }

        // hold a finger on the screen to repeat the action
        if (holdAction) {
            holdTimer -= dt.toFloat()
            if (holdTimer <= 0f) {
                holdTimer = holdInterval
                tap()
            }
        } else {
            holdTimer = 0f
        }

        // the build button held down places blocks again and again
        if (placeHeld && !dead) {
            placeTimer -= dt.toFloat()
            if (placeTimer <= 0f) {
                placeTimer = 0.25f
                place()
            }
        } else {
            placeTimer = 0.45f
        }

        val underLava = player.headInLava
        val under = player.headInWater || underLava
        val fogC: FloatArray
        val fogS: Float
        val fogE: Float
        val bright: Float
        if (under) {
            if (underLava) {
                fogTmp[0] = 0.85f
                fogTmp[1] = 0.28f
                fogTmp[2] = 0.04f
                fogS = 0f
                fogE = 7f
                bright = 0.9f
            } else {
                val k = 0.25f + 0.75f * sky.daylight
                fogTmp[0] = fogUnder[0] * k
                fogTmp[1] = fogUnder[1] * k
                fogTmp[2] = fogUnder[2] * k
                fogS = 0f
                fogE = 24f
                bright = 0.10f
            }
            fogC = fogTmp
        } else {
            fogC = sky.horizon
            val fe = r * CS - 8f
            fogS = fe * 0.5f
            fogE = fe
            bright = 0.06f + 0.04f * sky.daylight
        }
        GLES20.glClearColor(fogC[0], fogC[1], fogC[2], 1f)
        GLES20.glDepthMask(true)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        val shaderTime = (simTime % 3600.0).toFloat()
        val wp = world3d
        val wt = water3d
        if (wp == null || wt == null || wp.id == 0) return

        // ---- opaque world ----
        GLES20.glUseProgram(wp.id)
        worldUniforms(wp, ex, ey, ez, shaderTime, fogC, fogS, fogE, bright)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glUniform1i(wp.u("uTex"), 0)
        setAttribs(4)

        val uOff = wp.u("uOff")
        val maxD = (r + 1) * CS.toFloat()
        waterList.clear()
        for (c in world.chunks.values) {
            if (c.vertCount == 0 && c.wVertCount == 0) continue
            val ox = c.cx * CS
            val oz = c.cz * CS
            val ddx = ox + CS / 2f - ex
            val ddz = oz + CS / 2f - ez
            val d2 = ddx * ddx + ddz * ddz
            if (d2 > maxD * maxD) continue
            if (!frustum.box(ox.toFloat(), 0f, oz.toFloat(), (ox + CS).toFloat(), CH.toFloat(), (oz + CS).toFloat())) continue
            c.d2 = d2
            if (c.vertCount > 0 && c.vbo != 0) {
                GLES20.glUniform3f(uOff, ox.toFloat(), 0f, oz.toFloat())
                pointers(c.vbo)
                GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, c.vertCount)
            }
            if (c.wVertCount > 0 && c.wvbo != 0) waterList.add(c)
        }

        // ---- break particles ----
        if (particles.count > 0) {
            val ox = floorI(player.x)
            val oz = floorI(player.z)
            val pb = VertexBuf()
            particles.build(pb, world, ox, oz, player.yaw)
            if (pb.count > 0) {
                GLES20.glUniform3f(uOff, ox.toFloat(), 0f, oz.toFloat())
                val bytes = pb.bytes()
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, partVbo)
                GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, bytes.size, ByteBuffer.wrap(bytes), GLES20.GL_DYNAMIC_DRAW)
                pointers(partVbo)
                GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, pb.count)
            }
        }

        // ---- creatures (animals and dinosaurs) ----
        val showSelf = thirdPerson && playerEnt != null
        if (creatures.list.isNotEmpty() || showSelf) {
            val cox = floorI(player.x)
            val coz = floorI(player.z)
            val md = Math.max(40f, Math.min(100f, (r + 1) * CS.toFloat()))
            creatures.build(entBuf, cox, coz, frustum, ex, ez, md)
            val pe2 = playerEnt
            if (showSelf && pe2 != null) creatures.emitOne(entBuf, pe2, cox, coz)
            if (entBuf.count > 0) {
                GLES20.glUniform1f(wp.u("uScale"), 1f / 256f)
                GLES20.glUniform3f(uOff, cox.toFloat(), 0f, coz.toFloat())
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, entVbo)
                GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, entBuf.size(), entBuf.view(), GLES20.GL_DYNAMIC_DRAW)
                pointers(entVbo)
                GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, entBuf.count)
                GLES20.glUniform1f(wp.u("uScale"), 0.0625f)
            }
        }

        // ---- sky (only where nothing was drawn: depth is exactly 1) ----
        val sp = skyProg
        if (!under && sp != null && sp.id != 0) {
            Matrix.invertM(invVp, 0, vp, 0)
            GLES20.glUseProgram(sp.id)
            GLES20.glDepthMask(false)
            GLES20.glUniformMatrix4fv(sp.u("uInvVP"), 1, false, invVp, 0)
            GLES20.glUniform3f(sp.u("uCam"), ex, ey, ez)
            GLES20.glUniform3f(sp.u("uSunDir"), sky.sunDir[0], sky.sunDir[1], sky.sunDir[2])
            GLES20.glUniform3f(sp.u("uHorizon"), sky.horizon[0], sky.horizon[1], sky.horizon[2])
            GLES20.glUniform3f(sp.u("uZenith"), sky.zenith[0], sky.zenith[1], sky.zenith[2])
            GLES20.glUniform3f(sp.u("uCloudCol"), sky.cloud[0], sky.cloud[1], sky.cloud[2])
            val cx = ((player.x * 0.012 + simTime * 0.02) % 1000.0).toFloat()
            val cz = ((player.z * 0.012) % 1000.0).toFloat()
            GLES20.glUniform2f(sp.u("uCloud"), cx, cz)
            GLES20.glUniform1f(sp.u("uCloudH"), CLOUD_H)
            GLES20.glUniform1f(sp.u("uNight"), sky.night)
            GLES20.glUniform1f(sp.u("uTime"), shaderTime)
            setAttribs(1)
            GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, quadVbo)
            GLES20.glVertexAttribPointer(0, 2, GLES20.GL_FLOAT, false, 8, 0)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
            GLES20.glDepthMask(true)
        }

        // ---- water (transparent, far to near) ----
        if (waterList.isNotEmpty() && wt.id != 0) {
            waterList.sortWith(waterCmp)
            GLES20.glUseProgram(wt.id)
            worldUniforms(wt, ex, ey, ez, shaderTime, fogC, fogS, fogE, bright)
            GLES20.glUniform3f(wt.u("uCamF"), ex, ey, ez)
            GLES20.glUniform1f(wt.u("uTimeF"), shaderTime)
            GLES20.glUniform3f(wt.u("uSkyRefl"), sky.horizon[0], sky.horizon[1], sky.horizon[2])
            setAttribs(4)
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            GLES20.glDepthMask(false)
            val wOff = wt.u("uOff")
            for (c in waterList) {
                GLES20.glUniform3f(wOff, (c.cx * CS).toFloat(), 0f, (c.cz * CS).toFloat())
                pointers(c.wvbo)
                GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, c.wVertCount)
            }
            GLES20.glDepthMask(true)
            GLES20.glDisable(GLES20.GL_BLEND)
        }

        // ---- block outline and under water tint ----
        val fp = flatProg
        if (fp != null && fp.id != 0) {
            val tg = target
            GLES20.glUseProgram(fp.id)
            setAttribs(1)
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            if (tg != null && targetEntity == null) {
                val lines = outlineVerts(tg[0], tg[1], tg[2])
                GLES20.glUniformMatrix4fv(fp.u("uVP"), 1, false, vp, 0)
                val bf = breakFraction(tg)
                GLES20.glUniform4f(fp.u("uColor"), bf, 0f, 0f, 0.65f + 0.3f * bf)
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, lineVbo)
                GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, lines.size * 4, FloatBuffer.wrap(lines), GLES20.GL_DYNAMIC_DRAW)
                GLES20.glVertexAttribPointer(0, 3, GLES20.GL_FLOAT, false, 12, 0)
                GLES20.glLineWidth(3f)
                GLES20.glDrawArrays(GLES20.GL_LINES, 0, 24)
            }
            if (under) {
                GLES20.glDisable(GLES20.GL_DEPTH_TEST)
                GLES20.glUniformMatrix4fv(fp.u("uVP"), 1, false, ident, 0)
                if (underLava) {
                    GLES20.glUniform4f(fp.u("uColor"), 0.95f, 0.30f, 0.02f, 0.55f)
                } else {
                    GLES20.glUniform4f(fp.u("uColor"), 0.06f, 0.24f, 0.46f, 0.30f)
                }
                GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, quadVbo)
                GLES20.glVertexAttribPointer(0, 2, GLES20.GL_FLOAT, false, 8, 0)
                // the quad has only x, y: attribute size 2 gives z = 0, w = 1 which is on screen
                GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
                GLES20.glEnable(GLES20.GL_DEPTH_TEST)
            }
            GLES20.glDisable(GLES20.GL_BLEND)
        }
        if (!thirdPerson && !dead) drawHand(wp, ex, ey, ez, fx, fy, fz, fogC, bright)
    }

    private fun breakFraction(tg: IntArray): Float {
        if (bkProg <= 0f || tg[0] != bkX || tg[1] != bkY || tg[2] != bkZ) return 0f
        val hard = Items.hardness(world.get(tg[0], tg[1], tg[2]))
        if (hard <= 0f) return 0f
        return Math.min(1f, bkProg / hard)
    }

    private fun breakText(): String {
        val tg = target ?: return ""
        val f = breakFraction(tg)
        if (f <= 0f) return ""
        return Blk.name(world.get(tg[0], tg[1], tg[2])) + "  " + (f * 100f).toInt() + "%"
    }

    /** Writes the 6 faces of a box whose 8 corners are given (1/256 block units, bit 0 = x, bit 1 = y, bit 2 = z). */
    private fun emitBox(buf: VertexBuf, corner: IntArray, tiles: IntArray, sky: Int, bl: Int, tint: Int) {
        for (f in 0 until 6) {
            val tile = tiles[f]
            val tx = (tile and Atlas.MASK) * Atlas.T
            val ty = (tile shr Atlas.SHIFT) * Atlas.T
            val cf = Mesher.CORNER[f]
            val uf = Mesher.CUV[f]
            for (j in 0 until 6) {
                val k = HTRI[j]
                val ci = cf[k * 3] + cf[k * 3 + 1] * 2 + cf[k * 3 + 2] * 4
                val u = ((tx + (if (uf[k * 2] == 1) Atlas.T - 0.04f else 0.04f)) * HUVS + 0.5f).toInt()
                val v = ((ty + (if (uf[k * 2 + 1] == 1) Atlas.T - 0.04f else 0.04f)) * HUVS + 0.5f).toInt()
                buf.vertex(
                    corner[ci * 3], corner[ci * 3 + 1], corner[ci * 3 + 2], u, v,
                    tint, tint, tint, 255, sky, bl, HSHADE[f], 0
                )
            }
        }
    }

    /** The item in the hand, drawn in front of the camera. */
    private fun drawHand(wp: Prog, ex: Float, ey: Float, ez: Float, fx: Float, fy: Float, fz: Float, fogC: FloatArray, bright: Float) {
        val id = inv.held()
        if (id == 0) return
        if (Items.isBlock(id) && !Blk.cross(id)) {
            drawHandBlock(wp, ex, ey, ez, fx, fy, fz, fogC, bright, id)
        } else {
            drawHandItem(wp, ex, ey, ez, fx, fy, fz, fogC, bright, id)
        }
    }

    /**
     * Tools, weapons, food, armor and flowers: a real 3D slab made from the picture (see HeldModel).
     * The item is held at the lower right, upright, and swings down and across when it hits.
     */
    private fun drawHandItem(wp: Prog, ex: Float, ey: Float, ez: Float, fx: Float, fy: Float, fz: Float, fogC: FloatArray, bright: Float, id: Int) {
        val m = HeldModel.get(id)
        if (m.solidCount == 0) return
        val yaw = player.yaw.toDouble()
        val rx = Math.cos(yaw).toFloat()
        val rz = Math.sin(yaw).toFloat()
        val ux = -rz * fy
        val uy = rz * fx - rx * fz
        val uz = rx * fy
        val sw = Math.sin((swing * 3.1415927f).toDouble()).toFloat()

        // pose in view space: a = right, b = up, c = depth (negative is in front of the eye)
        val up = m.upright
        var a = if (up) 0.46f else 0.40f
        var b = if (up) -0.36f else -0.26f
        var c = if (up) -0.82f else -0.80f
        var yawD = if (up) -34f else -25f
        var pitchD = if (up) -6f else 0f
        var leanD = if (up) 8f else 6f
        val pe = playerEnt
        if (pe != null) {
            a += sinF(pe.walk * 0.5f) * 0.012f * pe.move
            b -= Math.abs(cosF(pe.walk * 0.5f)) * 0.014f * pe.move
        }
        if (sw > 0f) {
            if (up) {
                a -= 0.22f * sw
                b += 0.06f * sw
                c -= 0.10f * sw
                yawD += 34f * sw
                pitchD -= 62f * sw
                leanD -= 18f * sw
            } else {
                a -= 0.10f * sw
                b += 0.05f * sw
                c -= 0.12f * sw
                pitchD -= 25f * sw
            }
        }
        // rotation = lean (about the view axis) * pitch (about right) * yaw (about up)
        Matrix.setRotateM(rotA, 0, yawD, 0f, 1f, 0f)
        Matrix.setRotateM(rotB, 0, pitchD, 1f, 0f, 0f)
        Matrix.multiplyMM(rotC, 0, rotB, 0, rotA, 0)
        Matrix.setRotateM(rotA, 0, leanD, 0f, 0f, 1f)
        Matrix.multiplyMM(rotB, 0, rotA, 0, rotC, 0)

        val bs = heldBasis
        bs[0] = ex
        bs[1] = ey
        bs[2] = ez
        bs[3] = ex + rx * a + ux * b - fx * c
        bs[4] = ey + uy * b - fy * c
        bs[5] = ez + rz * a + uz * b - fz * c
        for (k in 0 until 3) {
            val vx = rotB[k * 4]
            val vy = rotB[k * 4 + 1]
            val vz = rotB[k * 4 + 2]
            bs[6 + k * 3] = rx * vx + ux * vy - fx * vz
            bs[7 + k * 3] = uy * vy - fy * vz
            bs[8 + k * 3] = rz * vx + uz * vy - fz * vz
        }
        val l = world.lightAt(floorI(player.x), floorI(player.y + 1.0), floorI(player.z))
        val sky = (l shr 4) * 17
        val bl = (l and 15) * 17
        handBuf.clear()
        HeldModel.emit(handBuf, m, bs, sky, bl)
        if (handBuf.count == 0) return
        GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glUseProgram(wp.id)
        worldUniforms(wp, ex, ey, ez, 0f, fogC, 5000f, 6000f, bright)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, if (Items.isBlock(id)) texId else itemTexId)
        GLES20.glUniform1i(wp.u("uTex"), 0)
        setAttribs(4)
        // finer units than the world (1/4096 block), positions are relative to the eye
        GLES20.glUniform1f(wp.u("uScale"), 1f / 4096f)
        GLES20.glUniform3f(wp.u("uOff"), ex, ey, ez)
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, handVbo)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, handBuf.size(), handBuf.view(), GLES20.GL_DYNAMIC_DRAW)
        pointers(handVbo)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, handBuf.count)
        GLES20.glUniform1f(wp.u("uScale"), 0.0625f)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
    }

    /** A block in the hand: a small cube. */
    private fun drawHandBlock(wp: Prog, ex: Float, ey: Float, ez: Float, fx: Float, fy: Float, fz: Float, fogC: FloatArray, bright: Float, id: Int) {
        val yaw = player.yaw.toDouble()
        val rx = Math.cos(yaw).toFloat()
        val rz = Math.sin(yaw).toFloat()
        val ux = -rz * fy
        val uy = rz * fx - rx * fz
        val uz = rx * fy
        val sw = Math.sin((swing * 3.1415927f).toDouble()).toFloat()
        val px = ex + fx * (0.62f + 0.16f * sw) + rx * 0.34f + ux * (-0.30f - 0.08f * sw)
        val py = ey + fy * (0.62f + 0.16f * sw) + uy * (-0.30f - 0.08f * sw)
        val pz = ez + fz * (0.62f + 0.16f * sw) + rz * 0.34f + uz * (-0.30f - 0.08f * sw)
        val ang = 0.6f - 0.8f * sw
        val ca = Math.cos(ang.toDouble()).toFloat()
        val sa = Math.sin(ang.toDouble()).toFloat()
        // right handed frame: x = right * cos + back * sin, y = up, z = back * cos - right * sin   (back = -forward)
        val xx = rx * ca - fx * sa
        val xy = -fy * sa
        val xz = rz * ca - fz * sa
        val zx = -rx * sa - fx * ca
        val zy = -fy * ca
        val zz = -rz * sa - fz * ca
        val flat = !Items.isBlock(id) || Blk.cross(id)
        val hx = if (flat) 0.17f else 0.115f
        val hy = hx
        val hz = if (flat) 0.012f else 0.115f
        val cox = floorI(player.x)
        val coz = floorI(player.z)
        val c = IntArray(24)
        for (k in 0 until 8) {
            val lx = if ((k and 1) != 0) hx else -hx
            val ly = if ((k and 2) != 0) hy else -hy
            val lz = if ((k and 4) != 0) hz else -hz
            val wx = px + xx * lx + ux * ly + zx * lz
            val wy = py + xy * lx + uy * ly + zy * lz
            val wz = pz + xz * lx + uz * ly + zz * lz
            c[k * 3] = Math.round((wx - cox.toFloat()) * 256f)
            c[k * 3 + 1] = Math.round(wy * 256f)
            c[k * 3 + 2] = Math.round((wz - coz.toFloat()) * 256f)
        }
        val tiles = IntArray(6)
        for (f in 0 until 6) {
            tiles[f] = if (!Items.isBlock(id)) Items.tile(id) else if (Blk.cross(id)) Blk.tile(id, 0) else Blk.tile(id, f)
        }
        val l = world.lightAt(floorI(player.x), floorI(player.y + 1.0), floorI(player.z))
        val sky = (l shr 4) * 17
        val bl = (l and 15) * 17
        handBuf.clear()
        emitBox(handBuf, c, tiles, sky, bl, 128)
        if (handBuf.count == 0) return
        GLES20.glClear(GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glUseProgram(wp.id)
        worldUniforms(wp, ex, ey, ez, 0f, fogC, 5000f, 6000f, bright)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, if (Items.isBlock(id)) texId else itemTexId)
        GLES20.glUniform1i(wp.u("uTex"), 0)
        setAttribs(4)
        GLES20.glUniform1f(wp.u("uScale"), 1f / 256f)
        GLES20.glUniform3f(wp.u("uOff"), cox.toFloat(), 0f, coz.toFloat())
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, handVbo)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, handBuf.size(), handBuf.view(), GLES20.GL_DYNAMIC_DRAW)
        pointers(handVbo)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, handBuf.count)
        GLES20.glUniform1f(wp.u("uScale"), 0.0625f)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
    }

    private fun outlineVerts(x: Int, y: Int, z: Int): FloatArray {
        val e = 0.004f
        val x0 = x - e
        val x1 = x + 1 + e
        val y0 = y - e
        val y1 = y + 1 + e
        val z0 = z - e
        val z1 = z + 1 + e
        val out = FloatArray(72)
        for (i in 0 until 24) {
            val ci = EDGES[i]
            out[i * 3] = if ((ci and 1) != 0) x1 else x0
            out[i * 3 + 1] = if ((ci and 2) != 0) y1 else y0
            out[i * 3 + 2] = if ((ci and 4) != 0) z1 else z0
        }
        return out
    }

    // ---------- health, damage, death ----------

    private fun handleHealth(dt: Float) {
        val p = player
        if (creative) {
            p.pendingDamage = 0f
            if (p.health < p.maxHealth) p.health = p.maxHealth
            return
        }
        if (dead) {
            p.pendingDamage = 0f
            return
        }
        if (p.pendingDamage > 0f) {
            val d = p.pendingDamage
            p.pendingDamage = 0f
            applyDamage(d)
        }
        if (!dead) {
            if (p.regenDelay > 0f) {
                p.regenDelay -= dt
            } else if (p.health < p.maxHealth) {
                p.health = Math.min(p.maxHealth, p.health + dt * 0.25f)
            }
            val shown = Math.ceil(p.health.toDouble()).toInt()
            if (shown != shownHealth) {
                shownHealth = shown
                listener?.onHealth(p.health, false)
            }
        }
    }

    private fun applyDamage(a: Float) {
        if (creative || dead) return
        val p = player
        var dmg = a
        val def = inv.defense()
        if (def > 0) {
            dmg = a * (1f - Math.min(0.84f, def * 0.04f))
            wearArmor()
        }
        if (Items.isShield(inv.held())) {
            dmg *= Items.shieldPass(inv.held())
            sfx.playEquip()
            useItem(3)
        }
        playerEnt?.hurt = 0.4f
        p.health -= dmg
        p.regenDelay = 6f
        sfx.playHurt()
        if (p.health <= 0f) {
            p.health = 0f
            dead = true
            listener?.onHealth(0f, true)
            listener?.onDeath()
        } else {
            shownHealth = Math.ceil(p.health.toDouble()).toInt()
            listener?.onHealth(p.health, true)
        }
    }

    /** Called from the screen thread through queueEvent. */
    fun respawn() {
        player.health = player.maxHealth
        player.pendingDamage = 0f
        player.regenDelay = 0f
        player.spawn()
        dead = false
        shownHealth = -1
        creatures.clear()
        listener?.onHealth(player.health, false)
    }

    /** Switch between survival and creative mode. */
    @JvmName("applyCreativeMode")
    fun setCreative(c: Boolean) {
        creative = c
        shownHealth = -1
        if (c) player.health = player.maxHealth else player.flying = false
        listener?.onHealth(player.health, false)
    }

    override fun hurtPlayer(amount: Float, fromX: Double, fromZ: Double) {
        if (creative || dead) return
        val mul = if (creatures.difficulty == 2) 1.5f else 1f
        player.knock(fromX, fromZ, 6.0 * (1.0 - inv.kbResist().toDouble()))
        shakeAmp = Math.max(shakeAmp, 0.5f)
        applyDamage(amount * mul)
    }

    override fun shake(power: Float) {
        if (power > shakeAmp) shakeAmp = Math.min(1f, power)
    }

    override fun creatureKilled(e: Entity) {
        val heal = Math.min(8f, 2f + e.type.hp * 0.2f)
        sfx.playEat()
        if (creative) {
            listener?.onMessage(e.type.name)
            return
        }
        dropLoot(e)
        if (player.health < player.maxHealth) {
            player.health = Math.min(player.maxHealth, player.health + heal)
            shownHealth = Math.ceil(player.health.toDouble()).toInt()
            listener?.onHealth(player.health, false)
        }
        listener?.onMessage(e.type.name + "  +" + heal.toInt() + " ♥")
    }

    private fun isAnimal(key: String): Boolean =
        key == "PIG" || key == "COW" || key == "SHEEP" || key == "CHICKEN" || key == "RABBIT" || key == "DEER" || key == "HORSE" || key == "WOLF"

    private fun dropLoot(e: Entity) {
        val t = e.type
        val hp = t.hp
        var meat = 1 + (hp / 25f).toInt() + rnd.nextInt(2)
        if (t.key == "CHICKEN" || t.key == "RABBIT") meat = 1
        addLoot(Items.RAW_MEAT, meat)
        if (t.key != "CHICKEN") addLoot(Items.HIDE, rnd.nextInt(2) + (if (hp > 20f) 2 else 0))
        if (t.key == "SHEEP") addLoot(Blk.WOOL_WHITE, 1 + rnd.nextInt(2))
        if (t.key == "CHICKEN" || t.key == "PTERO") addLoot(Items.FEATHER, 1 + rnd.nextInt(2))
        if (!isAnimal(t.key)) {
            addLoot(Items.BONE, rnd.nextInt(2) + (if (hp > 40f) 2 else 0))
            if (hp > 25f && rnd.nextFloat() < 0.55f) addLoot(Items.SCALE, 1 + rnd.nextInt(2))
            if (t.mode == Creatures.MODE_HOSTILE || t.key == "TRIC" || t.key == "STEGO") {
                if (rnd.nextFloat() < 0.6f) addLoot(Items.TOOTH, 1 + (if (hp > 40f) rnd.nextInt(3) else 0))
            }
            if (t.key == "RAPTOR" || t.key == "DILO" || t.key == "ALLO" || t.key == "CARNO" || t.key == "SPINO" || t.key == "TREX") {
                if (rnd.nextFloat() < 0.65f) addLoot(Items.CLAW, 1 + rnd.nextInt(2))
            }
        }
    }

    override fun burst(x: Float, y: Float, z: Float, tile: Int, count: Int) {
        particles.burstTile(x, y, z, 1.0f, tile, count)
    }

    // ---------- break / place blocks (render thread) ----------

    private fun useItem(n: Int) {
        val h = inv.held()
        if (h == 0 || !Items.hasDurability(h) || Items.isArmor(h)) return
        val sl = inv.selected
        inv.slots.durs[sl] -= n
        if (inv.slots.durs[sl] <= 0) {
            inv.slots.clear(sl)
            sfx.playToolBreak()
            listener?.onMessage(Items.name(h) + " انكسر")
        }
    }

    private fun addLoot(id: Int, n: Int) {
        if (n <= 0) return
        val left = inv.slots.add(id, n, 0)
        sfx.playPickup()
        if (left > 0) listener?.onMessage("الحقيبة ممتلئة")
    }

    private fun wearArmor() {
        for (i in 0 until 4) {
            if (inv.armor.empty(i)) continue
            inv.armor.durs[i] -= 1
            if (inv.armor.durs[i] <= 0) {
                listener?.onMessage(Items.name(inv.armor.ids[i]) + " انكسر")
                inv.armor.clear(i)
            }
        }
    }

    private fun eat(held: Int): Boolean {
        val heal = Items.foodHeal(held)
        if (heal <= 0f || creative) return false
        if (player.health >= player.maxHealth) {
            listener?.onMessage("الصحة كاملة")
            return true
        }
        player.health = Math.min(player.maxHealth, player.health + heal)
        inv.slots.takeOne(inv.selected)
        sfx.playEat()
        if (held == Items.GOLD_APPLE) sfx.playHeal()
        shownHealth = Math.ceil(player.health.toDouble()).toInt()
        listener?.onHealth(player.health, false)
        return true
    }

    /** The strongest arrow in the backpack, or 0 when there is none. */
    private fun pickArrow(): Int {
        if (inv.slots.count(Items.DIAMOND_ARROW) > 0) return Items.DIAMOND_ARROW
        if (inv.slots.count(Items.IRON_ARROW) > 0) return Items.IRON_ARROW
        if (inv.slots.count(Items.ARROW) > 0) return Items.ARROW
        return 0
    }

    private fun shoot(held: Int) {
        if (atkCd > 0f) return
        val arrow = pickArrow()
        if (!creative && arrow == 0) {
            listener?.onMessage("لا توجد أسهم")
            atkCd = 0.4f
            return
        }
        val cross = Items.isCrossbow(held)
        atkCd = Items.shotCooldown(held)
        if (!creative) {
            inv.slots.remove(arrow, 1)
            useItem(1)
        }
        if (cross) sfx.playCrossbow() else sfx.playBow()
        swing = 1f
        val dmg = Items.shotDamage(held) + (if (creative) 0f else Items.arrowBonus(arrow))
        val range = Items.shotRange(held)
        val ent = creatures.pick(aimX, aimY, aimZ, aimFx, aimFy, aimFz, range)
        val et = creatures.pickT
        var blockT = range
        val bh = raycast(aimX, aimY, aimZ, aimFx, aimFy, aimFz, range)
        if (bh != null) {
            val ddx = bh[0] + 0.5 - aimX
            val ddy = bh[1] + 0.5 - aimY
            val ddz = bh[2] + 0.5 - aimZ
            blockT = Math.sqrt(ddx * ddx + ddy * ddy + ddz * ddz) - 0.5
        }
        val hitDist = if (ent != null && et <= blockT) et else blockT
        // a thin trail of sparks along the flight
        var d = 1.5
        val spark = Blk.tile(Blk.GLOW, 2)
        while (d < hitDist && d < 30.0) {
            particles.burstTile((aimX + aimFx * d).toFloat(), (aimY + aimFy * d - 0.15).toFloat(), (aimZ + aimFz * d).toFloat(), 0.04f, spark, 1)
            d += 2.5
        }
        if (ent != null && et <= blockT) {
            creatures.hit(ent, dmg, player.x, player.z, this, 1.2f)
            sfx.playHit()
        } else if (bh != null) {
            particles.burst(bh[0], bh[1], bh[2], world.get(bh[0], bh[1], bh[2]))
            sfx.playDig(Items.material(world.get(bh[0], bh[1], bh[2])))
        }
    }

    /**
     * The build button: eats the food in the hand, opens a table / furnace / chest, or places the block in the hand
     * on the face of the block that is the target.
     */
    fun place() {
        if (dead) return
        val held = inv.held()
        swing = 1f
        if (Items.isMelee(held)) sfx.playSwing()
        if (eat(held)) return
        val hit = target ?: return
        val at = world.get(hit[0], hit[1], hit[2])
        if (at == Blk.CRAFTING_TABLE || at == Blk.FURNACE || at == Blk.CHEST) {
            listener?.onStation(at, hit[0], hit[1], hit[2])
            return
        }
        if (!Items.isBlock(held)) return
        val bx = hit[0] + hit[3]
        val by = hit[1] + hit[4]
        val bz = hit[2] + hit[5]
        if (by < 0 || by >= CH) return
        val old = world.get(bx, by, bz)
        val replaceable = old == Blk.AIR || old == Blk.WATER || old == Blk.LAVA || Blk.cross(old)
        if (!replaceable) return
        if (Blk.solid(held) && player.overlapsBlock(bx, by, bz)) return
        world.set(bx, by, bz, held)
        if (!creative) inv.slots.takeOne(inv.selected)
        sfx.playDig(Items.material(held))
    }

    /** A tap (or a finger held on the screen): hit the creature under the finger, or dig the block under it. */
    fun tap() {
        if (dead) return
        val held = inv.held()
        if (Items.isRanged(held)) {
            shoot(held)
            return
        }
        val te = targetEntity
        if (te != null) {
            if (atkCd > 0f) return
            atkCd = Items.cooldown(held)
            swing = 1f
            if (Items.isMelee(held)) sfx.playSwing()
            var dmg = if (creative) 6f else Items.attack(held)
            val crit = !player.onGround && player.vy < -1.0 && !player.inWater
            if (crit) dmg *= Items.critMul(held)
            creatures.hit(te, dmg, player.x, player.z, this, Items.knockback(held))
            if (crit) {
                particles.burstTile(te.x.toFloat(), (te.y + te.type.h * 0.6).toFloat(), te.z.toFloat(), 0.5f, Blk.tile(Blk.GLOW, 2), 8)
            }
            sfx.playHit()
            if (!creative) useItem(1)
            return
        }
        swing = 1f
        if (Items.isMelee(held)) sfx.playSwing()
        val hit = target
        if (hit == null) {
            eat(held)
            return
        }
        val at = world.get(hit[0], hit[1], hit[2])
        // ---- break ----
        if (hit[1] <= 0 || at == Blk.BEDROCK) return
        if (creative) {
            world.set(hit[0], hit[1], hit[2], Blk.AIR)
            particles.burst(hit[0], hit[1], hit[2], at)
            sfx.playBreakMat(Items.material(at))
            return
        }
        val hard = Items.hardness(at)
        if (hard < 0f) return
        if (hit[0] != bkX || hit[1] != bkY || hit[2] != bkZ) {
            bkX = hit[0]
            bkY = hit[1]
            bkZ = hit[2]
            bkProg = 0f
        }
        bkIdle = 0f
        bkProg += Items.breakPower(held, at)
        sfx.playDig(Items.material(at))
        particles.burstTile(hit[0] + 0.5f, hit[1] + 0.5f, hit[2] + 0.5f, 1.0f, Blk.tile(at, 2), 3)
        if (bkProg >= hard) {
            bkProg = 0f
            val ok = Items.canHarvest(held, at)
            world.set(hit[0], hit[1], hit[2], Blk.AIR)
            particles.burst(hit[0], hit[1], hit[2], at)
            sfx.playBreakMat(Items.material(at))
            if (at == Blk.CHEST) {
                val ck = chestKey(hit[0], hit[1], hit[2])
                val cs = chests.remove(ck)
                if (cs != null) {
                    for (i in 0 until cs.size) {
                        if (!cs.empty(i)) addLoot(cs.ids[i], cs.counts[i])
                    }
                }
            }
            val did = Items.dropId(at, ok, rnd.nextFloat(), held)
            if (did != 0) addLoot(did, Items.dropCount(at, rnd.nextFloat()))
            useItem(1)
        }
    }

    /** Voxel ray walk. Returns x, y, z of the block hit and the normal of the face that was hit. */
    private fun raycast(
        ox: Double, oy: Double, oz: Double,
        dx: Double, dy: Double, dz: Double, maxD: Double
    ): IntArray? {
        var x = floorI(ox)
        var y = floorI(oy)
        var z = floorI(oz)
        val sx = if (dx > 0) 1 else -1
        val sy = if (dy > 0) 1 else -1
        val sz = if (dz > 0) 1 else -1
        val inf = 1e30
        val tdx = if (dx != 0.0) Math.abs(1.0 / dx) else inf
        val tdy = if (dy != 0.0) Math.abs(1.0 / dy) else inf
        val tdz = if (dz != 0.0) Math.abs(1.0 / dz) else inf
        var tmx = if (dx > 0) (x + 1 - ox) / dx else if (dx < 0) (ox - x) / (-dx) else inf
        var tmy = if (dy > 0) (y + 1 - oy) / dy else if (dy < 0) (oy - y) / (-dy) else inf
        var tmz = if (dz > 0) (z + 1 - oz) / dz else if (dz < 0) (oz - z) / (-dz) else inf
        var nx = 0
        var ny = 0
        var nz = 0
        var t = 0.0
        while (t <= maxD) {
            if ((nx != 0 || ny != 0 || nz != 0) && Blk.targetable(world.get(x, y, z))) {
                return intArrayOf(x, y, z, nx, ny, nz)
            }
            if (tmx < tmy && tmx < tmz) {
                t = tmx
                tmx += tdx
                x += sx
                nx = -sx
                ny = 0
                nz = 0
            } else if (tmy < tmz) {
                t = tmy
                tmy += tdy
                y += sy
                nx = 0
                ny = -sy
                nz = 0
            } else {
                t = tmz
                tmz += tdz
                z += sz
                nx = 0
                ny = 0
                nz = -sz
            }
        }
        return null
    }
}
