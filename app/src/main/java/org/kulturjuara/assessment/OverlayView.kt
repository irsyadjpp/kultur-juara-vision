package org.kulturjuara.assessment

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult

class OverlayView(context: Context?, attrs: AttributeSet?) : View(context, attrs) {

    private var results: PoseLandmarkerResult? = null
    private var linePaint = Paint()
    private var pointPaint = Paint()

    init {
        linePaint.color = Color.CYAN
        linePaint.strokeWidth = 8f
        linePaint.style = Paint.Style.STROKE

        pointPaint.color = Color.YELLOW
        pointPaint.strokeWidth = 12f
        pointPaint.style = Paint.Style.FILL
    }

    fun setResults(poseLandmarkerResult: PoseLandmarkerResult) {
        this.results = poseLandmarkerResult
        invalidate()
    }

    override fun draw(canvas: Canvas) {
        super.draw(canvas)
        results?.let { poseResult ->
            for (landmark in poseResult.landmarks()) {
                // Gambar Garis Badan Utama
                drawLine(canvas, landmark[11], landmark[12]) // Bahu Kiri-Kanan
                drawLine(canvas, landmark[23], landmark[24]) // Pinggul Kiri-Kanan
                drawLine(canvas, landmark[11], landmark[23]) // Torso Kiri
                drawLine(canvas, landmark[12], landmark[24]) // Torso Kanan

                // Tangan
                drawLine(canvas, landmark[12], landmark[14]); drawLine(canvas, landmark[14], landmark[16])
                drawLine(canvas, landmark[11], landmark[13]); drawLine(canvas, landmark[13], landmark[15])

                // Kaki
                drawLine(canvas, landmark[24], landmark[26]); drawLine(canvas, landmark[26], landmark[28])
                drawLine(canvas, landmark[23], landmark[25]); drawLine(canvas, landmark[25], landmark[27])

                // Gambar Titik Penting
                drawPoint(canvas, landmark[0])  // Hidung
                drawPoint(canvas, landmark[14]) // Siku Kanan
                drawPoint(canvas, landmark[28]) // Ankle Kanan
            }
        }
    }

    private fun drawLine(canvas: Canvas, start: com.google.mediapipe.tasks.components.containers.NormalizedLandmark, end: com.google.mediapipe.tasks.components.containers.NormalizedLandmark) {
        canvas.drawLine(start.x() * width, start.y() * height, end.x() * width, end.y() * height, linePaint)
    }

    private fun drawPoint(canvas: Canvas, point: com.google.mediapipe.tasks.components.containers.NormalizedLandmark) {
        canvas.drawCircle(point.x() * width, point.y() * height, 10f, pointPaint)
    }
}