package org.kulturjuara.assessment.logic

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark

class AgilityTimerProcessor {

    enum class TestState { IDLE, READY, RUNNING, FINISHED }

    var currentState = TestState.IDLE
        private set
        
    var startTimeMs: Long = 0
        private set
        
    var finalTimeSec: Double = 0.0
        private set

    // Koordinat "Start Box" (Area tengah bawah layar)
    // Nilai X dan Y adalah rasio layar (0.0 s/d 1.0)
    private val startBoxMinX = 0.4f
    private val startBoxMaxX = 0.6f
    private val startBoxMinY = 0.7f

    fun processFrame(landmarks: List<NormalizedLandmark>, currentFrameTimeMs: Long) {
        if (landmarks.isEmpty()) return

        // Gunakan pinggul (Center of Mass) sebagai acuan posisi atlet
        // Landmark 23 = left hip, 24 = right hip
        val midHipX = (landmarks[23].x() + landmarks[24].x()) / 2f
        val midHipY = (landmarks[23].y() + landmarks[24].y()) / 2f

        // Cek apakah atlet berada di dalam kotak Start
        val isInStartZone = midHipX in startBoxMinX..startBoxMaxX && midHipY > startBoxMinY

        when (currentState) {
            TestState.IDLE -> {
                if (isInStartZone) {
                    currentState = TestState.READY // Atlet masuk area start, siap berlari
                }
            }
            TestState.READY -> {
                if (!isInStartZone) {
                    // Atlet KELUAR dari area start -> MULAI TIMER
                    currentState = TestState.RUNNING
                    startTimeMs = currentFrameTimeMs
                }
            }
            TestState.RUNNING -> {
                // Cek apakah atlet sudah kembali ke area start
                // Diberi jeda minimal 2 detik agar tidak langsung stop saat baru lari
                val elapsedTimeMs = currentFrameTimeMs - startTimeMs
                if (isInStartZone && elapsedTimeMs > 2000) {
                    currentState = TestState.FINISHED
                    finalTimeSec = elapsedTimeMs / 1000.0 // Konversi ke Detik
                }
            }
            TestState.FINISHED -> {
                // Menunggu instruksi reset
            }
        }
    }

    fun getLiveTimeSec(currentFrameTimeMs: Long): Double {
        return if (currentState == TestState.RUNNING) {
            (currentFrameTimeMs - startTimeMs) / 1000.0
        } else {
            finalTimeSec
        }
    }

    fun reset() {
        currentState = TestState.IDLE
        startTimeMs = 0
        finalTimeSec = 0.0
    }
}
