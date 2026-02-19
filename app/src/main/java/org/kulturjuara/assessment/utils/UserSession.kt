package org.kulturjuara.assessment.utils

object UserSession {
    var userId: String? = null
    var userRole: String = "coach" // Default to coach for PIN login testing
    
    fun clear() {
        userId = null
        userRole = "athlete"
    }
}
