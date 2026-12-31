package com.byravim.roam.ui

import android.content.Context
import android.graphics.SurfaceTexture
import android.opengl.EGL14.*
import android.opengl.GLES20.*
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.util.Log
import android.view.TextureView
import java.io.DataInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.ShortBuffer
import java.util.zip.GZIPInputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The bundled raster: one country index per pixel, and the two-letter code of each index. */
class EarthRaster private constructor(private val names: List<String>, private val pixels: ByteArray) {
    fun codeAt(pixel: Int): String = names[pixels[pixel].toInt() and 255]

    /** Countries too small to see on the whole globe, which get a dot. Absent ones count too. */
    val tiny: Set<String> by lazy {
        val counts = IntArray(256)
        for (p in pixels) counts[p.toInt() and 255]++
        names.filterIndexedTo(HashSet()) { i, _ -> counts[i] < 60 } + setOf("BV", "GI", "MC", "UM")
    }

    fun texture(visited: Set<String>, planned: Set<String>): ShortBuffer {
        val fill = ShortArray(256) { i ->
            when {
                i == 0 || i >= names.size -> 0
                names[i] in visited -> VISITED
                names[i] in planned -> PLANNED
                else -> LAND
            }.toShort()
        }
        fill[0] = 0
        val out = ByteBuffer.allocateDirect(pixels.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer()
        val row = ShortArray(WIDTH)
        for (y in 0 until HEIGHT) {
            for (x in 0 until WIDTH) {
                val at = y * WIDTH + x
                val id = pixels[at]
                val color = fill[id.toInt() and 255].toInt()
                val right = if (x < WIDTH - 1) pixels[at + 1] else id
                val below = if (y < HEIGHT - 1) pixels[at + WIDTH] else id
                val edge = id != SEA && ((right != id && right != SEA) || (below != id && below != SEA))
                // On a border only the land channel drops, so the fill beside it stays clean.
                row[x] = (if (edge) (color and 0x07FF) or (16 shl 11) else color).toShort()
            }
            out.put(row)
        }
        out.position(0)
        return out
    }

    companion object {
        const val WIDTH = 4096
        const val HEIGHT = 2048
        private const val SEA: Byte = 0
        private const val LAND = 31 shl 11
        private const val VISITED = LAND or (63 shl 5)
        private const val PLANNED = LAND or 31

        @Volatile private var loaded: EarthRaster? = null

        /** Slow the first time. Call it off the main thread. */
        fun get(context: Context): EarthRaster = loaded ?: synchronized(this) {
            loaded ?: DataInputStream(GZIPInputStream(context.assets.open("earth.dat").buffered(), 64 * 1024)).use { input ->
                val header = ByteArray(512).also(input::readFully)
                val pixels = ByteArray(WIDTH * HEIGHT).also(input::readFully)
                EarthRaster(String(header, Charsets.US_ASCII).chunked(2), pixels)
            }.also { loaded = it }
        }
    }
}

/** What to draw. [middleY] is how far the globe's centre sits above the view's, in pixels. */
data class GlobeFrame(val camera: Camera, val radius: Float, val middleY: Float, val dp: Float)

/** Draws the globe on its own thread, with the page showing through around it. */
class GlobeView(context: Context, private val unavailable: () -> Unit) : TextureView(context), TextureView.SurfaceTextureListener {
    private var worker: Handler? = null
    @Volatile private var scene: Scene? = null
    @Volatile private var frame: GlobeFrame? = null
    @Volatile private var fills: Pair<Set<String>, Set<String>> = emptySet<String>() to emptySet()

    init {
        isOpaque = false
        surfaceTextureListener = this
    }

    fun show(next: GlobeFrame, visited: Set<String>, planned: Set<String>) {
        frame = next
        fills = visited to planned
        request()
    }

    private fun request() {
        worker?.run {
            removeCallbacks(draw)
            post(draw)
        }
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        // The superclass may call this before the fields above exist.
        if (visibility == VISIBLE && worker != null) request()
    }

    private val draw = Runnable {
        val current = scene ?: return@Runnable
        val what = frame ?: return@Runnable
        if (Looper.myLooper() !== current.looper) return@Runnable
        try {
            current.draw(what, fills)
        } catch (failure: Exception) {
            Log.w("Roam", "Globe unavailable", failure)
            post { if (scene === current && isAttachedToWindow) unavailable() }
        }
    }

    override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) {
        val thread = HandlerThread("Globe").apply { start() }
        scene = Scene(context.applicationContext, texture, thread.looper)
        worker = Handler(thread.looper)
        request()
    }

    override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) = request()
    override fun onSurfaceTextureUpdated(texture: SurfaceTexture) = Unit

    override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
        val handler = worker ?: return true
        val ending = scene
        scene = null
        worker = null
        handler.removeCallbacks(draw)
        handler.post {
            ending?.release()
            texture.release()
            handler.looper.quit()
        }
        return false
    }
}

