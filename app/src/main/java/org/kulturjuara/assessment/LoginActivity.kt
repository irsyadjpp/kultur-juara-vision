package org.kulturjuara.assessment

import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import org.kulturjuara.assessment.databinding.ActivityLoginBinding
import org.kulturjuara.assessment.utils.UserSession

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val correctPin = "113125"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnLogin.setOnClickListener {
            val enteredPin = binding.etPin.text?.toString() ?: ""
            if (enteredPin == correctPin) {
                loginSuccess()
            } else {
                showError()
            }
        }
    }

    private fun loginSuccess() {
        // Set Default Role to 'coach' for testing, so Vision feature is visible
        UserSession.userRole = "coach"
        UserSession.userId = "test-coach-id"

        Toast.makeText(this, "Login Success. Opening Dashboard...", Toast.LENGTH_SHORT).show()

        val intent = Intent(this, DashboardActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    private fun showError() {
        Toast.makeText(this, "ACCESS DENIED: PIN INCORRECT", Toast.LENGTH_SHORT).show()
        
        // Shake Animation
        ObjectAnimator.ofFloat(binding.etPin, "translationX", 0f, 25f, -25f, 25f, -25f, 15f, -15f, 6f, -6f, 0f)
            .setDuration(500)
            .start()
            
        binding.etPin.text?.clear()
    }
}
