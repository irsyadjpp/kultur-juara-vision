package org.kulturjuara.assessment

import android.content.res.ColorStateList
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.slider.Slider
import org.kulturjuara.assessment.firebase.FirestoreRepository
import org.kulturjuara.assessment.utils.UserSession
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AthleteDashboardActivity : AppCompatActivity() {

    private val firestoreRepo = FirestoreRepository()
    private lateinit var userSession: UserSession

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_athlete_dashboard)

        userSession = UserSession(this)

        // Asumsi atlet sudah login dan ID-nya tersimpan di session
        val athleteName = userSession.getActiveAthleteName() ?: "Champ"
        val tvGreeting = findViewById<TextView>(R.id.tvAthleteGreeting)
        if (tvGreeting != null) {
            tvGreeting.text = "Morning, $athleteName!"
        }

        setupSliders()
        setupSubmitButton()
    }

    private fun setupSliders() {
        val sliderSleep = findViewById<Slider>(R.id.sliderSleep)
        val tvSleepValue = findViewById<TextView>(R.id.tvSleepValue)

        val sliderDoms = findViewById<Slider>(R.id.sliderDoms)
        val tvDomsValue = findViewById<TextView>(R.id.tvDomsValue)

        val sliderUrine = findViewById<Slider>(R.id.sliderUrine)
        val tvUrineValue = findViewById<TextView>(R.id.tvUrineValue)

        // Interaksi Real-time Slider Tidur
        sliderSleep.addOnChangeListener { _, value, fromUser ->
            if (fromUser) sliderSleep.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            val hours = value.toInt()
            tvSleepValue.text = when {
                hours < 6 -> "$hours Jam (Kurang Tidur - Bahaya Cedera)"
                hours in 6..8 -> "$hours Jam (Optimal)"
                else -> "$hours Jam (Sangat Cukup)"
            }
        }

        // Interaksi Real-time Slider DOMS (Otot)
        sliderDoms.addOnChangeListener { _, value, fromUser ->
            if (fromUser) sliderDoms.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            val doms = value.toInt()
            tvDomsValue.text = when (doms) {
                in 1..3 -> "Level $doms (Ringan - Siap tempur)"
                in 4..6 -> "Level $doms (Sedang - Butuh pemanasan ekstra)"
                in 7..10 -> "Level $doms (Berat - Fokus recovery hari ini)"
                else -> "Level $doms"
            }
            // Ubah warna track jika bahaya
            if (doms >= 7) {
                 sliderDoms.trackActiveTintList = ColorStateList.valueOf(getColor(android.R.color.holo_red_light))
            } else {
                 sliderDoms.trackActiveTintList = ColorStateList.valueOf(getColor(R.color.brand_gold))
            }
        }

        // Interaksi Real-time Slider Urin
        sliderUrine.addOnChangeListener { _, value, fromUser ->
            if (fromUser) sliderUrine.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            val urine = value.toInt()
            tvUrineValue.text = when (urine) {
                1 -> "Bening (Hidrasi Sangat Baik)"
                2 -> "Kuning Pucat (Hidrasi Baik)"
                3 -> "Kuning Gelap (Mulai Dehidrasi)"
                4 -> "Kecoklatan (Dehidrasi Berat - Minum Sekarang!)"
                5 -> "Sangat Gelap (Bahaya Medis)"
                else -> "Level $urine"
            }
        }
    }

    private fun setupSubmitButton() {
        val btnSubmit = findViewById<MaterialButton>(R.id.btnSubmitJournal)
        btnSubmit.setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            btnSubmit.isEnabled = false
            btnSubmit.text = "SYNCING..."

            // Ambil data dari slider
            val sleepHours = findViewById<Slider>(R.id.sliderSleep).value.toInt()
            val domsLevel = findViewById<Slider>(R.id.sliderDoms).value.toInt()
            val urineColor = findViewById<Slider>(R.id.sliderUrine).value.toInt()

            val athleteId = userSession.getActiveAthleteId() ?: "UNKNOWN_ID"
            val todayDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

            val journalData = hashMapOf<String, Any>(
                "date" to todayDate,
                "averageSleepHours" to sleepHours,
                "rec_doms_perceived" to domsLevel,
                "nut_urine_color" to urineColor
            )

            // Idealnya Anda membuat fungsi khusus di FirestoreRepository untuk menyimpan sub-collection "journals"
            // Untuk contoh ini, kita asumsikan menggunakan fungsi update standar
            firestoreRepo.updateAthleteMetric(athleteId, "last_journal_entry", journalData) { success, _ ->
                if (success) {
                    btnSubmit.text = "JOURNAL SAVED ✓"
                    btnSubmit.setBackgroundColor(getColor(android.R.color.holo_green_dark))
                    Toast.makeText(this, "Great job! Have a good training.", Toast.LENGTH_LONG).show()
                } else {
                    btnSubmit.isEnabled = true
                    btnSubmit.text = "RETRY SYNC"
                    Toast.makeText(this, "Gagal menyimpan. Cek koneksi.", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}
