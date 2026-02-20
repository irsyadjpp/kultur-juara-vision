package org.kulturjuara.assessment.logic

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import kotlin.math.abs
import kotlin.math.atan2

class GripSwitchProcessor {

    enum class GripState { 
        WAITING,    // Menunggu atlet siap di posisi Forehand
        FOREHAND,   // Posisi Forehand terkunci
        TRANSITION, // Atlet sedang memutar raket (Waktu berjalan!)
        BACKHAND    // Posisi Backhand tercapai (Waktu berhenti!)
    }

    var currentState = GripState.WAITING
        private set

    private var switchStartTimeMs: Long = 0
    
    var lastSwitchDurationMs: Long = 0
        private set

    fun processFrame(landmarks: List<NormalizedLandmark>, currentTimeMs: Long) {
        if (landmarks.isEmpty()) return

        // Kita gunakan lengan kanan (Titik: 16=Wrist, 18=Pinky, 20=Index)
        // Jika atlet kidal, Anda bisa mengubahnya menjadi 15, 17, dan 19.
        val pinky = landmarks[18]
        val index = landmarks[20]

        // 1. Hitung Sudut Kemiringan Telapak Tangan (Roll Angle)
        // Kita bandingkan koordinat Y dan X antara telunjuk dan kelingking
        val angleRad = atan2((pinky.y() - index.y()).toDouble(), (pinky.x() - index.x()).toDouble())
        val angleDeg = Math.toDegrees(angleRad)

        // 2. Logika Biomekanika Rotasi (Tampak Depan ke Kamera)
        // FOREHAND: Telapak tangan menyamping (memegang V). Kelingking di bawah, telunjuk di atas. 
        // -> Sudut akan vertikal tajam (mendekati 90° atau -90°)
        val isForehand = abs(angleDeg) > 60.0 && abs(angleDeg) < 120.0

        // BACKHAND: Lengan memutar ke dalam (Pronasi), punggung/telapak tangan menghadap kamera/atas.
        // -> Sudut akan cenderung mendatar (mendekati 0° atau 180°)
        val isBackhand = abs(angleDeg) < 30.0 || abs(angleDeg) > 150.0

        // 3. State Machine (Stopwatch Otomatis)
        when (currentState) {
            GripState.WAITING -> {
                // Kunci posisi awal harus Forehand yang stabil
                if (isForehand) {
                    currentState = GripState.FOREHAND
                }
            }
            GripState.FOREHAND -> {
                if (!isForehand) {
                    // Sudut mulai miring dari 90 derajat -> Mulai memutar!
                    currentState = GripState.TRANSITION
                    switchStartTimeMs = currentTimeMs
                }
            }
            GripState.TRANSITION -> {
                if (isBackhand) {
                    // Berhasil memutar penuh ke Backhand! Kunci waktu.
                    currentState = GripState.BACKHAND
                    lastSwitchDurationMs = currentTimeMs - switchStartTimeMs
                } else if (isForehand) {
                    // Batal memutar / kembali ke Forehand sebelum sampai Backhand
                    currentState = GripState.FOREHAND
                }
            }
            GripState.BACKHAND -> {
                // Selesai. Menunggu instruksi reset.
            }
        }
    }
    
    fun reset() {
        currentState = GripState.WAITING
        switchStartTimeMs = 0
        lastSwitchDurationMs = 0
    }
}
