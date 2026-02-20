package org.kulturjuara.assessment.logic

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import kotlin.math.abs

class SplitStepProcessor {

    enum class ReactionState {
        IDLE,           // Menunggu atlet siap (kaki rapat)
        WAITING_SIGNAL, // Atlet siap, menunggu sinyal hijau (Random delay)
        SIGNAL_ON,      // Sinyal HIJAU menyala, timer berjalan!
        REACTED         // Atlet melakukan split step, waktu dikunci
    }

    var currentState = ReactionState.IDLE
        private set

    var reactionTimeMs: Long = 0
        private set

    private var signalStartTimeMs: Long = 0
    private var scheduledSignalTimeMs: Long = 0

    fun processFrame(landmarks: List<NormalizedLandmark>, currentTimeMs: Long) {
        if (landmarks.isEmpty()) return

        // Ambil titik Bahu (11, 12) dan Pergelangan Kaki (27, 28)
        val leftShoulder = landmarks[11]
        val rightShoulder = landmarks[12]
        val leftAnkle = landmarks[27]
        val rightAnkle = landmarks[28]

        // Hitung jarak (lebar)
        val shoulderWidth = abs(leftShoulder.x() - rightShoulder.x())
        val ankleWidth = abs(leftAnkle.x() - rightAnkle.x())

        // Logic Presisi: Split Step terjadi jika kaki dibuka > 1.5x lebar bahu
        val isSplitStep = ankleWidth > (shoulderWidth * 1.5f)
        val isReadyStance = ankleWidth <= (shoulderWidth * 1.2f) // Posisi awal kaki cukup rapat

        when (currentState) {
            ReactionState.IDLE -> {
                if (isReadyStance) {
                    currentState = ReactionState.WAITING_SIGNAL
                    // Set waktu random (2-5 detik) dari sekarang untuk sinyal hijau
                    scheduledSignalTimeMs = currentTimeMs + (2000L..5000L).random()
                }
            }
            ReactionState.WAITING_SIGNAL -> {
                if (isSplitStep) {
                    // False start! Atlet gerak sebelum sinyal
                    currentState = ReactionState.IDLE 
                } else if (currentTimeMs >= scheduledSignalTimeMs) {
                    // Waktunya sinyal hijau menyala!
                    currentState = ReactionState.SIGNAL_ON
                    signalStartTimeMs = currentTimeMs
                }
            }
            ReactionState.SIGNAL_ON -> {
                if (isSplitStep) {
                    // Atlet berhasil merespons!
                    reactionTimeMs = currentTimeMs - signalStartTimeMs
                    currentState = ReactionState.REACTED
                }
            }
            ReactionState.REACTED -> {
                // Menunggu instruksi reset
            }
        }
    }

    fun reset() {
        currentState = ReactionState.IDLE
        reactionTimeMs = 0
        signalStartTimeMs = 0
        scheduledSignalTimeMs = 0
    }
}
