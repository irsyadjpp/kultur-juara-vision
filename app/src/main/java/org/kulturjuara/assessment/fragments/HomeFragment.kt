package org.kulturjuara.assessment.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import org.kulturjuara.assessment.databinding.FragmentHomeBinding

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        
        // Correct usage of findNavController extension
        val navController = androidx.navigation.fragment.NavHostFragment.findNavController(this)
        
        _binding!!.btnFeatureVision.setOnClickListener {
            // Using ID from nav_graph.xml
            navController.navigate(org.kulturjuara.assessment.R.id.nav_vision)
        }
        
        _binding!!.btnFeatureJournal.setOnClickListener {
            navController.navigate(org.kulturjuara.assessment.R.id.nav_journal)
        }
        
        return binding.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
