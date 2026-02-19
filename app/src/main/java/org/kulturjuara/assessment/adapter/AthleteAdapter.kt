package org.kulturjuara.assessment.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import org.kulturjuara.assessment.databinding.ItemAthleteBinding
import org.kulturjuara.assessment.model.Athlete

class AthleteAdapter(
    private var athletes: List<Athlete>,
    private val onAthleteClick: (Athlete) -> Unit
) : RecyclerView.Adapter<AthleteAdapter.AthleteViewHolder>() {

    fun updateData(newAthletes: List<Athlete>) {
        athletes = newAthletes
        notifyDataSetChanged()
    }

    inner class AthleteViewHolder(private val binding: ItemAthleteBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(athlete: Athlete) {
            binding.tvAthleteName.text = athlete.fullName
            binding.tvStatus.text = (athlete.initialStatus ?: "READY").uppercase()
            
            // Create initials
            val initials = athlete.fullName.split(" ")
                .take(2)
                .mapNotNull { it.firstOrNull() }
                .joinToString("")
                .uppercase()
            binding.tvInitials.text = initials

            binding.root.setOnClickListener {
                onAthleteClick(athlete)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AthleteViewHolder {
        val binding = ItemAthleteBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return AthleteViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AthleteViewHolder, position: Int) {
        holder.bind(athletes[position])
    }

    override fun getItemCount(): Int = athletes.size
}
