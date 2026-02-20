package org.kulturjuara.assessment.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.HapticFeedbackConstants
import androidx.fragment.app.Fragment
import org.kulturjuara.assessment.databinding.FragmentVisionBinding

class VisionFragment : Fragment() {

    private var _binding: FragmentVisionBinding? = null
    private val binding get() = _binding!!

    private lateinit var poseLandmarkerHelper: org.kulturjuara.assessment.PoseLandmarkerHelper
    private var contactHeightProcessor = org.kulturjuara.assessment.logic.ContactHeightProcessor()
    private var agilityTimerProcessor = org.kulturjuara.assessment.logic.AgilityTimerProcessor()
    private var gripSwitchProcessor = org.kulturjuara.assessment.logic.GripSwitchProcessor()
    private var splitStepProcessor = org.kulturjuara.assessment.logic.SplitStepProcessor()
    private var armSpanProcessor = org.kulturjuara.assessment.logic.ArmSpanProcessor()
    
    // Background Executor for Image Analysis
    private lateinit var backgroundExecutor: java.util.concurrent.ExecutorService
    
    // Gestures
    private lateinit var gestureDetector: GestureDetector
    
    // Testing State
    private enum class TestMode { SMASH, AGILITY, VERTICAL_JUMP, POSTURE, GRIP_SWITCH, REACTION, ARM_SPAN }
    private val modesList = TestMode.values()
    private var currentModeIndex = 0
    private var currentTestMode = TestMode.SMASH

    // Helper for Angle Calculation
    private fun calculateAngle(ax: Float, ay: Float, bx: Float, by: Float, cx: Float, cy: Float): Double {
        val radians = Math.atan2((cy - by).toDouble(), (cx - bx).toDouble()) -
                      Math.atan2((ay - by).toDouble(), (ax - bx).toDouble())
        var angle = Math.abs(radians * 180.0 / Math.PI)
        if (angle > 180.0) {
            angle = 360.0 - angle
        }
        return angle
    }
    
    private fun changeMode(direction: Int) {
        // Logika geser indeks (Mencegah out of bounds)
        currentModeIndex += direction
        if (currentModeIndex < 0) currentModeIndex = modesList.size - 1
        if (currentModeIndex >= modesList.size) currentModeIndex = 0

        currentTestMode = modesList[currentModeIndex]
        
        // Haptic Feedback (Getaran elegan)
        binding.root.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)

        // Reset Processor jika diperlukan
        agilityTimerProcessor.reset()
        gripSwitchProcessor.reset()
        splitStepProcessor.reset()
        
        // Update UI Text
        val modeName = currentTestMode.name.replace("_", " ")
        binding.tvCurrentMode.text = modeName
        
        // Update Overlay Visualization Mode (Explicit Cast to Ensure Type)
        (binding.overlay as org.kulturjuara.assessment.views.OverlayView).isAgilityMode = (currentTestMode == TestMode.AGILITY)
        
        binding.tvHudResult.text = "READY"
        binding.tvHudResult.setTextColor(requireContext().getColor(android.R.color.white))

        // Tampilkan tombol reset hanya untuk mode dinamis
        binding.btnReset.visibility = if (currentTestMode == TestMode.AGILITY || currentTestMode == TestMode.REACTION || currentTestMode == TestMode.GRIP_SWITCH) {
            View.VISIBLE
        } else {
            View.GONE
        }
        
