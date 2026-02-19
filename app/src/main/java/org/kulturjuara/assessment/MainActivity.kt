package org.kulturjuara.assessment

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.util.Size
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.core.resolutionselector.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.mediapipe.framework.image.MPImage
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult
import org.kulturjuara.assessment.databinding.ActivityMainBinding
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.abs
import kotlin.math.atan2
import androidx.core.graphics.createBitmap

class MainActivity : AppCompatActivity(), PoseLandmarkerHelper.LandmarkerListener {

    private lateinit var binding: ActivityMainBinding
    private lateinit var cameraExecutor: ExecutorService
    private lateinit var poseLandmarkerHelper: PoseLandmarkerHelper

    // --- State Mode ---
    enum class Mode { ELBOW, JUMP, REACTION }
    private var currentMode = Mode.ELBOW

    // --- Variables: Jump ---
    private var athleteHeightCm = 170.0
    private var pixelsPerCm = 0.0
    private var startHipY = 0.0
    private var maxJumpHeightCm = 0.0
    private var isCalibrated = false

    // --- Variables: Reaction ---
    private var reactionStartTime: Long = 0
    private var isWaitingForReaction = false
    private var isTestStarted = false
    private val reactionHandler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        cameraExecutor = Executors.newSingleThreadExecutor()
        poseLandmarkerHelper = PoseLandmarkerHelper(this, this)

        val athleteName = intent.getStringExtra("ATHLETE_NAME") ?: "ATLET"
        // Tampilkan nama atlet di header (menggantikan string static jika perlu, atau tambahkan TextView baru)
        // Untuk saat ini kita override text header YKJI agar personal
        // binding.root.findViewById<android.widget.TextView>(R.id.headerTitle)?.text = "TRAINING: $athleteName"
        // Karena ID header di layout belum fix (masih textview biasa di linear layout), kita cari TextView pertama di topPanel
        // Atau lebih baik update layout XML nanti untuk kasih ID.
        // Quick fix: Akses child pertama dari topPanel (TextView Header)
        val headerText = binding.topPanel.getChildAt(0) as? android.widget.TextView
        headerText?.text = "TRAINING: ${athleteName.uppercase()}"

        setupUI()

