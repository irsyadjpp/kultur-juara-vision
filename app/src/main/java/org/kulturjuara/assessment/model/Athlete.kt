package org.kulturjuara.assessment.model

import com.google.firebase.firestore.DocumentId

data class Athlete(
    @DocumentId
    val id: String = "",
    val isAction: Boolean = false, // New field for UI buttons (e.g. "Scan ID")

    // A. Data Pribadi
    val fullName: String = "",
    val nickname: String = "",
    val niaKji: String? = null,
    val pob: String = "",
    val dob: String = "",
    val gender: String = "", // "Laki-laki" or "Perempuan"
    val nik: String = "",
    val citizenship: String = "",
    val bloodType: String? = null,
    val rhesus: String? = null,
    val dominantHand: String = "", // "Kanan" or "Kiri"
    val phone: String = "",
    val email: String = "",
    val socialMedia: String? = null,
    val shoeSize: Double? = null,

    // B. Alamat & Pendidikan
    val address: String = "",
    val district: String = "",
    val city: String = "",
    val province: String = "",
    val postalCode: String = "",
    val schoolName: String = "",
    val schoolAddress: String? = null,
    val schoolGrade: String? = null,
    val schoolPhone: String? = null,

    // C. Antropometri & Fisik Dasar
    val ant_height_cm: Double = 0.0,
    val ant_weight_kg: Double = 0.0,
    val ant_arm_span_cm: Double? = null,
    val ant_sitting_height: Double? = null,
    val ant_leg_length: Double? = null,
    val ant_protein_pct: Double? = null,
    val ant_bmi_score: Double? = null,
    val ant_skeletal_muscle_pct: Double? = null,
    val ant_body_fat_pct: Double? = null,

    // D. Data Keluarga & Sosial Ekonomi
    val fatherName: String = "",
    val motherName: String = "",
    val fatherJob: String? = null,
    val motherJob: String? = null,
    val fatherPhone: String? = null,
    val motherPhone: String? = null,
    val emergencyName: String = "",
    val emergencyRelation: String = "",
    val emergencyPhone: String = "",
    val parentIncomeBracket: String? = null,
    val familyStatus: String? = null,
    val houseStatus: String? = null,
    val transportationToField: String? = null,
    val smartphoneAccess: String? = null,
    val infoSource: String? = null,
    val numberOfDependents: Int? = null,
    val siblingsCount: Int? = null,
    val soc_travel_time: Double? = null,
    val governmentAssistance: List<String>? = null,

    // E. Kesehatan & Kebiasaan
    val seriousInjury: Boolean = false,
    val surgeryHistory: Boolean = false,
    val routineMedication: Boolean = false,
    val stayUpLate: Boolean = false,
    val injuryDetails: String? = null,
    val allergies: String? = null,
    val riskDiseaseHistory: String? = null,
    val vaccinationStatus: String? = null,
    val medicalHistory: List<String>? = null,
    val chronicSymptoms: List<String>? = null,
    val nut_urine_color: Int? = null,
    val rec_hrv_rmssd: Double? = null,
    val rec_doms_perceived: Int? = null,
    val averageSleepHours: Double? = null,
    val schoolWorkload: Int? = null,
    val dietaryHabits: String? = null,
    val transportationToGym: String? = null,

    // F. Profil Olahraga & Sport Science
    val startYear: Int = 0,
    val pbsiNumber: String? = null,
    val previousClub: String? = null,
    val specialization: String? = null,
    val achievements: List<String>? = null,

    // Sport Science Metrics (Examples)
    val kin_grip_switch_speed: Double? = null,
    val bio_vertical_jump: Double? = null,
    // ... add valid metrics as needed or define all from schema if strictly required

    // G. Perlengkapan (Jersey)
    val chestWidth: Double? = null,
    val waistCircumference: Double? = null,
    val jerseyLength: Double? = null,
    val shirtSize: String? = null,
    val jerseyNameOption: String = "lastName",
    val jerseyName: String = "",

    // H. Manajemen Admin & Status
    val category: String = "", // U-9, U-11, etc
    val level: String = "", // Fundamental, Pengembangan, Prestasi
    val initialStatus: String? = null,
    val contractDuration: String? = null,
    val trainingTarget: String? = null,
    
    // I. Berkas
    val filePhoto: String? = null
)
