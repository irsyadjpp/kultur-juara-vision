package org.kulturjuara.assessment

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.firestore.FirebaseFirestore
import org.kulturjuara.assessment.adapters.AthleteAdapter
import org.kulturjuara.assessment.databinding.ActivityAthleteSelectionBinding
import org.kulturjuara.assessment.model.Athlete

class AthleteSelectionActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAthleteSelectionBinding
    private val db = FirebaseFirestore.getInstance()
    private lateinit var adapter: AthleteAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAthleteSelectionBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        fetchAthletes()
    }

    private fun setupRecyclerView() {
        adapter = AthleteAdapter(emptyList()) { athlete ->
            val intent = Intent(this, MainActivity::class.java).apply {
                putExtra("ATHLETE_NAME", athlete.fullName)
            }
            startActivity(intent)
        }

        binding.rvAthletes.layoutManager = LinearLayoutManager(this)
        binding.rvAthletes.adapter = adapter
    }

    private fun fetchAthletes() {
        binding.progressBar.visibility = View.VISIBLE
        binding.rvAthletes.visibility = View.GONE

        db.collection("athletes")
            .get()
            .addOnSuccessListener { result ->
                val athleteList = result.map { document ->
                    document.toObject(Athlete::class.java) // .copy(id = document.id) if needed, but Firestore object mapping usually handles fields if they match
                }
                adapter.updateData(athleteList)
                binding.progressBar.visibility = View.GONE
                binding.rvAthletes.visibility = View.VISIBLE
                
                if (athleteList.isEmpty()) {
                    Toast.makeText(this, "No athletes found in database.", Toast.LENGTH_LONG).show()
                }
            }
            .addOnFailureListener { exception ->
                binding.progressBar.visibility = View.GONE
                Toast.makeText(this, "Error: ${exception.message}", Toast.LENGTH_LONG).show()
            }
    }
}
