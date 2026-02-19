package org.kulturjuara.assessment

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import org.kulturjuara.assessment.databinding.ActivityDashboardBinding

class DashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDashboardBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            binding = ActivityDashboardBinding.inflate(layoutInflater)
            setContentView(binding.root)

            android.widget.Toast.makeText(this, "Welcome to Dashboard", android.widget.Toast.LENGTH_SHORT).show()

            val navHostFragment = supportFragmentManager
                .findFragmentById(R.id.nav_host_fragment) as? NavHostFragment 
                ?: throw IllegalStateException("NavHostFragment not found!")
                
            val navController = navHostFragment.navController

            binding.bottomNav.setupWithNavController(navController)

            // Dynamic Menu Visibility - REMOVED for Superapp Design
            // Vision and Journal are now in the Home Dashboard Grid
        } catch (e: Exception) {
            e.printStackTrace()
            android.widget.Toast.makeText(this, "Error: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
        }
    }
}
