package org.kulturjuara.assessment.firebase

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore

class FirestoreRepository {

    private val db = FirebaseFirestore.getInstance()
    private val athletesCollection = db.collection("athletes")

    /**
     * Fungsi untuk mendaftarkan atlet baru ke Firestore
     */
    fun registerAthlete(
        athleteData: HashMap<String, Any>, 
        onComplete: (Boolean, String?) -> Unit
    ) {
        // Firebase akan otomatis membuatkan Document ID unik
        athletesCollection.add(athleteData)
            .addOnSuccessListener { documentReference ->
                Log.d("Firestore", "Atlet baru terdaftar dengan ID: ${documentReference.id}")
                onComplete(true, documentReference.id)
            }
            .addOnFailureListener { e ->
                Log.e("Firestore", "Gagal mendaftar atlet", e)
                onComplete(false, e.message)
            }
    }

    /**
     * Memperbarui satu metrik spesifik atlet (misal: "jump_height" -> 45.0)
     */
    fun updateAthleteMetric(
        athleteId: String,
        metricKey: String,
        metricValue: Any,
        onComplete: (Boolean, String?) -> Unit
    ) {
        val updateData = hashMapOf<String, Any>(
            metricKey to metricValue,
            "last_updated" to com.google.firebase.Timestamp.now()
        )

        athletesCollection.document(athleteId)
            .update(updateData)
            .addOnSuccessListener {
                Log.d("Firestore", "Sukses update $metricKey untuk $athleteId")
                onComplete(true, null)
            }
            .addOnFailureListener { e ->
                Log.e("Firestore", "Gagal update metric", e)
                onComplete(false, e.message)
            }
    }

    /**
     * Mengambil daftar semua atlet untuk Roster
     */
    fun getAthletes(onResult: (List<org.kulturjuara.assessment.model.Athlete>) -> Unit) {
        athletesCollection.get()
            .addOnSuccessListener { result ->
                val athletes = result.map { document ->
                    // Manual mapping to handle potential nulls or mismatched types safely
                    val id = document.id
                    val fullName = document.getString("fullName") ?: "Unknown"
                    val nickname = document.getString("nickname") ?: ""
                    val gender = document.getString("gender") ?: ""
                    val domHand = document.getString("dominant_hand") ?: "" // Legacy field name check if needed, but we unified to 'dominantHand' in Model/Register
                    // Note: In RegisterActivity we used "dominantHand". 
                    // Let's check both to be safe or stick to the one we know is written.
                    // Ideally we should double check what was written. 
                    // For now, assuming standard mapping.
                    
                    val domHandSafe = document.getString("dominantHand") ?: document.getString("dominant_hand") ?: ""

                    val height = document.getDouble("height_cm") ?: document.getDouble("ant_height_cm") ?: 0.0
                    val weight = document.getDouble("weight_kg") ?: document.getDouble("ant_weight_kg") ?: 0.0
                    
                    org.kulturjuara.assessment.model.Athlete(
                        id = id,
                        fullName = fullName,
                        nickname = nickname,
                        gender = gender,
                        dominantHand = domHandSafe,
                        ant_height_cm = height,
                        ant_weight_kg = weight
                    )
                }
                onResult(athletes)
            }
            .addOnFailureListener { e ->
                Log.e("Firestore", "Gagal mengambil data atlet", e)
                onResult(emptyList())
            }
    }

    /**
     * Mengambil data satu atlet berdasarkan ID (untuk QR Scan)
     */
    fun getAthlete(athleteId: String, onResult: (org.kulturjuara.assessment.model.Athlete?) -> Unit) {
        athletesCollection.document(athleteId).get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    val id = document.id
                    val fullName = document.getString("fullName") ?: "Unknown"
                    val nickname = document.getString("nickname") ?: ""
                    val gender = document.getString("gender") ?: ""
                    val domHandSafe = document.getString("dominantHand") ?: document.getString("dominant_hand") ?: ""
                    val height = document.getDouble("height_cm") ?: document.getDouble("ant_height_cm") ?: 0.0
                    val weight = document.getDouble("weight_kg") ?: document.getDouble("ant_weight_kg") ?: 0.0

                    val athlete = org.kulturjuara.assessment.model.Athlete(
                        id = id,
                        fullName = fullName,
                        nickname = nickname,
                        gender = gender,
                        dominantHand = domHandSafe,
                        ant_height_cm = height,
                        ant_weight_kg = weight
                    )
                    onResult(athlete)
                } else {
                    onResult(null)
                }
            }
            .addOnFailureListener { e ->
                Log.e("Firestore", "Gagal mengambil data atlet ID: $athleteId", e)
                onResult(null)
            }
    }
    /**
     * Mengambil Role User berdasarkan UID
     * Jika tidak ditemukan, default ke "COACH" (untuk backward compatibility / anonymous auth)
     */
    fun getUserRole(uid: String, onResult: (String) -> Unit) {
        // Cek koleksi "users"
        db.collection("users").document(uid).get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    val role = document.getString("role") ?: "coach"
                    onResult(role)
                } else {
                    // Dokumen user belum ada (baru login pertama kali / anonymous)
                    // Default ke Coach agar flow aplikasi tetap jalan saat demo
                    onResult("coach")
                }
            }
            .addOnFailureListener { e ->
                Log.e("Firestore", "Gagal ambil role user: ${e.message}")
                // Fallback aman
                onResult("coach")
            }
    }
}
