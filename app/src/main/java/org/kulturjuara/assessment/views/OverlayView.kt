package org.kulturjuara.assessment.views

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult
import kotlin.math.max
import kotlin.math.min

class OverlayView @JvmOverloads constructor(
    context: Context, 
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var results: PoseLandmarkerResult? = null
    private var pointPaint = Paint()
    private var linePaint = Paint()
    private var textPaint = Paint()

    private var scaleFactor: Float = 1f
    private var imageWidth: Int = 1
    private var imageHeight: Int = 1

    // Result Text to display (e.g. "Good: 12cm")
    private var resultText: String = ""
    private var resultColor: Int = Color.WHITE

    var isAgilityMode: Boolean = false
    private val boxPaint = Paint()

    init {
        initPaints()
        // WAJIB: Hardware acceleration dimatikan khusus untuk view ini agar efek shadow/glow muncul
        setLayerType(LAYER_TYPE_SOFTWARE, null)
        
        boxPaint.color = Color.parseColor("#4400FF00") // Semi-transparent Green
        boxPaint.style = Paint.Style.FILL
        boxPaint.strokeWidth = 5f
    }

    private fun initPaints() {
        // Gaya Garis Tulang (Neon Green)
        linePaint.color = Color.parseColor("#39FF14") // Neon Green
        linePaint.strokeWidth = 10f
        linePaint.style = Paint.Style.STROKE
        linePaint.strokeCap = Paint.Cap.ROUND
        // Efek Glowing
        linePaint.setShadowLayer(15f, 0f, 0f, Color.parseColor("#39FF14"))

        // Gaya Titik Sendi (Gold YKJI)
        pointPaint.color = Color.parseColor("#FFD700") // Gold
        pointPaint.strokeWidth = 15f
        pointPaint.style = Paint.Style.FILL
        pointPaint.setShadowLayer(10f, 0f, 0f, Color.parseColor("#FFD700"))

        textPaint.color = Color.WHITE
        textPaint.textSize = 64f
        textPaint.style = Paint.Style.FILL
        textPaint.setShadowLayer(5f, 0f, 0f, Color.BLACK)
    }

    fun clear() {
        results = null
        resultText = ""
        pointPaint.color = Color.TRANSPARENT
        linePaint.color = Color.TRANSPARENT
        invalidate()
        initPaints()
    }

    fun setResults(
        poseLandmarkerResult: PoseLandmarkerResult,
        imageHeight: Int,
        imageWidth: Int,
        runningMode: RunningMode = RunningMode.LIVE_STREAM
    ) {
        results = poseLandmarkerResult
        this.imageHeight = imageHeight
        this.imageWidth = imageWidth
        this.scaleFactor = max(width * 1f / imageWidth, height * 1f / imageHeight)
        invalidate()
    }

    fun updateResultText(text: String, color: Int = Color.WHITE) {
        this.resultText = text
        this.resultColor = color
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // Draw Agility Box if in Agility Mode
        if (isAgilityMode) {
            // Box Coordinates match AgilityTimerProcessor (0.4 to 0.6 X, > 0.7 Y)
            val left = width * 0.4f
            val right = width * 0.6f
            val top = height * 0.7f
            val bottom = height * 1.0f
            
            canvas.drawRect(left, top, right, bottom, boxPaint)
            
            // Draw Box Border
            val borderPaint = Paint(linePaint)
            borderPaint.color = Color.WHITE
            borderPaint.style = Paint.Style.STROKE
            borderPaint.strokeWidth = 5f
            canvas.drawRect(left, top, right, bottom, borderPaint)
            
            // Draw Label
            val label = "START BOX"
            val textWidth = textPaint.measureText(label)
            canvas.drawText(label, left + (right - left - textWidth)/2, top - 20, textPaint)
        }

        // Draw Result Text usually top center
        if (resultText.isNotEmpty()) {
            textPaint.color = resultColor
            val lines = resultText.split("\n")
            var currentY = 120f
            for (line in lines) {
                val textWidth = textPaint.measureText(line)
                canvas.drawText(line, (width - textWidth) / 2, currentY, textPaint)
                currentY += textPaint.textSize * 1.2f // Add spacing
            }
        }

        results?.let { poseLandmarkerResult ->
            for (landmark in poseLandmarkerResult.landmarks()) {
                for (normalizedLandmark in landmark) {
                    canvas.drawPoint(
                        normalizedLandmark.x() * imageWidth * scaleFactor,
                        normalizedLandmark.y() * imageHeight * scaleFactor,
                        pointPaint
                    )
                }

                PoseLandmarker.POSE_LANDMARKS.forEach {
                    canvas.drawLine(
                        poseLandmarkerResult.landmarks()[0][it!!.start()].x() * imageWidth * scaleFactor,
                        poseLandmarkerResult.landmarks()[0][it.start()].y() * imageHeight * scaleFactor,
                        poseLandmarkerResult.landmarks()[0][it.end()].x() * imageWidth * scaleFactor,
                        poseLandmarkerResult.landmarks()[0][it.end()].y() * imageHeight * scaleFactor,
                        linePaint
                    )
                }
            }
        }
    }
}
