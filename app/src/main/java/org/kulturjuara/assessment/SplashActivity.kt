package org.kulturjuara.assessment

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth

class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        // Gen-Z Pulse Animation
        val logo = findViewById<android.view.View>(R.id.ivLogo)
        val pulseX = android.animation.ObjectAnimator.ofFloat(logo, "scaleX", 1f, 1.1f, 1f)
        pulseX.duration = 1500
        pulseX.repeatCount = android.animation.ValueAnimator.INFINITE
        pulseX.start()
        
        val pulseY = android.animation.ObjectAnimator.ofFloat(logo, "scaleY", 1f, 1.1f, 1f)
        pulseY.duration = 1500
        pulseY.repeatCount = android.animation.ValueAnimator.INFINITE
        pulseY.start()

        // Simulate "Zero-Load" Time (avoid spinners)
        // Wait 1s for animation, then check auth
        Handler(Looper.getMainLooper()).postDelayed({
            checkLogin()
        }, 1000)
    }

    private fun checkLogin() {
        val user = FirebaseAuth.getInstance().currentUser
        if (user != null) {
            // User is signed in -> Try Biometric Instant Login
            promptBiometric()
        } else {
            // No user -> Go to Login (PIN)
            navigateToLogin()
        }
    }

    private fun promptBiometric() {
        val executor = ContextCompat.getMainExecutor(this)
        val biometricPrompt = BiometricPrompt(this, executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    // "Frictionless" Entry
                    navigateToDashboard()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    // If error (e.g., no hardware, canceled), fallback to PIN
                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED) {
                        // Only navigate if not canceled manually, or maybe always navigate?
                        // If user cancels, they prob want to close or use PIN.
                        navigateToLogin()
                    }
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    // Fingerprint failed (wrong finger). Stay on prompt.
                }
            })

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Welcome Back, Coach")
            .setSubtitle("Instant Access")
            .setNegativeButtonText("Use PIN")
            .build()

        try {
             biometricPrompt.authenticate(promptInfo)
        } catch (e: Exception) {
             navigateToLogin()
        }
    }

    private fun navigateToDashboard() {
        val intent = Intent(this, DashboardActivity::class.java)
        // Clear back stack so back button doesn't return to Splash
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    private fun navigateToLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}