private class Scene(private val context: Context, private val texture: SurfaceTexture, val looper: Looper) {
    private var display = EGL_NO_DISPLAY
    private var surface = EGL_NO_SURFACE
    private var egl = EGL_NO_CONTEXT
    private var program = 0
    private var painted: Pair<Set<String>, Set<String>>? = null
    private val quad = ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
        put(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f))
        position(0)
    }

    private fun initialize() {
        display = eglGetDisplay(EGL_DEFAULT_DISPLAY)
        check(eglInitialize(display, null, 0, null, 0))
        val attributes = intArrayOf(
            EGL_RENDERABLE_TYPE, EGL_OPENGL_ES2_BIT, EGL_SURFACE_TYPE, EGL_WINDOW_BIT,
            EGL_RED_SIZE, 8, EGL_GREEN_SIZE, 8, EGL_BLUE_SIZE, 8, EGL_ALPHA_SIZE, 8, EGL_NONE,
        )
        val configs = arrayOfNulls<android.opengl.EGLConfig>(1)
        val count = IntArray(1)
        check(eglChooseConfig(display, attributes, 0, configs, 0, 1, count, 0) && count[0] > 0)
        egl = eglCreateContext(display, configs[0], EGL_NO_CONTEXT, intArrayOf(EGL_CONTEXT_CLIENT_VERSION, 2, EGL_NONE), 0)
        check(egl != EGL_NO_CONTEXT)
        surface = eglCreateWindowSurface(display, configs[0], texture, intArrayOf(EGL_NONE), 0)
        check(surface != EGL_NO_SURFACE && eglMakeCurrent(display, surface, surface, egl))
        glGetIntegerv(GL_MAX_TEXTURE_SIZE, count, 0)
        check(count[0] >= EarthRaster.WIDTH)
        compile()
    }

    private fun compile() {
        program = glCreateProgram()
        fun attach(type: Int, source: String) {
            val shader = glCreateShader(type)
            glShaderSource(shader, source)
            glCompileShader(shader)
            val ok = IntArray(1)
            glGetShaderiv(shader, GL_COMPILE_STATUS, ok, 0)
            check(ok[0] == GL_TRUE) { glGetShaderInfoLog(shader) }
            glAttachShader(program, shader)
            glDeleteShader(shader)
        }
        attach(GL_VERTEX_SHADER, GlobeVertex)
        attach(GL_FRAGMENT_SHADER, GlobeFragment)
        glBindAttribLocation(program, 0, "p")
        glLinkProgram(program)
        val linked = IntArray(1)
        glGetProgramiv(program, GL_LINK_STATUS, linked, 0)
        check(linked[0] == GL_TRUE) { glGetProgramInfoLog(program) }
        glUseProgram(program)
        glEnableVertexAttribArray(0)
        glVertexAttribPointer(0, 2, GL_FLOAT, false, 0, quad)
        val id = IntArray(1)
        glGenTextures(1, id, 0)
        glBindTexture(GL_TEXTURE_2D, id[0])
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_REPEAT)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE)
    }

    private fun paint(fills: Pair<Set<String>, Set<String>>) {
        if (painted == fills) return
        val pixels = EarthRaster.get(context).texture(fills.first, fills.second)
        glPixelStorei(GL_UNPACK_ALIGNMENT, 2)
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGB, EarthRaster.WIDTH, EarthRaster.HEIGHT, 0, GL_RGB, GL_UNSIGNED_SHORT_5_6_5, pixels)
        painted = fills
    }

    fun draw(frame: GlobeFrame, fills: Pair<Set<String>, Set<String>>) {
        if (display == EGL_NO_DISPLAY) initialize()
        paint(fills)
        val size = IntArray(2)
        check(eglQuerySurface(display, surface, EGL_WIDTH, size, 0))
        check(eglQuerySurface(display, surface, EGL_HEIGHT, size, 1))
        glViewport(0, 0, size[0], size[1])
        fun at(name: String) = glGetUniformLocation(program, name)
        val tilt = frame.camera.lat * PI / 180
        glUniform2f(at("size"), size[0].toFloat(), size[1].toFloat())
        glUniform2f(at("middle"), 0f, frame.middleY)
        glUniform4f(at("eye"), frame.camera.lon / 360f, sin(tilt).toFloat(), cos(tilt).toFloat(), 0f)
        glUniform1f(at("radius"), frame.radius)
        glUniform1f(at("zoom"), frame.camera.scale)
        glUniform1f(at("dp"), frame.dp)
        glClearColor(0f, 0f, 0f, 0f)
        glClear(GL_COLOR_BUFFER_BIT)
        glDrawArrays(GL_TRIANGLE_STRIP, 0, 4)
        check(glGetError() == GL_NO_ERROR && eglSwapBuffers(display, surface))
    }

    fun release() {
        if (display == EGL_NO_DISPLAY) return
        eglMakeCurrent(display, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT)
        if (surface != EGL_NO_SURFACE) eglDestroySurface(display, surface)
        if (egl != EGL_NO_CONTEXT) eglDestroyContext(display, egl)
        eglTerminate(display)
        eglReleaseThread()
    }
}
