package org.kulturjuara.assessment

import android.content.Intent
import android.os.Bundle
import android.view.HapticFeedbackConstants
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import org.kulturjuara.assessment.adapters.AthleteAdapter
import org.kulturjuara.assessment.model.Athlete

class DashboardActivity : AppCompatActivity() {

    private lateinit var userSession: org.kulturjuara.assessment.utils.UserSession // Deklarasikan session

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard)

        userSession = org.kulturjuara.assessment.utils.UserSession(this) // Inisialisasi session

        // setupQuickRoster() dipindah ke onResume agar auto-refresh saat kembali dari Register

        val btnStartAi = findViewById<MaterialCardView>(R.id.btnStartAi)
        btnStartAi.setOnClickListener { view ->
            // Cek apakah sudah ada atlet yang dipilih di sesi ini
            if (userSession.getActiveAthleteId() == null) {
                Toast.makeText(this, "Pilih atlet dari Roster dulu, Coach!", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            startActivity(Intent(this@DashboardActivity, MainActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }

        val btnAddAthlete = findViewById<android.widget.ImageView>(R.id.btnAddAthlete)
        btnAddAthlete.setOnClickListener {
            // Animasi Haptic + Pindah Halaman
            it.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
            startActivity(Intent(this, RegisterAthleteActivity::class.java))
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
    }

    override fun onResume() {
        super.onResume()
        setupQuickRoster()
    }

    private fun setupQuickRoster() {
        val rvAthletes = findViewById<RecyclerView>(R.id.rvAthletes)
        val repo = org.kulturjuara.assessment.firebase.FirestoreRepository()
        
        // Atur agar arah scroll-nya ke samping (Horizontal)
        rvAthletes.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)

        // Tampilkan loading sementara atau daftar kosong dulu
        val placeholderData = listOf(
            Athlete(id = "SCAN", fullName = "Scan ID", isAction = true)
        )
        val adapter = AthleteAdapter(placeholderData) { selectedAthlete ->
            onAthleteSelected(selectedAthlete, rvAthletes)
        }
        rvAthletes.adapter = adapter

        // Ambil data Real dari Firestore
        repo.getAthletes { athletes ->
            // Gabungkan "Scan ID" + Data dari Firestore
            val updatedList = mutableListOf<Athlete>()
            updatedList.add(org.kulturjuara.assessment.model.Athlete(id = "SCAN", fullName = "Scan ID", isAction = true))
            updatedList.addAll(athletes)

            // Update UI di Main Thread
            runOnUiThread {
                // Recreate adapter to ensure data binding works without issues
                val newAdapter = org.kulturjuara.assessment.adapters.AthleteAdapter(updatedList) { selectedAthlete ->
                    onAthleteSelected(selectedAthlete, rvAthletes)
                }
                rvAthletes.adapter = newAdapter
            }
        }
    }

    private fun onAthleteSelected(selectedAthlete: Athlete, rvAthletes: RecyclerView) {
        // Aksi saat avatar di-klik
        if (selectedAthlete.isAction) {
            // 1. Inisialisasi Scanner Options (Hanya QR Code)
            val options = com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions.Builder()
                .setBarcodeFormats(com.google.mlkit.vision.barcode.common.Barcode.FORMAT_QR_CODE)
                .build()

            // 2. Dapatkan Client Scanner
            val scanner = com.google.mlkit.vision.codescanner.GmsBarcodeScanning.getClient(this, options)

            // 3. Mulai Scan
            scanner.startScan()
                .addOnSuccessListener { barcode ->
                    val scannedId = barcode.rawValue
                    if (!scannedId.isNullOrEmpty()) {
                        // 4. Cari Atlet di Firestore berdasarkan ID hasil scan
                        Toast.makeText(this, "Mencari ID: $scannedId...", Toast.LENGTH_SHORT).show()
                        
                        val repo = org.kulturjuara.assessment.firebase.FirestoreRepository()
                        repo.getAthlete(scannedId) { athlete ->
                            if (athlete != null) {
                                // 5. Jika Ketemu: Simpan ke Session & Update UI
                                userSession.setActiveAthlete(athlete.id, athlete.fullName)
                                
                                rvAthletes.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                Toast.makeText(this, "Scan Berhasil: ${athlete.fullName}", Toast.LENGTH_LONG).show()

                                val tvStartText = findViewById<android.widget.TextView>(R.id.tvStartAiText)
                                tvStartText?.text = "START AI FOR\n${athlete.fullName.uppercase()}"
                            } else {
                                Toast.makeText(this, "Atlet tidak ditemukan!", Toast.LENGTH_LONG).show()
                            }
                        }
                    } else {
                        Toast.makeText(this, "QR Code tidak terbaca", Toast.LENGTH_SHORT).show()
                    }
                }
                .addOnCanceledListener {
                    Toast.makeText(this, "Scan dibatalkan", Toast.LENGTH_SHORT).show()
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "Gagal membuka scanner: ${e.message}", Toast.LENGTH_SHORT).show()
                }

        } else {
            // 1. SIMPAN KE SESSION SAAT AVATAR DIKLIK!
            userSession.setActiveAthlete(selectedAthlete.id, selectedAthlete.fullName)
            
            // 2. Beri Feedback Visual (Haptic + Toast)
            rvAthletes.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            Toast.makeText(this, "${selectedAthlete.fullName} siap diuji!", Toast.LENGTH_SHORT).show()

            // 3. (Opsional tapi Keren) Ubah teks di tombol raksasa
            val tvStartText = findViewById<android.widget.TextView>(R.id.tvStartAiText)
            tvStartText?.text = "START AI FOR\n${selectedAthlete.fullName.uppercase()}"
        }
    }

}
