package org.kulturjuara.assessment.utils

import android.content.Context
import android.content.SharedPreferences

class UserSession(context: Context) {

    // Membuat file penyimpanan rahasia khusus aplikasi
    private val prefs: SharedPreferences = context.getSharedPreferences("kultur_juara_prefs", Context.MODE_PRIVATE)

    // Menyimpan data atlet yang sedang dipilih
    fun setActiveAthlete(id: String, name: String) {
        prefs.edit()
            .putString("ACTIVE_ATHLETE_ID", id)
            .putString("ACTIVE_ATHLETE_NAME", name)
            .apply()
    }

    // Mengambil ID atlet (Akan digunakan saat menembak data ke Firebase)
    fun getActiveAthleteId(): String? {
        return prefs.getString("ACTIVE_ATHLETE_ID", null)
    }

    // Mengambil Nama atlet (Untuk ditampilkan di UI layar kamera)
    fun getActiveAthleteName(): String? {
        return prefs.getString("ACTIVE_ATHLETE_NAME", "Belum ada atlet dipilih")
    }

    // Menghapus sesi (Bisa digunakan saat fitur Logout Pelatih nanti dibuat)
    fun clearSession() {
        prefs.edit().clear().apply()
    }
}
