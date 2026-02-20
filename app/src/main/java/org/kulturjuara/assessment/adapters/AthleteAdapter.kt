package org.kulturjuara.assessment.adapters

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import org.kulturjuara.assessment.R
import org.kulturjuara.assessment.model.Athlete

class AthleteAdapter(
    private var athletes: List<Athlete>,
    private val onAthleteClick: (Athlete) -> Unit
) : RecyclerView.Adapter<AthleteAdapter.AthleteViewHolder>() {

    fun updateData(newAthletes: List<Athlete>) {
        athletes = newAthletes
        notifyDataSetChanged()
    }

    class AthleteViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivAvatar: ImageView = view.findViewById(R.id.ivAvatar)
        val tvName: TextView = view.findViewById(R.id.tvName)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AthleteViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_athlete, parent, false)
        return AthleteViewHolder(view)
    }

    override fun onBindViewHolder(holder: AthleteViewHolder, position: Int) {
        val athlete = athletes[position]
        
        // Map fullName to name logic
        val displayName = if (athlete.fullName.isNotEmpty()) athlete.fullName.split(" ").first() else "Coach"
        holder.tvName.text = displayName

        if (athlete.isAction) {
            // Desain Khusus untuk Tombol "Scan ID" (Warna Emas)
            holder.ivAvatar.setImageResource(android.R.drawable.ic_menu_search)
            holder.ivAvatar.setBackgroundResource(R.drawable.bg_circle_icon_yellow)
            holder.ivAvatar.setColorFilter(Color.parseColor("#000000")) // Ikon warna hitam
            holder.tvName.text = athlete.fullName // Use full text for action (e.g. "Scan ID")
            holder.tvName.setTextColor(Color.parseColor("#FFD700"))
        } else {
            // Desain Normal untuk Atlet (Abu-abu / Putih)
            holder.ivAvatar.setImageResource(android.R.drawable.ic_menu_camera) // Nanti bisa diganti URL Foto
            holder.ivAvatar.setBackgroundResource(R.drawable.bg_circle_icon_gray)
            holder.ivAvatar.setColorFilter(Color.parseColor("#FFFFFF"))
            holder.tvName.setTextColor(Color.parseColor("#FFFFFF"))
        }

        holder.itemView.setOnClickListener {
            onAthleteClick(athlete)
        }
    }

    override fun getItemCount() = athletes.size
}
