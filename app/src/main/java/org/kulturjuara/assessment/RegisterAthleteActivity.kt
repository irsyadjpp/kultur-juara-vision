package org.kulturjuara.assessment

import android.os.Bundle
import android.widget.ImageView
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import org.kulturjuara.assessment.firebase.FirestoreRepository
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RegisterAthleteActivity : AppCompatActivity() {

    private val firestoreRepo = FirestoreRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register_athlete)

        val btnBack = findViewById<ImageView>(R.id.btnBack)
        val btnSave = findViewById<MaterialButton>(R.id.btnSaveAthlete)

        btnBack.setOnClickListener { finish() }

        btnSave.setOnClickListener {
            saveAthleteToCloud()
        }
    }

    private fun saveAthleteToCloud() {
        // 1. Ambil Data dari UI
        val fullName = findViewById<TextInputEditText>(R.id.etFullName).text.toString().trim()
        val nickname = findViewById<TextInputEditText>(R.id.etNickname).text.toString().trim()
        
        val heightStr = findViewById<TextInputEditText>(R.id.etHeight).text.toString()
        val weightStr = findViewById<TextInputEditText>(R.id.etWeight).text.toString()

        val rgGender = findViewById<RadioGroup>(R.id.rgGender)
        val gender = if (rgGender.checkedRadioButtonId == R.id.rbMale) "Laki-laki" else "Perempuan"

        val rgHand = findViewById<RadioGroup>(R.id.rgHand)
        val dominantHand = if (rgHand.checkedRadioButtonId == R.id.rbRight) "Kanan" else "Kiri"

        // 2. Validasi Form
        if (fullName.isEmpty() || nickname.isEmpty() || heightStr.isEmpty() || weightStr.isEmpty()) {
            Toast.makeText(this, "Harap isi semua data dasar!", Toast.LENGTH_SHORT).show()
            return
        }

        // 3. Ubah ke format HashMap sesuai dengan Schema Website Anda (src/lib/schemas/athlete.ts)
        val currentDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        
        val athleteData = hashMapOf<String, Any>(
            "fullName" to fullName,
            "nickname" to nickname,
            "gender" to gender,
            "dominantHand" to dominantHand,
            "ant_height_cm" to heightStr.toDouble(),
            "ant_weight_kg" to weightStr.toDouble(),
            // Field status awal agar di web terbaca sebagai atlet baru
            "registrationDate" to currentDate,
            "level" to "Fundamental", 
            "category" to "U-11" // Contoh default, bisa diubah nanti di web
        )

        // 4. Proses Simpan & Loading State
        val btnSave = findViewById<MaterialButton>(R.id.btnSaveAthlete)
        btnSave.text = "SYNCING TO CLOUD..."
        btnSave.isEnabled = false

        firestoreRepo.registerAthlete(athleteData) { success, idOrError ->
            btnSave.isEnabled = true
            if (success) {
                Toast.makeText(this, "Berhasil ditambahkan! ID: $idOrError", Toast.LENGTH_LONG).show()
                finish() // Tutup layar, kembali ke Dashboard
            } else {
                btnSave.text = "RETRY SAVE"
                Toast.makeText(this, "Gagal: $idOrError", Toast.LENGTH_LONG).show()
            }
        }
    }
}
