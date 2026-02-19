package org.kulturjuara.assessment.fragments

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.google.firebase.auth.FirebaseAuth
import org.kulturjuara.assessment.LoginActivity
import org.kulturjuara.assessment.databinding.FragmentProfileBinding

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        try {
            _binding = FragmentProfileBinding.inflate(inflater, container, false)

            binding.btnLogout.setOnClickListener {
                FirebaseAuth.getInstance().signOut()
                val intent = Intent(requireContext(), LoginActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
            }
            
            // Entry Animation
            binding.cardContainer.translationY = 500f
            binding.cardContainer.alpha = 0f
            binding.cardContainer.animate()
                .translationY(0f)
                .alpha(1f)
                .setDuration(600)
                .setInterpolator(android.view.animation.OvershootInterpolator(1.2f))
                .start()
            
            return binding.root
        } catch (e: Exception) {
            e.printStackTrace()
            android.widget.Toast.makeText(requireContext(), "Error loading Profile: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
            return View(requireContext())
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
