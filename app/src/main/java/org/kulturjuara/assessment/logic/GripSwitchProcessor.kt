package org.kulturjuara.assessment.logic

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import kotlin.math.atan2

class GripSwitchProcessor {

    enum class GripState { FOREHAND, TRANSITION, BACKHAND }

    var currentState = GripState.FOREHAND
        private set

    var switchStartTimeMs: Long = 0
    var lastSwitchDurationMs: Long = 0
        private set

    fun processHandAngles(handLandmarks: List<NormalizedLandmark>, currentTimeMs: Long) {
        if (handLandmarks.isEmpty()) return

        // Asumsi: Pergelangan tangan (0), Pangkal Telunjuk (5), Pangkal Kelingking (17)
        val wrist = handLandmarks[0]
        val indexBase = handLandmarks[5]
        val pinkyBase = handLandmarks[17]

        // Hitung sudut kemiringan telapak tangan (Roll angle)
        // Membandingkan tinggi (Y) telunjuk dan kelingking
        val angleRad = atan2(
            (pinkyBase.y() - indexBase.y()).toDouble(),
            (pinkyBase.x() - indexBase.x()).toDouble()
        )
        val angleDeg = Math.toDegrees(angleRad)

        // Logika sederhana penentuan Grip berdasarkan rotasi telapak tangan:
        // Forehand: Telapak tangan menghadap kamera/samping (Sudut datar/kecil)
        // Backhand: Punggung tangan memutar (Sudut curam/besar)
        val isForehandPosition = angleDeg > -30 && angleDeg < 30
        val isBackhandPosition = angleDeg > 60 || angleDeg < -60

        when (currentState) {
            GripState.FOREHAND -> {
                if (!isForehandPosition) {
                    // Mulai memutar
                    currentState = GripState.TRANSITION
                    switchStartTimeMs = currentTimeMs
                }
            }
            GripState.TRANSITION -> {
                if (isBackhandPosition) {
                    // Selesai memutar ke Backhand
                    currentState = GripState.BACKHAND
                    lastSwitchDurationMs = currentTimeMs - switchStartTimeMs
                } else if (isForehandPosition) {
                    // Batal memutar (kembali ke forehand)
                    currentState = GripState.FOREHAND
                }
            }
            GripState.BACKHAND -> {
                // Logic untuk memutar balik dari Backhand ke Forehand bisa ditambahkan di sini
                if (isForehandPosition) {
                    currentState = GripState.FOREHAND // Reset siklus
                }
            }
        }
    }
}
