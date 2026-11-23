package com.example.audio

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tanh

/**
 * High-Performance Stereo Delay / Echo & Quad-Wall Reflection Audio Processor.
 *
 * Implements a dual-channel circular buffer delay line with stereo cross-feed
 * (ping-pong effect), feedback saturation limiting, wet/dry mix blending,
 * and 4-wall acoustic bounce simulation ("charo taraf se aawaj takra ke aana")
 * for 2-channel stereo headphones and earphones.
 *
 * Specifications:
 * - Delay Time: 50ms to 1000ms (default 350ms)
 * - Feedback: 0% to 85% (default 40%)
 * - Wet/Dry Mix: 0% to 100% (default 30%)
 * - Stereo Cross-Feed (Ping-Pong): Delayed taps alternate between left and right channels for earphones
 * - Quad-Wall Reflection Engine: Simulates Front, Left, Right, and Rear wall reflections for Auditorium & Great Hall
 * - Master Bypass toggle
 */
class StereoDelayAudioProcessor(
    private val sampleRate: Int = 44100
) {
    // Maximum delay buffer: 1.2 seconds at 48kHz = ~57,600 stereo frames
    private val maxDelayFrames = (sampleRate * 1.2).toInt().coerceAtLeast(48000)

    // Circular delay lines for Left and Right audio channels with 64-bit precision
    private val bufferLeft = DoubleArray(maxDelayFrames)
    private val bufferRight = DoubleArray(maxDelayFrames)
    private var writeIndex = 0

    // Master settings with thread-safe visibility
    @Volatile
    var isEnabled: Boolean = false

    @Volatile
    var isAuditoriumQuadMode: Boolean = false

    @Volatile
    var delayTimeMs: Int = 350
        set(value) {
            field = value.coerceIn(50, 1000)
        }

    @Volatile
    var feedbackPercent: Int = 40
        set(value) {
            field = value.coerceIn(0, 85)
        }

    @Volatile
    var mixPercent: Int = 30
        set(value) {
            field = value.coerceIn(0, 100)
        }

    /**
     * Resets the internal circular buffers to eliminate trailing audio echoes.
     */
    fun resetBuffers() {
        bufferLeft.fill(0.0)
        bufferRight.fill(0.0)
        writeIndex = 0
    }

    /**
     * Processes interleaved 16-bit stereo PCM audio in-place using 64-bit float math.
     * Incorporates 4-wall early reflections when isAuditoriumQuadMode is active.
     */
    fun processPcmStereo(pcmData: ByteArray, offset: Int, length: Int) {
        if (!isEnabled || length < 4) return

        val wet = (mixPercent / 100.0).coerceIn(0.0, 1.0)
        if (wet <= 0.0) return

        val dry = (1.0 - (wet * 0.65)).coerceIn(0.50, 1.0) // Preserve wet clarity
        val feedback = (feedbackPercent / 100.0).coerceIn(0.0, 0.85)
        val delayFrames = ((delayTimeMs.toDouble() / 1000.0) * sampleRate).toInt().coerceIn(1, maxDelayFrames - 1)

        // Quad-wall early reflection taps (Left wall: 45ms, Right wall: 68ms, Rear: 140ms)
        val tapFramesLeftWall = ((0.045 * sampleRate).toInt()).coerceIn(1, maxDelayFrames - 1)
        val tapFramesRightWall = ((0.068 * sampleRate).toInt()).coerceIn(1, maxDelayFrames - 1)
        val tapFramesRearWall = ((0.140 * sampleRate).toInt()).coerceIn(1, maxDelayFrames - 1)

        val totalFrames = length / 4 // 2 bytes per sample * 2 channels = 4 bytes per stereo frame
        var byteIdx = offset

        for (i in 0 until totalFrames) {
            // Read 16-bit Little-Endian Left Sample into 64-bit Double
            val rawL = (pcmData[byteIdx].toInt() and 0xFF) or (pcmData[byteIdx + 1].toInt() shl 8)
            val sampleL = (if (rawL >= 0x8000) rawL - 0x10000 else rawL) / 32768.0

            // Read 16-bit Little-Endian Right Sample into 64-bit Double
            val rawR = (pcmData[byteIdx + 2].toInt() and 0xFF) or (pcmData[byteIdx + 3].toInt() shl 8)
            val sampleR = (if (rawR >= 0x8000) rawR - 0x10000 else rawR) / 32768.0

            // Calculate Primary Circular Read Index
            val readIndex = (writeIndex - delayFrames + maxDelayFrames) % maxDelayFrames
            val tapLeft = bufferLeft[readIndex]
            val tapRight = bufferRight[readIndex]

            // Multi-wall early reflection slap-backs
            val leftWallBounce = if (isAuditoriumQuadMode) {
                val idx = (writeIndex - tapFramesLeftWall + maxDelayFrames) % maxDelayFrames
                bufferLeft[idx] * 0.35
            } else 0.0

            val rightWallBounce = if (isAuditoriumQuadMode) {
                val idx = (writeIndex - tapFramesRightWall + maxDelayFrames) % maxDelayFrames
                bufferRight[idx] * 0.35
            } else 0.0

            val rearWallBounce = if (isAuditoriumQuadMode) {
                val idx = (writeIndex - tapFramesRearWall + maxDelayFrames) % maxDelayFrames
                (bufferLeft[idx] + bufferRight[idx]) * 0.25
            } else 0.0

            // Ping-Pong Cross-Feed Topology with 64-bit hyperbolic tangent soft saturation:
            val newEchoL = tanh(sampleL + (tapRight * feedback) + rightWallBounce)
            val newEchoR = tanh(sampleR + (tapLeft * feedback) + leftWallBounce)

            bufferLeft[writeIndex] = newEchoL
            bufferRight[writeIndex] = newEchoR

            // 64-bit Quad-Wall Wet/Dry Stereo Mixing:
            // Combines direct sound, ping-pong reflections, and surrounding wall bounces
            val outL = ((sampleL * dry) + (tapRight * wet * 0.8) + leftWallBounce + (rearWallBounce * 0.5)).coerceIn(-1.0, 1.0)
            val outR = ((sampleR * dry) + (tapLeft * wet * 0.8) + rightWallBounce + (rearWallBounce * 0.5)).coerceIn(-1.0, 1.0)

            // Write back to 16-bit Little-Endian with safety clamping
            val intL = (outL * 32767.0).toInt().coerceIn(-32768, 32767)
            pcmData[byteIdx] = (intL and 0xFF).toByte()
            pcmData[byteIdx + 1] = ((intL shr 8) and 0xFF).toByte()

            val intR = (outR * 32767.0).toInt().coerceIn(-32768, 32767)
            pcmData[byteIdx + 2] = (intR and 0xFF).toByte()
            pcmData[byteIdx + 3] = ((intR shr 8) and 0xFF).toByte()

            byteIdx += 4
            writeIndex = (writeIndex + 1) % maxDelayFrames
        }
    }

    /**
     * Calculates the real-time ping-pong pan modulation factor for earphones
     * based on the current playback time position and delay interval.
     */
    fun calculatePingPongPanOffset(currentPlaybackMs: Long): Float {
        if (!isEnabled || mixPercent <= 0) return 0f
        val interval = delayTimeMs.coerceAtLeast(50)
        val cycle = (currentPlaybackMs % (interval * 2L)).toFloat() / (interval * 2L)
        val angle = cycle * 2.0 * Math.PI
        val pingPongSine = sin(angle).toFloat()
        val intensity = (mixPercent / 100f) * 0.70f
        return pingPongSine * intensity
    }

    /**
     * Calculates 2-Channel Quad-Directional Early Reflections:
     * Simulates acoustic waves bouncing off:
     * 1. Front Stage (0ms)
     * 2. Left Wall (+90° azimuth)
     * 3. Right Wall (-90° azimuth)
     * 4. Rear Balcony / Back Wall (180° slapback return)
     *
     * In earphones, this generates the exact acoustic sensation of:
     * "charo taraf se aawaj takra ke aa raha hai" (sound bouncing from all 4 walls).
     */
    fun calculateQuadReflection(
        curPosMs: Long,
        isAuditorium: Boolean,
        isEcho: Boolean,
        isHall: Boolean,
        size: Float,
        fade: Float,
        preDelay: Float,
        manualPan: Float = 0f
    ): Pair<Float, Float> {
        if (!isEnabled && !isAuditorium && !isEcho && !isHall) {
            return Pair(manualPan, 1.0f)
        }

        if (isAuditorium) {
            // Auditorium 4-Wall Boundary Bounce Trajectory:
            // Sound sweeps Stage (0°) -> Left Wall (+75°) -> Rear Balcony (180°, Depth 1.35) -> Right Wall (-75°)
            val cycleMs = (260L + (preDelay * 220L).toLong()).coerceIn(200L, 600L)
            val progress = ((curPosMs % cycleMs).toDouble() / cycleMs.toDouble()) * 2.0 * Math.PI

            // Quad wall bounce sine wave with subtle phase-shift harmonics for front-to-back depth
            val wallBouncePan = (sin(progress) * 0.72f * (0.8f + size * 0.4f)).toFloat()
            // Slapback depth modulation (sound bouncing from deep rear wall)
            val wallBounceDepth = (1.0f + (cos(progress).toFloat() * 0.28f * (0.5f + fade * 0.5f)))
                .coerceIn(0.85f, 1.45f)

            val effectivePan = (manualPan + wallBouncePan).coerceIn(-1.0f, 1.0f)
            return Pair(effectivePan, wallBounceDepth)
        }

        if (isEcho) {
            // Rhythmic Slapback Ping-Pong alternating hard Left and hard Right
            val echoInterval = (delayTimeMs * 1.5).toLong().coerceIn(120L, 800L)
            val progress = ((curPosMs % echoInterval).toDouble() / echoInterval.toDouble()) * 2.0 * Math.PI
            val echoPan = (sin(progress) * 0.65f).toFloat()
            val echoDepth = (1.0f + (fade * 0.25f)).coerceIn(1.0f, 1.30f)
            return Pair((manualPan + echoPan).coerceIn(-1.0f, 1.0f), echoDepth)
        }

        if (isHall) {
            // Great Hall: Wide Cathedral Boundary expansion
            val hallInterval = 750L
            val progress = ((curPosMs % hallInterval).toDouble() / hallInterval.toDouble()) * 2.0 * Math.PI
            val hallPan = (sin(progress) * 0.40f * size).toFloat()
            val hallDepth = (1.15f + (fade * 0.25f)).coerceIn(1.10f, 1.45f)
            return Pair((manualPan + hallPan).coerceIn(-1.0f, 1.0f), hallDepth)
        }

        // Standard delay ping-pong offset
        val offset = calculatePingPongPanOffset(curPosMs)
        return Pair((manualPan + offset).coerceIn(-1.0f, 1.0f), 1.0f)
    }
}
