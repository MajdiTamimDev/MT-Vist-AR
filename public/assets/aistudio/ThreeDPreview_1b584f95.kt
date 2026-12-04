package com.mt3d.camera

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.os.SystemClock
import android.view.MotionEvent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

/** Lightweight native OpenGL ES 2.0 renderer for a genuine animated 3D primitive preview. */
class ThreeDPreview(context: Context) : GLSurfaceView(context), SensorEventListener {
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val linearAcceleration = sensorManager.getDefaultSensor(Sensor.TYPE_LINEAR_ACCELERATION)
    private val motion = NewtonInteractionEngine()
    private var lastTouchX = 0f
    private var lastTouchY = 0f
    @Volatile private var stereoEnabled = false
    fun applyAction(action: String) { motion.action(action) }
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastTouchX = event.x
                lastTouchY = event.y
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = (event.x - lastTouchX) / width.coerceAtLeast(1) * 2.4f
                val dy = (lastTouchY - event.y) / height.coerceAtLeast(1) * 2.4f
                motion.applyNewtonImpulse(dx.coerceIn(-0.35f, 0.35f), dy.coerceIn(-0.35f, 0.35f), 0f,
                    torqueX = dy * 0.7f, torqueY = dx * 0.7f)
                lastTouchX = event.x
                lastTouchY = event.y
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                performClick()
                return true
            }
        }
        return true
    }
    override fun performClick(): Boolean { super.performClick(); return true }
    fun setStereoEnabled(enabled: Boolean) { stereoEnabled = enabled; requestRender() }
    override fun onResume() {
        super.onResume()
        linearAcceleration?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) }
    }
    override fun onPause() {
        sensorManager.unregisterListener(this)
        super.onPause()
    }
    override fun onSensorChanged(event: SensorEvent) {
        if (event.sensor.type == Sensor.TYPE_LINEAR_ACCELERATION) {
            val x = event.values[0].coerceIn(-8f, 8f) * 0.012f
            val y = event.values[1].coerceIn(-8f, 8f) * 0.012f
            val z = event.values[2].coerceIn(-8f, 8f) * 0.008f
            if (kotlin.math.abs(x) + kotlin.math.abs(y) + kotlin.math.abs(z) > 0.025f) motion.applyNewtonImpulse(x, y, z, y * 0.35f, -x * 0.35f, z * 0.2f)
        }
    }
    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    init {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        setRenderer(CubeRenderer(motion))
        renderMode = RENDERMODE_CONTINUOUSLY
        setZOrderOnTop(true)
        holder.setFormat(android.graphics.PixelFormat.TRANSLUCENT)
    }

    private class CubeRenderer(private val motion: NewtonInteractionEngine) : Renderer {
        private val vertices = floatArrayOf(
            // front
            -1f,-1f, 1f,  1f,-1f, 1f,  1f, 1f, 1f, -1f,-1f, 1f,  1f,1f,1f, -1f,1f,1f,
            // back
            -1f,-1f,-1f, -1f,1f,-1f, 1f,1f,-1f, -1f,-1f,-1f, 1f,1f,-1f, 1f,-1f,-1f,
            // left
            -1f,-1f,-1f, -1f,-1f,1f, -1f,1f,1f, -1f,-1f,-1f, -1f,1f,1f, -1f,1f,-1f,
            // right
            1f,-1f,-1f, 1f,1f,-1f, 1f,1f,1f, 1f,-1f,-1f, 1f,1f,1f, 1f,-1f,1f,
            // top
            -1f,1f,-1f, -1f,1f,1f, 1f,1f,1f, -1f,1f,-1f, 1f,1f,1f, 1f,1f,-1f,
            // bottom
            -1f,-1f,-1f, 1f,-1f,-1f, 1f,-1f,1f, -1f,-1f,-1f, 1f,-1f,1f, -1f,-1f,1f
        )
        private val faceColors = arrayOf(
            floatArrayOf(0.05f,0.75f,1f,1f), floatArrayOf(0.35f,0.2f,0.95f,1f),
            floatArrayOf(0.05f,0.6f,0.8f,1f), floatArrayOf(0.1f,0.35f,0.9f,1f),
            floatArrayOf(0.8f,0.55f,0.1f,1f), floatArrayOf(0.05f,0.25f,0.55f,1f)
        )
        private val colors = FloatArray(36 * 4) { index -> faceColors[index / 24][index % 4] }
        private val vertexBuffer: FloatBuffer = ByteBuffer.allocateDirect(vertices.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(vertices); position(0) }
        private val colorBuffer: FloatBuffer = ByteBuffer.allocateDirect(colors.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(colors); position(0) }
        private val projection = FloatArray(16)
        private val view = FloatArray(16)
        private val model = FloatArray(16)
        private val mvp = FloatArray(16)
        private var surfaceWidth = 1
        private var surfaceHeight = 1
        private var program = 0
        private var positionHandle = 0
        private var colorHandle = 0
        private var matrixHandle = 0
        private val vertexShader = "attribute vec4 aPosition; attribute vec4 aColor; uniform mat4 uMVP; varying vec4 vColor; void main(){ gl_Position=uMVP*aPosition; vColor=aColor; }"
        private val fragmentShader = "precision mediump float; varying vec4 vColor; void main(){ gl_FragColor=vColor; }"

        override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
            GLES20.glClearColor(0f, 0f, 0f, 0f)
            GLES20.glEnable(GLES20.GL_DEPTH_TEST)
            val vs = compile(GLES20.GL_VERTEX_SHADER, vertexShader)
            val fs = compile(GLES20.GL_FRAGMENT_SHADER, fragmentShader)
            program = GLES20.glCreateProgram().also { GLES20.glAttachShader(it, vs); GLES20.glAttachShader(it, fs); GLES20.glLinkProgram(it) }
            positionHandle = GLES20.glGetAttribLocation(program, "aPosition")
            colorHandle = GLES20.glGetAttribLocation(program, "aColor")
            matrixHandle = GLES20.glGetUniformLocation(program, "uMVP")
        }
        override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
            surfaceWidth = width.coerceAtLeast(1)
            surfaceHeight = height.coerceAtLeast(1)
            GLES20.glViewport(0, 0, surfaceWidth, surfaceHeight)
            Matrix.frustumM(projection, 0, -1f, 1f, -height.toFloat()/width, height.toFloat()/width, 2f, 20f)
        }
        override fun onDrawFrame(gl: GL10?) {
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
            GLES20.glUseProgram(program)
            val movement = motion.step(1f / 60f)
            Matrix.setIdentityM(model, 0)
            val angle = (SystemClock.uptimeMillis() % 18000L) / 50f
            Matrix.translateM(model, 0, movement.x.coerceIn(-0.8f, 0.8f), movement.y.coerceIn(-0.8f, 0.8f), movement.z.coerceIn(-0.5f, 0.5f))
            Matrix.rotateM(model, 0, angle + movement.ry * 35f, 0.7f + movement.rx, 1f + movement.ry, 0.25f + movement.rz)
            Matrix.rotateM(model, 0, movement.rx * 28f, 1f, 0f, 0f)
            Matrix.rotateM(model, 0, movement.rz * 28f, 0f, 0f, 1f)
            Matrix.scaleM(model, 0, 0.72f, 0.72f, 0.72f)
            val width = surfaceWidth.coerceAtLeast(1)
            val height = surfaceHeight.coerceAtLeast(1)
            val eyeWidth = if (stereoEnabled) width / 2 else width
            val eyeOffsets = if (stereoEnabled) floatArrayOf(-0.055f, 0.055f) else floatArrayOf(0f)
            eyeOffsets.forEachIndexed { eye, eyeOffset ->
                GLES20.glViewport(if (stereoEnabled) eye * eyeWidth else 0, 0, if (stereoEnabled && eye == 1) width - eyeWidth else eyeWidth, height)
                val aspect = eyeWidth.toFloat() / height.toFloat()
                Matrix.frustumM(projection, 0, -aspect, aspect, -1f, 1f, 2f, 20f)
                Matrix.setLookAtM(view, 0, eyeOffset, 0f, 6f, eyeOffset, 0f, 0f, 0f, 1f, 0f)
                val mv = FloatArray(16)
                Matrix.multiplyMM(mv, 0, view, 0, model, 0)
                Matrix.multiplyMM(mvp, 0, projection, 0, mv, 0)
                GLES20.glUniformMatrix4fv(matrixHandle, 1, false, mvp, 0)
                vertexBuffer.position(0)
                GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, 0, vertexBuffer)
                GLES20.glEnableVertexAttribArray(positionHandle)
                colorBuffer.position(0)
                GLES20.glVertexAttribPointer(colorHandle, 4, GLES20.GL_FLOAT, false, 0, colorBuffer)
                GLES20.glEnableVertexAttribArray(colorHandle)
                GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertices.size / 3)
            }
            GLES20.glDisableVertexAttribArray(positionHandle)
            GLES20.glDisableVertexAttribArray(colorHandle)
            GLES20.glViewport(0, 0, width, height)
        }
        private fun compile(type: Int, source: String): Int = GLES20.glCreateShader(type).also { shader -> GLES20.glShaderSource(shader, source); GLES20.glCompileShader(shader) }
    }
}
