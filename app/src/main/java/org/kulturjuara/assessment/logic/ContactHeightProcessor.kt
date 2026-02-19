package org.kulturjuara.assessment.logic

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark

class ContactHeightProcessor {

    enum class ContactQuality {
        EXCELLENT, // Jauh di atas kepala
        GOOD,      // Sejajar kepala
        POOR,      // Di bawah kepala (Bola turun)
        UNKNOWN
    }

    data class ContactResult(
        val quality: ContactQuality,
        val distanceToNose: Float // Jarak relatif pergelangan ke hidung (Negatif = di atas)
    )

    fun analyze(landmarks: List<NormalizedLandmark>): ContactResult {
        if (landmarks.isEmpty()) return ContactResult(ContactQuality.UNKNOWN, 0f)

        // Titik 0 = Hidung (sebagai referensi tinggi kepala)
        val noseY = landmarks[0].y()
        
        // Titik 15 = Pergelangan Kiri, 16 = Pergelangan Kanan
        val leftWristY = landmarks[15].y()
        val rightWristY = landmarks[16].y()

        // Cari tangan mana yang sedang memukul (yang posisinya paling atas/Y terkecil)
        val highestWristY = minOf(leftWristY, rightWristY)

        // Hitung jarak (Semakin negatif = Semakin tinggi di atas kepala)
        val distance = highestWristY - noseY

        val quality = when {
            distance < -0.15f -> ContactQuality.EXCELLENT // Tangan lurus ke atas
            distance in -0.15f..0.0f -> ContactQuality.GOOD // Di sekitar area kepala
            else -> ContactQuality.POOR // Di bawah kepala
        }

        return ContactResult(quality, distance)
    }
}