        binding.overlay.updateResultText("") // Clear old text
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        try {
            _binding = FragmentVisionBinding.inflate(inflater, container, false)
            return binding.root
        } catch (e: Exception) {
            e.printStackTrace()
            val errorView = android.widget.TextView(requireContext())
            errorView.text = "Fatal Error loading Vision Layout:\n${e.message}"
            errorView.setTextColor(android.graphics.Color.RED)
            return errorView
        }
    }

    private val requestPermissionLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            startCamera()
        } else {
            android.widget.Toast.makeText(requireContext(), "Camera permission required for Vision AI", android.widget.Toast.LENGTH_LONG).show()
        }
    }

    private lateinit var userSession: org.kulturjuara.assessment.utils.UserSession
    private val firestoreRepo = org.kulturjuara.assessment.firebase.FirestoreRepository()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        if (_binding == null) return

        // Mulai sesi
        userSession = org.kulturjuara.assessment.utils.UserSession(requireContext())

        try {
            // Set mode awal
            changeMode(0)

            // Inisialisasi Detektor Swipe Layar
            gestureDetector = GestureDetector(requireContext(), object : GestureDetector.SimpleOnGestureListener() {
                private val SWIPE_THRESHOLD = 50 // Decreased threshold for easier swiping
                private val SWIPE_VELOCITY_THRESHOLD = 50

                override fun onDown(e: MotionEvent): Boolean {
                    return true
                }

                override fun onFling(e1: MotionEvent?, e2: MotionEvent, velocityX: Float, velocityY: Float): Boolean {
                    if (e1 != null) {
                        val diffX = e2.x - e1.x
                        val diffY = e2.y - e1.y
                        if (Math.abs(diffX) > Math.abs(diffY)) {
                            if (Math.abs(diffX) > SWIPE_THRESHOLD && Math.abs(velocityX) > SWIPE_VELOCITY_THRESHOLD) {
                                if (diffX > 0) {
                                    // Swipe Kanan -> Mode Sebelumnya (Left visually is previous)
                                    // User said: "Swipe Kiri/Kanan untuk ganti tes"
                                    // Normally swipe right (finger moves right) goes to "previous" item (left)
                                    changeMode(-1) 
                                } else {
                                    // Swipe Kiri -> Mode Selanjutnya
                                    changeMode(1)
                                }
                                return true
                            }
                        }
                    }
                    return false
                }
            })

            // Pasang detektor ke seluruh layar
            binding.root.setOnTouchListener { _, event ->
                gestureDetector.onTouchEvent(event)
                true
            }

            binding.btnReset.setOnClickListener {
                val btnText = binding.btnReset.text.toString()
                
                if (btnText == "SAVE TO CLOUD") {
                    // Logika Simpan ke Firestore
                    val metricValueStr = binding.tvHudResult.text.toString()
                    // Extract numeric value safely if needed, or just save the string
                    // For simplicity, we save the text. Ideally parse "10.5 s" to 10.5
                    
                    val metricKey = when (currentTestMode) {
                        TestMode.AGILITY -> "agility_t_test"
                        TestMode.GRIP_SWITCH -> "grip_switch_speed"
                        TestMode.REACTION -> "reaction_time"
                        TestMode.VERTICAL_JUMP -> "vertical_jump"
                        TestMode.SMASH -> "smash_technique"
                        else -> "unknown_metric"
                    }

                    // Ambil ID dari sesi
                    val activeId = userSession.getActiveAthleteId()

                    if (activeId != null) {
                        binding.btnReset.text = "SAVING..."
                        binding.btnReset.isEnabled = false
                        
                        firestoreRepo.updateAthleteMetric(activeId, metricKey, metricValueStr) { success, error ->
                            binding.btnReset.isEnabled = true
                            if (success) {
                                binding.tvHudResult.text = "CLOUD SYNCED ✓"
                                binding.tvHudResult.setTextColor(requireContext().getColor(android.R.color.holo_green_light))
                                binding.btnReset.text = "RESET TEST"
                                binding.root.performHapticFeedback(android.view.HapticFeedbackConstants.CONFIRM)
                            } else {
                                binding.btnReset.text = "RETRY SAVE"
                                android.widget.Toast.makeText(requireContext(), "Gagal simpan: $error", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        }
                    } else {
                        android.widget.Toast.makeText(requireContext(), "Tidak ada atlet aktif!", android.widget.Toast.LENGTH_SHORT).show()
                    }

                } else {
                    // Logika Reset Biasa
                    if (currentTestMode == TestMode.AGILITY) agilityTimerProcessor.reset()
                    if (currentTestMode == TestMode.GRIP_SWITCH) gripSwitchProcessor.reset()
                    if (currentTestMode == TestMode.REACTION) splitStepProcessor.reset()
                    binding.tvHudResult.text = "READY"
                    // Reset styling if it was green
                    binding.tvHudResult.setTextColor(requireContext().getColor(android.R.color.white))
                }
            }

            // Initialize Background Executor
            backgroundExecutor = java.util.concurrent.Executors.newSingleThreadExecutor()

            // Initialize Helper
            poseLandmarkerHelper = org.kulturjuara.assessment.PoseLandmarkerHelper(
                context = requireContext(),
                listener = object : org.kulturjuara.assessment.PoseLandmarkerHelper.LandmarkerListener {
                    override fun onError(error: String) {
                        activity?.runOnUiThread {
                            android.widget.Toast.makeText(requireContext(), error, android.widget.Toast.LENGTH_SHORT).show()
                        }
                    }

                    override fun onResults(
                        result: com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarkerResult,
                        input: com.google.mediapipe.framework.image.MPImage
                    ) {
                        activity?.runOnUiThread {
                            binding.overlay.setResults(
                                result,
                                input.height,
                                input.width,
                                com.google.mediapipe.tasks.vision.core.RunningMode.LIVE_STREAM
                            )

                            val landmarks = result.landmarks()
                            if (landmarks.isNotEmpty()) {
                                val firstPerson = landmarks[0]
                                
                                when (currentTestMode) {
                                    TestMode.SMASH -> {
                                        val analysis = contactHeightProcessor.analyze(firstPerson)
                                        binding.tvHudResult.text = "SMASH\n${analysis.quality}"
                                        binding.tvInstruction.text = "Siku: ${analysis.elbowAngleDeg.toInt()}° | Vert: ${analysis.verticalAngleDeg.toInt()}°"
                                    }
                                    TestMode.AGILITY -> {
                                        val currentTime = System.currentTimeMillis()
                                        agilityTimerProcessor.processFrame(firstPerson, currentTime)
                                        val state = agilityTimerProcessor.currentState
                                        val timeSec = agilityTimerProcessor.getLiveTimeSec(currentTime)
                                        
                                        val hudText = when (state) {
                                            org.kulturjuara.assessment.logic.AgilityTimerProcessor.TestState.IDLE -> "IDLE"
                                            org.kulturjuara.assessment.logic.AgilityTimerProcessor.TestState.READY -> "READY! ⚡"
                                            org.kulturjuara.assessment.logic.AgilityTimerProcessor.TestState.RUNNING -> String.format("%.2f s", timeSec)
                                            org.kulturjuara.assessment.logic.AgilityTimerProcessor.TestState.FINISHED -> "DONE: ${String.format("%.2f", timeSec)}s"
                                        }
                                        binding.tvHudResult.text = hudText
                                        if (state == org.kulturjuara.assessment.logic.AgilityTimerProcessor.TestState.FINISHED) {
                                            binding.root.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                            binding.btnReset.text = "SAVE TO CLOUD"
                                        }
                                    }
                                    TestMode.VERTICAL_JUMP -> {
                                        val analysis = contactHeightProcessor.analyze(firstPerson)
                                        binding.tvHudResult.text = "REACH: ${analysis.quality}"
                                    }
                                    TestMode.POSTURE -> {
                                        val p12 = firstPerson[12]
                                        val p14 = firstPerson[14]
                                        val p16 = firstPerson[16]
                                        val angle = calculateAngle(p12.x(), p12.y(), p14.x(), p14.y(), p16.x(), p16.y())
                                        binding.tvHudResult.text = "${angle.toInt()}°"
                                        binding.tvInstruction.text = "Elbow Angle"
                                    }
                                    TestMode.GRIP_SWITCH -> {
                                        gripSwitchProcessor.processFrame(firstPerson, System.currentTimeMillis())
                                        val state = gripSwitchProcessor.currentState
                                        val duration = gripSwitchProcessor.lastSwitchDurationMs
                                        
                                        val hudText = when (state) {
                                            org.kulturjuara.assessment.logic.GripSwitchProcessor.GripState.WAITING -> "WAITING"
                                            org.kulturjuara.assessment.logic.GripSwitchProcessor.GripState.FOREHAND -> "LOCKED 🔒"
                                            org.kulturjuara.assessment.logic.GripSwitchProcessor.GripState.TRANSITION -> "SWITCH!"
                                            org.kulturjuara.assessment.logic.GripSwitchProcessor.GripState.BACKHAND -> "${duration} ms"
                                        }
                                        binding.tvHudResult.text = hudText
                                        if (state == org.kulturjuara.assessment.logic.GripSwitchProcessor.GripState.BACKHAND && duration < 250) {
                                            binding.tvHudResult.setTextColor(android.graphics.Color.GREEN)
                                            binding.tvInstruction.text = "ELITE SPEED 🔥"
                                        } else {
                                            binding.tvHudResult.setTextColor(android.graphics.Color.parseColor("#FFD700"))
                                            binding.tvInstruction.text = "Forehand -> Backhand Test"
                                        }
                                    }
                                    TestMode.REACTION -> {
                                        val currentTime = System.currentTimeMillis()
                                        splitStepProcessor.processFrame(firstPerson, currentTime)
                                        val state = splitStepProcessor.currentState
                                        val reactionTime = splitStepProcessor.reactionTimeMs
                                        
                                        val hudText = when (state) {
                                            org.kulturjuara.assessment.logic.SplitStepProcessor.ReactionState.IDLE -> "STAND"
                                            org.kulturjuara.assessment.logic.SplitStepProcessor.ReactionState.WAITING_SIGNAL -> "WAIT..."
                                            org.kulturjuara.assessment.logic.SplitStepProcessor.ReactionState.SIGNAL_ON -> {
                                                 binding.root.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                "GO!!! ⚡"
                                            }
                                            org.kulturjuara.assessment.logic.SplitStepProcessor.ReactionState.REACTED -> "${reactionTime} ms"
                                        }
                                        binding.tvHudResult.text = hudText
                                        if (state == org.kulturjuara.assessment.logic.SplitStepProcessor.ReactionState.SIGNAL_ON) {
                                            binding.tvHudResult.setTextColor(android.graphics.Color.GREEN)
                                        } else {
                                            binding.tvHudResult.setTextColor(android.graphics.Color.parseColor("#FFD700"))
                                        }
                                    }
                                    TestMode.ARM_SPAN -> {
                                        val athleteHeightCm = 170.0 
                                        val result = armSpanProcessor.analyze(firstPerson, athleteHeightCm)
                                        if (result.isCalibrated && result.armSpanCm > 0) {
                                            binding.tvHudResult.text = "${String.format("%.1f", result.armSpanCm)} cm"
                                        } else {
                                            binding.tvHudResult.text = "ALIGN"
                                        }
                                        binding.tvInstruction.text = "T-Pose for Arm Span"
                                    }
                                }
                            }
                        }
                    }
                }
            )
            
            if (androidx.core.content.ContextCompat.checkSelfPermission(
                    requireContext(),
                    android.Manifest.permission.CAMERA
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                startCamera()
            } else {
                requestPermissionLauncher.launch(android.Manifest.permission.CAMERA)
            }

        } catch (e: Exception) {
            e.printStackTrace()
            android.util.Log.e("VisionFragment", "Crash in onViewCreated: ${e.message}")
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = androidx.camera.lifecycle.ProcessCameraProvider.getInstance(requireContext())
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()
            val preview = androidx.camera.core.Preview.Builder().build()
            val cameraSelector = androidx.camera.core.CameraSelector.DEFAULT_BACK_CAMERA

            preview.setSurfaceProvider(binding.viewFinder.surfaceProvider)

            val imageAnalysis = androidx.camera.core.ImageAnalysis.Builder()
                .setTargetResolution(android.util.Size(640, 480)) // VGA Resolution for High FPS
                .setBackpressureStrategy(androidx.camera.core.ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(androidx.camera.core.ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .build()

            var bitmapBuffer: android.graphics.Bitmap? = null

            imageAnalysis.setAnalyzer(backgroundExecutor) { imageProxy ->
                 if (isAdded) {
                    // Reuse Bitmap to prevent Garbage Collection stutter
                    if (bitmapBuffer == null || bitmapBuffer?.width != imageProxy.width || bitmapBuffer?.height != imageProxy.height) {
                        bitmapBuffer = android.graphics.Bitmap.createBitmap(
                            imageProxy.width,
                            imageProxy.height,
                            android.graphics.Bitmap.Config.ARGB_8888
                        )
                    }
                    
                    imageProxy.use { 
                        bitmapBuffer?.copyPixelsFromBuffer(imageProxy.planes[0].buffer) 
                    }
                    
                    // Pass the reused bitmap
                    bitmapBuffer?.let { poseLandmarkerHelper.detectLiveStream(it, false) }
                 } else {
                     imageProxy.close()
                 }
            }

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    viewLifecycleOwner,
                    cameraSelector,
                    preview,
                    imageAnalysis
                )
            } catch (exc: Exception) {
                android.util.Log.e("VisionFragment", "Use case binding failed", exc)
            }

        }, androidx.core.content.ContextCompat.getMainExecutor(requireContext()))
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
        poseLandmarkerHelper.clear()
        if (::backgroundExecutor.isInitialized) {
            backgroundExecutor.shutdown()
        }
    }
}
