package com.blockworld.game

import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent

/**
 * Touch controls: a finger on the left part of the screen is a joystick (move).
 * On the right part a finger drags to look around; a short tap hits whatever is under the finger,
 * and holding the finger still on a block digs it (the block under the finger is the target, like in Minecraft).
 * Blocks are placed with the build button, not with the screen.
 */
class GameView(ctx: Context, val gr: GameRenderer) : GLSurfaceView(ctx) {
    var overlay: HudOverlay? = null

    private val density = ctx.resources.displayMetrics.density
    private var moveId = -1
    private var moveX0 = 0f
    private var moveY0 = 0f
    private var lookId = -1
    private var lastX = 0f
    private var lastY = 0f
    private var downTime = 0L
    private var travel = 0f
    private var holding = false

    private val slop: Float = 14f * density

    private val holdRunnable = Runnable {
        if (lookId != -1 && travel < slop) {
            holding = true
            gr.holdAction = true
        }
    }

    init {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 8, 24, 0)
        setRenderer(gr)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    private fun stopMove() {
        moveId = -1
        gr.joyX = 0f
        gr.joyY = 0f
        overlay?.setJoystick(false, 0f, 0f, 0f, 0f)
    }

    private fun stopLook() {
        removeCallbacks(holdRunnable)
        gr.holdAction = false
        holding = false
        lookId = -1
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val i = e.actionIndex
                val id = e.getPointerId(i)
                val x = e.getX(i)
                val y = e.getY(i)
                if (x < width * 0.4f && moveId == -1) {
                    moveId = id
                    moveX0 = x
                    moveY0 = y
                    overlay?.setJoystick(true, x, y, x, y)
                } else if (lookId == -1) {
                    lookId = id
                    lastX = x
                    lastY = y
                    downTime = e.eventTime
                    travel = 0f
                    holding = false
                    gr.setAim(x, y)
                    postDelayed(holdRunnable, 140)
                }
            }
            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until e.pointerCount) {
                    val id = e.getPointerId(i)
                    val x = e.getX(i)
                    val y = e.getY(i)
                    if (id == moveId) {
                        val r = 70f * density
                        var jx = (x - moveX0) / r
                        var jy = -(y - moveY0) / r
                        val len = Math.sqrt((jx * jx + jy * jy).toDouble()).toFloat()
                        if (len > 1f) {
                            jx /= len
                            jy /= len
                        }
                        gr.joyX = jx
                        gr.joyY = jy
                        overlay?.setJoystick(true, moveX0, moveY0, moveX0 + jx * r, moveY0 - jy * r)
                    } else if (id == lookId) {
                        val dx = x - lastX
                        val dy = y - lastY
                        travel += Math.abs(dx) + Math.abs(dy)
                        lastX = x
                        lastY = y
                        if (holding && travel < slop) {
                            // a finger resting on a block while it breaks: keep the view still
                        } else {
                            gr.addLook(dx, dy)
                            if (travel >= slop) {
                                // the finger drags: it looks around, so the crosshair aims again and nothing is dug
                                removeCallbacks(holdRunnable)
                                holding = false
                                gr.holdAction = false
                                gr.clearAim()
                            }
                        }
                    }
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                val id = e.getPointerId(e.actionIndex)
                if (id == moveId) stopMove()
                if (id == lookId) {
                    if (!holding && e.eventTime - downTime < 250 && travel < slop) {
                        // the tap runs on the render thread; it clears the aim afterwards
                        queueEvent {
                            gr.tap()
                            gr.clearAim()
                        }
                    } else {
                        gr.clearAim()
                    }
                    stopLook()
                }
            }
            MotionEvent.ACTION_CANCEL -> {
                stopMove()
                gr.clearAim()
                stopLook()
            }
        }
        return true
    }
}
