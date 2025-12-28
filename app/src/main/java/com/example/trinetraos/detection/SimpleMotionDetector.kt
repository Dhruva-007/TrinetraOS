package com.example.trinetraos.detection

import androidx.camera.core.ImageProxy
import kotlin.math.abs

class SimpleMotionDetector {

    private var lastFrame: ByteArray? = null
    private var lastMotionTime = 0L

    private val PIXEL_STEP = 60           // Less sensitive
    private val MOTION_THRESHOLD = 25000  // Higher = ignore noise
    private val COOLDOWN_MS = 3000        // Prevent spam

    fun detectMotion(image: ImageProxy): Boolean {
        val buffer = image.planes[0].buffer
        val current = ByteArray(buffer.remaining())
        buffer.get(current)

        val previous = lastFrame
        lastFrame = current

        if (previous == null) return false

        var diff = 0
        val start = current.size / 3
        val end = current.size * 2 / 3

        for (i in start until end step PIXEL_STEP) {
            diff += abs(current[i].toInt() - previous[i].toInt())
        }

        val now = System.currentTimeMillis()
        if (diff > MOTION_THRESHOLD && now - lastMotionTime > COOLDOWN_MS) {
            lastMotionTime = now
            return true
        }

        return false
    }
}
