package org.kulturjuara.assessment.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import org.kulturjuara.assessment.databinding.FragmentJournalBinding

class JournalFragment : Fragment() {

    private var _binding: FragmentJournalBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
         try {
            _binding = FragmentJournalBinding.inflate(inflater, container, false)
            
            // Staggered Animation
            binding.root.post {
                val scrollView = binding.root.getChildAt(2) as? android.widget.ScrollView // Index 2 based on XML (TextView, TextView, ScrollView)
                val linearLayout = scrollView?.getChildAt(0) as? android.widget.LinearLayout
                
                linearLayout?.let { layout ->
                    for (i in 0 until layout.childCount) {
                        val child = layout.getChildAt(i)
                        child.translationX = 1000f
                        child.alpha = 0f
                        child.animate()
                            .translationX(0f)
                            .alpha(1f)
                            .setStartDelay(i * 100L) // Stagger by 100ms
                            .setDuration(400)
                            .setInterpolator(android.view.animation.DecelerateInterpolator())
                            .start()
                    }
                }
                
                // Animate Header Pulse
                val header = binding.tvJournalHeader
                val pulse = android.animation.ObjectAnimator.ofFloat(header, "alpha", 1f, 0.5f, 1f)
                pulse.duration = 2000
                pulse.repeatCount = android.animation.ValueAnimator.INFINITE
                pulse.start()
            }

            return binding.root
        } catch (e: Exception) {
            e.printStackTrace()
             android.widget.Toast.makeText(requireContext(), "Error loading Journal: ${e.message}", android.widget.Toast.LENGTH_LONG).show()
            return View(requireContext())
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
