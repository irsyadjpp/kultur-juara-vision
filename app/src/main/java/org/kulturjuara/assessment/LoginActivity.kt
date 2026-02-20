package org.kulturjuara.assessment

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import java.util.concurrent.Executor

class LoginActivity : AppCompatActivity() {

    private lateinit var executor: Executor
    private lateinit var biometricPrompt: BiometricPrompt
    private lateinit var promptInfo: BiometricPrompt.PromptInfo

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Set tema gelap penuh untuk kesan futuristik sejak awal
        setContentView(R.layout.activity_login) 

        executor = ContextCompat.getMainExecutor(this)

        // 1. Setup Biometric Callback
        biometricPrompt = BiometricPrompt(this, executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    // Don't show toast for user cancel (often happens if they want to type PIN)
                    if (errorCode != BiometricPrompt.ERROR_USER_CANCELED && errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON) {
                         Toast.makeText(applicationContext, "Autentikasi Error: $errString", Toast.LENGTH_SHORT).show()
                    }
                }

                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    // LOGIN BERHASIL -> Masuk via Firebase Auth
                    Toast.makeText(applicationContext, "Akses Diberikan", Toast.LENGTH_SHORT).show()
                    signInAnonymously()
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    Toast.makeText(applicationContext, "Sidik jari tidak dikenali", Toast.LENGTH_SHORT).show()
                }
            })

        // 2. Desain Tampilan Prompt UI
        promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Kultur Juara Vision")
            .setSubtitle("Autentikasi Pelatih")
            .setDescription("Gunakan sidik jari atau wajah Anda untuk mengakses data atlet YKJI.")
            .setNegativeButtonText("Gunakan PIN/Password")
            .build()

        // 3. Langsung panggil prompt saat layar dibuka (Zero-Friction)
        try {
            checkAndAuthenticate()
        } catch (e: Exception) {
            e.printStackTrace()
            // Fallback jika terjadi error aneh pada Biometrics init
            signInAnonymously()
        }
    }

    private fun checkAndAuthenticate() {
        val biometricManager = BiometricManager.from(this)
        when (biometricManager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG or BiometricManager.Authenticators.DEVICE_CREDENTIAL)) {
            BiometricManager.BIOMETRIC_SUCCESS -> {
                biometricPrompt.authenticate(promptInfo)
            }
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE, BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> {
                // Fallback: Skip Auth for MVP but ensure Firebase Auth
                 signInAnonymously()
            }
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> {
                Toast.makeText(this, "Silakan daftarkan sidik jari di pengaturan HP Anda terlebih dahulu", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun signInAnonymously() {
        val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
        val currentUser = auth.currentUser
        
        if (currentUser != null) {
             // User already signed in -> Check Role & Route
             checkRoleAndRoute(currentUser.uid)
             return
        }

        Toast.makeText(this, "Menghubungkan ke Database...", Toast.LENGTH_SHORT).show()
        auth.signInAnonymously()
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    // Sign in success -> Check Role & Route
                    val uid = task.result?.user?.uid
                    if (uid != null) {
                        checkRoleAndRoute(uid)
                    } else {
                         // Should not happen
                         Toast.makeText(this, "Error: UID null", Toast.LENGTH_SHORT).show()
                    }
                } else {
                    // If sign in fails, display a message to the user.
                    Toast.makeText(baseContext, "Gagal koneksi database: ${task.exception?.message}",
                        Toast.LENGTH_SHORT).show()
                }
            }
    }

    private fun checkRoleAndRoute(uid: String) {
        val repo = org.kulturjuara.assessment.firebase.FirestoreRepository()
        
        repo.getUserRole(uid) { role ->
            val intent = when (role.lowercase()) {
                "athlete" -> Intent(this, AthleteDashboardActivity::class.java)
                "admin" -> Intent(this, AdminDashboardActivity::class.java)
                "parent" -> Intent(this, ParentDashboardActivity::class.java)
                else -> Intent(this, DashboardActivity::class.java) // Default to Coach
            }
            startActivity(intent)
            finish()
        }
    }
}
