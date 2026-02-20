package org.kulturjuara.assessment.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import org.kulturjuara.assessment.R
import org.kulturjuara.assessment.adapters.AthleteAdapter
import org.kulturjuara.assessment.databinding.FragmentHomeBinding
import org.kulturjuara.assessment.model.Athlete

class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        val navController = findNavController()
        
        // 1. Setup Giant Card (Hero Action)
        binding.btnStartAi.setOnClickListener {
            navController.navigate(R.id.nav_vision)
        }
        
        // 2. Setup Quick Roster
        setupQuickRoster(navController)
        
        // 3. Greeting (Hardcoded for now as per design)
        // binding.tvGreeting.text = ... already set in XML
    }

    private fun setupQuickRoster(navController: androidx.navigation.NavController) {
        val dummyRoster = listOf(
            Athlete(id = "1", fullName = "Budi Santoso", ant_height_cm = 175.0, ant_weight_kg = 70.0, gender = "Laki-laki"),
            Athlete(id = "2", fullName = "Siti Aisyah", ant_height_cm = 165.0, ant_weight_kg = 55.0, gender = "Perempuan"),
            Athlete(id = "3", fullName = "Rizky Febian", ant_height_cm = 180.0, ant_weight_kg = 75.0, gender = "Laki-laki"),
            Athlete(id = "4", fullName = "Dewi Persik", ant_height_cm = 160.0, ant_weight_kg = 50.0, gender = "Perempuan"),
            Athlete(id = "5", fullName = "Agus Yudhoyono", ant_height_cm = 178.0, ant_weight_kg = 72.0, gender = "Laki-laki")
        )

        val adapter = org.kulturjuara.assessment.adapters.AthleteAdapter(dummyRoster) { athlete ->
            // On Click -> Go to Vision (maybe pass data later)
            navController.navigate(R.id.nav_vision)
        }

        binding.rvQuickRoster.layoutManager = LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false)
        binding.rvQuickRoster.adapter = adapter
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
