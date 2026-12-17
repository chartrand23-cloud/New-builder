package com.example.render

import android.annotation.SuppressLint
import android.content.Context
import android.opengl.GLSurfaceView
import android.view.MotionEvent
import com.example.game.GameEngine
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

class WorldGLSurfaceView(
    context: Context,
    private val engine: GameEngine
) : GLSurfaceView(context) {

    val worldRenderer: WorldRenderer

    private val density = context.resources.displayMetrics.density
    private val tapSlopPx = 9f * density

    private val pointers = LinkedHashMap<Int, Pair<Float, Float>>()
    private var downX = 0f
    private var downY = 0f
    private var downTime = 0L
    private var moved = false
    private var trackingSingle = false

    private var pinchDist = 0f
    private var pinchAngle = 0f
    private var pinchMidX = 0f
    private var pinchMidY = 0f

    init {
        setEGLContextClientVersion(2)
        preserveEGLContextOnPause = true
        worldRenderer = WorldRenderer(engine)
        setRenderer(worldRenderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val idx = event.actionIndex
        val id = event.getPointerId(idx)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                pointers[id] = event.getX(idx) to event.getY(idx)
                if (pointers.size == 2) {
                    val pts = pointers.values.toList()
                    val a = pts[0]
                    val b = pts[1]
                    pinchDist = hypot(a.first - b.first, a.second - b.second)
                    pinchAngle = atan2(b.second - a.second, b.first - a.first)
                    pinchMidX = (a.first + b.first) * 0.5f
                    pinchMidY = (a.second + b.second) * 0.5f
                    trackingSingle = false
                } else if (pointers.size == 1) {
                    downX = event.getX(idx)
                    downY = event.getY(idx)
                    downTime = System.currentTimeMillis()
                    moved = false
                    trackingSingle = true
                }
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until event.pointerCount) {
                    val pid = event.getPointerId(i)
                    val prev = pointers[pid] ?: continue
                    val nx = event.getX(i)
                    val ny = event.getY(i)
                    val dx = nx - prev.first
                    val dy = ny - prev.second
                    pointers[pid] = nx to ny

                    if (pointers.size == 1 && trackingSingle) {
                        if (hypot(nx - downX, ny - downY) > tapSlopPx) {
                            moved = true
                        }
                        if (moved) {
                            engine.panBy(dx, dy)
                        }
                    }
                }
                if (pointers.size == 2) {
                    val pts = pointers.values.toList()
                    val a = pts[0]
                    val b = pts[1]
                    val nd = hypot(a.first - b.first, a.second - b.second)
                    if (pinchDist > 1f && nd > 1f) {
                        engine.zoomBy(pinchDist / nd)
                    }
                    pinchDist = nd

                    val na = atan2(b.second - a.second, b.first - a.first)
                    var da = na - pinchAngle
                    while (da > PI) da -= (PI * 2).toFloat()
                    while (da < -PI) da += (PI * 2).toFloat()
                    if (abs(da) < 1.2f) {
                        engine.rotateBy(da)
                    }
                    pinchAngle = na

                    val midX = (a.first + b.first) * 0.5f
                    val midY = (a.second + b.second) * 0.5f
                    engine.panBy(midX - pinchMidX, midY - pinchMidY)
                    pinchMidX = midX
                    pinchMidY = midY
                }
                return true
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                val upX = event.getX(idx)
                val upY = event.getY(idx)
                pointers.remove(id)
                if (pointers.size < 2) {
                    pinchDist = 0f
                }
                if (trackingSingle && !moved && System.currentTimeMillis() - downTime < 600L) {
                    worldRenderer.queueTap(upX, upY)
                }
                if (pointers.isEmpty()) {
                    trackingSingle = false
                }
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                pointers.clear()
                trackingSingle = false
                pinchDist = 0f
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
