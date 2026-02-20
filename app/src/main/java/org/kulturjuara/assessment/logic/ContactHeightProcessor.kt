package org.kulturjuara.assessment.logic

import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import kotlin.math.abs
import kotlin.math.atan2

class ContactHeightProcessor {

    enum class ContactQuality {
        EXCELLENT,  // High Contact (Lengan lurus sempurna di atas bahu)
        GOOD,       // Lengan lurus, tapi agak miring / sedikit turun
        POOR,       // Siku menekuk parah atau titik kontak rendah
        UNKNOWN
    }

    // Data class untuk menyimpan hasil analisis 2 metrik krusial
    data class ContactResult(
        val quality: ContactQuality,
        val elbowAngleDeg: Double,    // 1. Sudut Ekstensi Siku
        val verticalAngleDeg: Double, // 2. Sudut Lengan Vertikal
        val isRightHand: Boolean
    )

    fun analyze(landmarks: List<NormalizedLandmark>): ContactResult {
        if (landmarks.isEmpty()) return ContactResult(ContactQuality.UNKNOWN, 0.0, 0.0, true)

        // 1. Tentukan tangan mana yang posisinya paling tinggi (sedang memukul)
        val leftWrist = landmarks[15]
        val rightWrist = landmarks[16]
        val isRightHand = rightWrist.y() < leftWrist.y()

        // 2. Ambil titik sendi Bahu, Siku, dan Pergelangan sesuai tangan yang aktif
        val shoulder = if (isRightHand) landmarks[12] else landmarks[11]
        val elbow = if (isRightHand) landmarks[14] else landmarks[13]
        val wrist = if (isRightHand) landmarks[16] else landmarks[15]

        // 3. HITUNG METRIK 1: Sudut Ekstensi Siku (Elbow Extension)
        // Lengan lurus sempurna = 180°
        val elbowAngle = calculateAngle(
            shoulder.x().toDouble(), shoulder.y().toDouble(),
            elbow.x().toDouble(), elbow.y().toDouble(),
            wrist.x().toDouble(), wrist.y().toDouble()
        )

        // 4. HITUNG METRIK 2: Sudut Lengan Vertikal (Arm Verticality)
        // Tepat di atas bahu = 0°
        val verticalAngle = calculateVerticalAngle(
            shoulder.x().toDouble(), shoulder.y().toDouble(),
            wrist.x().toDouble(), wrist.y().toDouble()
        )

        // 5. Penilaian Otomatis (Evaluasi Kualitas)
        val quality = when {
            // Target: Siku sangat lurus (>160°) & Posisi tegak di atas kepala (<25° kemiringan)
            elbowAngle >= 160.0 && verticalAngle <= 25.0 -> ContactQuality.EXCELLENT
            
            // Target: Siku lumayan lurus (>140°) & Kemiringan masih wajar (<45°)
            elbowAngle >= 140.0 && verticalAngle <= 45.0 -> ContactQuality.GOOD
            
            // Sisanya dianggap POOR (power hilang)
            else -> ContactQuality.POOR
        }

        return ContactResult(
            quality = quality,
            elbowAngleDeg = elbowAngle,
            verticalAngleDeg = verticalAngle,
            isRightHand = isRightHand
        )
    }

    // Rumus Trigonometri untuk menghitung sudut di antara 3 titik (P1 - Tengah - P2)
    private fun calculateAngle(p1x: Double, p1y: Double, cx: Double, cy: Double, p2x: Double, p2y: Double): Double {
        val radians = atan2(p2y - cy, p2x - cx) - atan2(p1y - cy, p1x - cx)
        var angle = abs(radians * 180.0 / Math.PI)
        if (angle > 180.0) angle = 360.0 - angle
        return angle
    }

    // Rumus untuk menghitung deviasi sudut lengan dari sumbu vertikal
    private fun calculateVerticalAngle(shoulderX: Double, shoulderY: Double, wristX: Double, wristY: Double): Double {
        // Buat titik referensi imajiner tepat lurus di atas bahu (Sumbu Y dikurangi)
        val topX = shoulderX
        val topY = shoulderY - 0.5

        val radians = atan2(wristY - shoulderY, wristX - shoulderX) - atan2(topY - shoulderY, topX - shoulderX)
        var angle = abs(radians * 180.0 / Math.PI)
        if (angle > 180.0) angle = 360.0 - angle
        return angle
    }
}
