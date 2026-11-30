package com.aistudy.aistudy.auth

import android.content.Context
import java.util.Calendar

/**
 * Age gate and guardian consent record for sign-up (TC-03, NFR-04).
 * Only the birth year is kept (no exact birth date). The record is stored per user in
 * SharedPreferences so no Room migration is needed.
 */
object GuardianConsent {
    const val MIN_AGE_WITHOUT_CONSENT = 16
    private const val PREFS = "guardian_consent"

    enum class Status { NOT_REQUIRED, GRANTED_BY_DECLARATION }

    fun currentYear(): Int = Calendar.getInstance().get(Calendar.YEAR)

    /** Returns the age reached this year, or null if the year is not plausible. */
    fun ageFor(birthYear: Int?, nowYear: Int = currentYear()): Int? {
        if (birthYear == null) return null
        val age = nowYear - birthYear
        return if (age in 5..100) age else null
    }

    fun needsConsent(age: Int): Boolean = age < MIN_AGE_WITHOUT_CONSENT

    fun save(context: Context, userId: Long, birthYear: Int, status: Status, guardianEmail: String?) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putInt("birth_year_$userId", birthYear)
            .putString("status_$userId", status.name)
            .putString("guardian_$userId", guardianEmail)
            .putLong("time_$userId", System.currentTimeMillis())
            .apply()
    }

    fun status(context: Context, userId: Long): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("status_$userId", null)
}