        if (allPermissionsGranted()) {
            startCamera()
        } else {
            ActivityCompat.requestPermissions(this, REQUIRED_PERMISSIONS, REQUEST_CODE_PERMISSIONS)
        }
    }

    private fun setupUI() {
        binding.rgMode.setOnCheckedChangeListener { _, checkedId ->
            resetModes()
            when (checkedId) {
                R.id.rbElbow -> {
                    currentMode = Mode.ELBOW
                    binding.tvSubInfo.text = "Analisis Sudut Siku"
                    binding.btnCapture.setImageResource(android.R.drawable.ic_menu_camera)
                }
                R.id.rbJump -> {
                    currentMode = Mode.JUMP
                    binding.layoutHeightInput.visibility = View.VISIBLE
                    binding.tvSubInfo.text = "Tekan 'Set Nol' saat berdiri"
                    binding.btnCapture.setImageResource(android.R.drawable.ic_menu_camera)
                }
                R.id.rbReaction -> {
                    currentMode = Mode.REACTION
                    binding.tvMainValue.text = getString(R.string.reaction_ready)
                    binding.tvSubInfo.text = getString(R.string.reaction_instr)
                    binding.btnCapture.setImageResource(android.R.drawable.ic_media_play) // Ubah icon jadi Play
                }
            }
        }

        binding.btnCalibrate.setOnClickListener {
            val h = binding.etHeight.text.toString().toDoubleOrNull()
            if (h != null && h > 0) {
                athleteHeightCm = h
                isCalibrated = false
                maxJumpHeightCm = 0.0
                Toast.makeText(this, "Kalibrasi Ulang...", Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnCapture.setOnClickListener {
            if (currentMode == Mode.REACTION && !isTestStarted) {
                startReactionTest()
            } else {
                saveAssessmentResult()
            }
        }
    }

    private fun resetModes() {
        binding.layoutHeightInput.visibility = View.GONE
        binding.viewFlash.visibility = View.GONE
        reactionHandler.removeCallbacksAndMessages(null)
        isTestStarted = false
        binding.tvMainValue.text = "-"
        binding.tvMainValue.setTextColor(getColor(android.R.color.white))
    }

    private fun startReactionTest() {
        isTestStarted = true
        isWaitingForReaction = false
        binding.tvMainValue.text = getString(R.string.reaction_wait)
        binding.tvSubInfo.text = "Tunggu Layar HIJAU..."
        binding.viewFlash.visibility = View.GONE
        binding.btnCapture.visibility = View.GONE // Sembunyikan tombol

        val randomDelay = (2000..5000).random().toLong()
        reactionHandler.postDelayed({
            if (!isTestStarted) return@postDelayed
            binding.viewFlash.visibility = View.VISIBLE
            binding.tvMainValue.text = getString(R.string.reaction_go)
            reactionStartTime = System.currentTimeMillis()
            isWaitingForReaction = true
        }, randomDelay)
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also {
                it.setSurfaceProvider(binding.viewFinder.surfaceProvider)
            }

            // Samsung A56 Optimization: VGA Resolution for High FPS
            val resolutionSelector = ResolutionSelector.Builder()
                .setResolutionStrategy(ResolutionStrategy(Size(640, 480), ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER))
                .build()

            val imageAnalyzer = ImageAnalysis.Builder()
                .setResolutionSelector(resolutionSelector)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888) // Optimization: Hardware acceleration for YUV->RGB
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
                .also { analysis ->
                    analysis.setAnalyzer(cameraExecutor) { imageProxy ->
                        val bitmap = imageProxy.toBitmap()
                        if (bitmap != null) {
                            poseLandmarkerHelper.detectLiveStream(bitmap, false)
                        }
                        imageProxy.close()
                    }
                }

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, imageAnalyzer)
            } catch (exc: Exception) {
                Toast.makeText(this, "Gagal start kamera", Toast.LENGTH_SHORT).show()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    override fun onResults(result: PoseLandmarkerResult, input: MPImage) {
        runOnUiThread {
            binding.overlay.setResults(result)
            val landmarks = result.landmarks().firstOrNull()

            if (landmarks != null) {
                when (currentMode) {
                    Mode.ELBOW -> processElbow(landmarks)
                    Mode.JUMP -> processJump(landmarks)
                    Mode.REACTION -> processReaction(landmarks)
                }
            } else {
                if (currentMode == Mode.ELBOW) binding.tvMainValue.text = "-"
            }
        }
    }

    // --- LOGIC 1: ELBOW ---
    private fun processElbow(landmarks: List<com.google.mediapipe.tasks.components.containers.NormalizedLandmark>) {
        val isRightUp = landmarks[16].y() < landmarks[15].y()
        val shoulder = if(isRightUp) landmarks[12] else landmarks[11]
        val elbow = if(isRightUp) landmarks[14] else landmarks[13]
        val wrist = if(isRightUp) landmarks[16] else landmarks[15]

        val angle = calculateAngle(shoulder.x().toDouble(), shoulder.y().toDouble(), elbow.x().toDouble(), elbow.y().toDouble(), wrist.x().toDouble(), wrist.y().toDouble())
        binding.tvMainValue.text = String.format(Locale.US, "%.0f°", angle)

        if (angle > 160) {
            binding.tvSubInfo.text = "EXCELLENT (Lurus)"
            binding.tvSubInfo.setTextColor(getColor(android.R.color.holo_green_light))
        } else if (angle < 90) {
            binding.tvSubInfo.text = "POOR (Drop)"
            binding.tvSubInfo.setTextColor(getColor(android.R.color.holo_red_light))
        } else {
            binding.tvSubInfo.text = "AVERAGE"
            binding.tvSubInfo.setTextColor(getColor(android.R.color.holo_orange_light))
        }
    }

    // --- LOGIC 2: JUMP ---
    private fun processJump(landmarks: List<com.google.mediapipe.tasks.components.containers.NormalizedLandmark>) {
        val midHipY = (landmarks[23].y() + landmarks[24].y()) / 2.0
        val noseY = landmarks[0].y()
        val ankleY = (landmarks[27].y() + landmarks[28].y()) / 2.0

        if (!isCalibrated) {
            val bodyPixels = abs(ankleY - noseY)
            if (bodyPixels > 0.1) {
                pixelsPerCm = bodyPixels / athleteHeightCm
                startHipY = midHipY
                isCalibrated = true
                binding.tvSubInfo.text = String.format(Locale.US, getString(R.string.status_ready_jump), athleteHeightCm.toInt())
            } else {
                binding.tvSubInfo.text = getString(R.string.status_too_close)
            }
            return
        }

        val displacementY = startHipY - midHipY
        if (displacementY > 0) {
            val currentJump = displacementY / pixelsPerCm
            if (currentJump > maxJumpHeightCm) maxJumpHeightCm = currentJump
            binding.tvMainValue.text = String.format(Locale.US, "%.1f cm", maxJumpHeightCm)

            if (maxJumpHeightCm > 50) binding.tvSubInfo.setTextColor(getColor(android.R.color.holo_green_light))
            else binding.tvSubInfo.setTextColor(getColor(android.R.color.holo_orange_light))
        }
    }

    // --- LOGIC 3: REACTION ---
    private fun processReaction(landmarks: List<com.google.mediapipe.tasks.components.containers.NormalizedLandmark>) {
        if (!isWaitingForReaction) return

        val shoulderWidth = abs(landmarks[11].x() - landmarks[12].x())
        val ankleWidth = abs(landmarks[27].x() - landmarks[28].x())

        // Deteksi Split Step (Kaki > 1.5x Bahu)
        if (ankleWidth > (shoulderWidth * 1.5)) {
            val time = System.currentTimeMillis() - reactionStartTime
            isWaitingForReaction = false
            isTestStarted = false

            binding.viewFlash.visibility = View.GONE
            binding.tvMainValue.text = "$time ms"
            binding.btnCapture.visibility = View.VISIBLE
            binding.btnCapture.setImageResource(android.R.drawable.ic_menu_camera)

            if (time < 350) binding.tvSubInfo.text = "WORLD CLASS! 🚀"
            else if (time < 500) binding.tvSubInfo.text = "GOOD JOB"
            else binding.tvSubInfo.text = "TOO SLOW"
        }
    }

    // --- UTILS ---
    private fun calculateAngle(ax: Double, ay: Double, bx: Double, by: Double, cx: Double, cy: Double): Double {
        val radians = atan2(cy - by, cx - bx) - atan2(ay - by, ax - bx)
        var angle = abs(radians * 180.0 / Math.PI)
        if (angle > 180.0) angle = 360.0 - angle
        return angle
    }

    private fun saveAssessmentResult() {
        val rootView = window.decorView.rootView
        val bitmap = createBitmap(rootView.width, rootView.height)
        rootView.draw(android.graphics.Canvas(bitmap))

        val filename = "YKJI_${currentMode}_${System.currentTimeMillis()}.jpg"
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/YKJI-Assessment")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
        uri?.let {
            contentResolver.openOutputStream(it).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream!!)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentValues.clear()
                contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                contentResolver.update(it, contentValues, null, null)
            }
            Toast.makeText(this, "Tersimpan di Galeri!", Toast.LENGTH_SHORT).show()
        }
    }

    override fun onError(error: String) {}

    private fun allPermissionsGranted() = REQUIRED_PERMISSIONS.all {
        ContextCompat.checkSelfPermission(baseContext, it) == PackageManager.PERMISSION_GRANTED
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_CODE_PERMISSIONS && allPermissionsGranted()) startCamera()
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
        poseLandmarkerHelper.clear()
    }

    companion object {
        private const val REQUEST_CODE_PERMISSIONS = 10
        private val REQUIRED_PERMISSIONS = mutableListOf(Manifest.permission.CAMERA).apply {
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }.toTypedArray()
    }
}