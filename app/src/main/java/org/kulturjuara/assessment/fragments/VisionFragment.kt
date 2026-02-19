package org.kulturjuara.assessment.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import org.kulturjuara.assessment.databinding.FragmentVisionBinding

class VisionFragment : Fragment() {

    private var _binding: FragmentVisionBinding? = null
    private val binding get() = _binding!!

    private lateinit var poseLandmarkerHelper: org.kulturjuara.assessment.PoseLandmarkerHelper
    private var contactHeightProcessor = org.kulturjuara.assessment.logic.ContactHeightProcessor()
    private var agilityTimerProcessor = org.kulturjuara.assessment.logic.AgilityTimerProcessor()
    
    // Background Executor for Image Analysis
    private lateinit var backgroundExecutor: java.util.concurrent.ExecutorService
    
    // Testing State
    private enum class TestMode { SMASH, AGILITY, VERTICAL_JUMP, POSTURE }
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
            android.util.Log.e("VisionFragment", "Crash in onCreateView: ${e.message}")
            
            // Return a simple Error View instead of crashing
            val errorView = android.widget.TextView(requireContext())
            errorView.text = "Fatal Error loading Vision Layout:\n${e.message}"
            errorView.setTextColor(android.graphics.Color.RED)
            errorView.textSize = 20f
            errorView.gravity = android.view.Gravity.CENTER
            errorView.setBackgroundColor(android.graphics.Color.BLACK)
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

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        if (_binding == null) return // Stop if inflation failed

        try {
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
                            // Pass to Overlay for drawing
                            binding.overlay.setResults(
                                result,
                                input.height,
                                input.width,
                                com.google.mediapipe.tasks.vision.core.RunningMode.LIVE_STREAM
                            )

                            // Logic Processing
                            val landmarks = result.landmarks()
                            if (landmarks.isNotEmpty()) {
                                val firstPerson = landmarks[0]
                                
                                when (currentTestMode) {
                                    TestMode.SMASH -> {
                                        val analysis = contactHeightProcessor.analyze(firstPerson)
                                        binding.overlay.updateResultText("Smash Height: ${analysis.quality}")
                                    }
                                    TestMode.AGILITY -> {
                                        agilityTimerProcessor.processFrame(firstPerson, System.currentTimeMillis())
                                        val time = agilityTimerProcessor.getLiveTimeSec(System.currentTimeMillis())
                                        val state = agilityTimerProcessor.currentState
                                        binding.overlay.updateResultText("Agility Time: ${String.format("%.2f", time)}s ($state)")
                                    }
                                    TestMode.VERTICAL_JUMP -> {
                                        // Reusing ContactHeight logic for Jump Height approximation
                                        val analysis = contactHeightProcessor.analyze(firstPerson)
                                        binding.overlay.updateResultText("Jump Reach: ${analysis.quality}")
                                    }
                                    TestMode.POSTURE -> {
                                        // Simple Elbow Angle Calculation (Right Arm)
                                        // 12=Right Shoulder, 14=Right Elbow, 16=Right Wrist
                                        val p12 = firstPerson[12]
                                        val p14 = firstPerson[14]
                                        val p16 = firstPerson[16]
                                        
                                        val angle = calculateAngle(
                                            p12.x(), p12.y(),
                                            p14.x(), p14.y(),
                                            p16.x(), p16.y()
                                        )
                                        binding.overlay.updateResultText("Elbow Angle: ${angle.toInt()}°")
                                    }
                                }
                            }
                        }
                    }
                }
            )
            
            // Start Camera with Permission Check
            if (androidx.core.content.ContextCompat.checkSelfPermission(
                    requireContext(),
                    android.Manifest.permission.CAMERA
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                startCamera()
            } else {
                requestPermissionLauncher.launch(android.Manifest.permission.CAMERA)
            }
            
            // HUD Animation (Entry) - Safely
            binding.chipGroupMode.translationY = 200f
            binding.chipGroupMode.animate().translationY(0f).setDuration(500).start()
            
            // Pulse Animation for Overlay Border (using OverlayView directly)
            val pulse = android.animation.ObjectAnimator.ofFloat(binding.overlay, "alpha", 0.8f, 1.0f, 0.8f)
            pulse.duration = 2000
            pulse.repeatCount = android.animation.ValueAnimator.INFINITE
            pulse.start()
            
            // UI Listeners
             binding.chipGroupMode.setOnCheckedChangeListener { group, checkedId ->
                when (checkedId) {
                    org.kulturjuara.assessment.R.id.chipSmash -> {
                        currentTestMode = TestMode.SMASH
                        binding.btnReset.visibility = View.GONE
                    }
                    org.kulturjuara.assessment.R.id.chipAgility -> {
                        currentTestMode = TestMode.AGILITY
                        binding.btnReset.visibility = View.VISIBLE
                    }
                     else -> {
                        // Handle new dynamic IDs or IDs not yet in R class if we haven't compiled
                        val chip = group.findViewById<com.google.android.material.chip.Chip>(checkedId)
                         if (chip?.text == "VERT. JUMP") {
                             currentTestMode = TestMode.VERTICAL_JUMP
                             binding.btnReset.visibility = View.GONE
                         } else if (chip?.text == "POSTURE") {
                             currentTestMode = TestMode.POSTURE
                             binding.btnReset.visibility = View.GONE
                         }
                     }
                }
            }
            
            binding.btnReset.setOnClickListener {
                agilityTimerProcessor.reset()
                binding.overlay.updateResultText("Time: 0.00s (IDLE)")
            }

        } catch (e: Exception) {
            e.printStackTrace()
            android.util.Log.e("VisionFragment", "Crash in onViewCreated: ${e.message}")
            android.widget.Toast.makeText(requireContext(), "Error starting Vision: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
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
                .setTargetAspectRatio(androidx.camera.core.AspectRatio.RATIO_4_3)
                .setBackpressureStrategy(androidx.camera.core.ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(androidx.camera.core.ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .build()

            imageAnalysis.setAnalyzer(backgroundExecutor) { imageProxy ->
                // Convert ImageProxy to Bitmap
                 if (isAdded) { // Safety check
                    val bitmapBuffer = android.graphics.Bitmap.createBitmap(
                        imageProxy.width,
                        imageProxy.height,
                        android.graphics.Bitmap.Config.ARGB_8888
                    )
                    imageProxy.use { bitmapBuffer.copyPixelsFromBuffer(imageProxy.planes[0].buffer) }
                    
                    // Pass to Helper
                    poseLandmarkerHelper.detectLiveStream(bitmapBuffer, false)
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
