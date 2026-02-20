package org.kulturjuara.assessment.logic

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import kotlin.math.abs

class ArmSpanProcessor {

    data class ArmSpanResult(
        val isCalibrated: Boolean,
        val armSpanCm: Double,
        val message: String
    )

    // Fungsi ini menerima tinggi badan asli (misal: 170.0 cm) dari inputan pelatih
    fun analyze(landmarks: List<NormalizedLandmark>, realHeightCm: Double): ArmSpanResult {
        if (landmarks.isEmpty() || realHeightCm <= 0.0) {
            return ArmSpanResult(false, 0.0, "Menunggu atlet / Input tinggi salah")
        }

        // 1. Tentukan Tinggi Badan dalam Pixel Layar
        // Hidung (0) sampai rata-rata Pergelangan Kaki (27, 28)
        val noseY = landmarks[0].y()
        val avgAnkleY = (landmarks[27].y() + landmarks[28].y()) / 2.0
        val bodyHeightPixels = abs(avgAnkleY - noseY)

        if (bodyHeightPixels < 0.2) {
            return ArmSpanResult(false, 0.0, "Badan atlet harus terlihat full!")
        }

        // 2. Cari Rasio Konversi
        // Contoh: Jika di layar tinggi badan 0.8 (80% layar) dan aslinya 170cm, maka 1 unit pixel = 212.5 cm
        val cmPerPixel = realHeightCm / bodyHeightPixels

        // 3. Hitung Lebar Bentangan Tangan (Rentang Tangan)
        // Dari ujung jari (Index/19 & 20) kiri ke kanan. Pakai Sumbu X.
        val leftIndexX = landmarks[19].x()
        val rightIndexX = landmarks[20].x()
        
        // Cek kelurusan tangan (Sumbu Y jari harus kurang lebih sama dengan Bahu)
        val leftShoulderY = landmarks[11].y()
        val rightShoulderY = landmarks[12].y()
        val isArmStraight = abs(landmarks[19].y() - leftShoulderY) < 0.1 && 
                            abs(landmarks[20].y() - rightShoulderY) < 0.1

        if (!isArmStraight) {
            return ArmSpanResult(false, 0.0, "Rentangkan tangan lurus ke samping (bentuk T)")
        }

        val armSpanPixels = abs(leftIndexX - rightIndexX)
        val estimatedArmSpanCm = armSpanPixels * cmPerPixel

        return ArmSpanResult(
            isCalibrated = true,
            armSpanCm = estimatedArmSpanCm,
            message = "Tahan Posisi..."
        )
    }
}
