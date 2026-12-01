package com.aistudy.aistudy.auth

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import com.aistudy.aistudy.BuildConfig
import com.aistudy.aistudy.R
import java.security.SecureRandom
import java.util.Calendar

/**
 * Age check and guardian consent gate for sign-up (TC-03, FR-01, NFR-04).
 * Only the birth year is kept (no exact birth date). An under-16 account starts as AWAITING:
 * a six-digit code is e-mailed to the guardian, and the account cannot send questions to the AI
 * until that code is entered (then GRANTED). Records are kept per user in SharedPreferences,
 * so no Room migration is needed; only a SHA-256 hash of the code is stored.
 */
object GuardianConsent {
    const val MIN_AGE_WITHOUT_CONSENT = 16
    const val MAX_CODE_ATTEMPTS = 5
    private const val PREFS = "guardian_consent"
    private val random = SecureRandom()

    enum class Status { NOT_REQUIRED, AWAITING, GRANTED, LOCKED }

    fun currentYear(): Int = Calendar.getInstance().get(Calendar.YEAR)

    /** Returns the age reached this year, or null if the year is not plausible. */
    fun ageFor(birthYear: Int?, nowYear: Int = currentYear()): Int? {
        if (birthYear == null) return null
        val age = nowYear - birthYear
        return if (age in 5..100) age else null
    }

    fun needsConsent(age: Int): Boolean = age < MIN_AGE_WITHOUT_CONSENT

    fun newCode(): String = "%06d".format(random.nextInt(1_000_000))

    /** Debug builds only: lets the tester read the code that was e-mailed (never logged in release). */
    private fun logForTesting(userId: Long, code: String) {
        if (BuildConfig.DEBUG) Log.d("GuardianConsent", "debug build – code e-mailed for user $userId: $code")
    }

    fun codeMatches(code: String, storedHash: String?): Boolean =
        storedHash != null && code.trim().length == 6 && PasswordHasher.hash(code.trim()) == storedHash

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Saves the record; for an under-16 account returns the code to send to the guardian. */
    fun register(context: Context, userId: Long, birthYear: Int, guardianEmail: String?): String? {
        val age = ageFor(birthYear) ?: return null
        val editor = prefs(context).edit()
            .putInt("birth_year_$userId", birthYear)
            .putLong("time_$userId", System.currentTimeMillis())
        if (!needsConsent(age)) {
            editor.putString("status_$userId", Status.NOT_REQUIRED.name).apply()
            return null
        }
        val code = newCode()
        editor.putString("status_$userId", Status.AWAITING.name)
            .putString("guardian_$userId", guardianEmail)
            .putString("code_$userId", PasswordHasher.hash(code))
            .putInt("attempts_$userId", 0)
            .apply()
        logForTesting(userId, code)
        return code
    }

    fun status(context: Context, userId: Long): Status =
        runCatching { Status.valueOf(prefs(context).getString("status_$userId", null) ?: "") }
            .getOrDefault(Status.NOT_REQUIRED)

    /** True while the account may not send questions to the AI. */
    fun isBlocked(context: Context, userId: Long): Boolean =
        status(context, userId).let { it == Status.AWAITING || it == Status.LOCKED }

    fun guardianEmail(context: Context, userId: Long): String? = prefs(context).getString("guardian_$userId", null)

    /** Checks the code entered by the guardian; returns the new status. */
    fun confirm(context: Context, userId: Long, code: String): Status {
        val p = prefs(context)
        if (status(context, userId) != Status.AWAITING) return status(context, userId)
        if (codeMatches(code, p.getString("code_$userId", null))) {
            p.edit().putString("status_$userId", Status.GRANTED.name)
                .putLong("granted_$userId", System.currentTimeMillis()).remove("code_$userId").apply()
            return Status.GRANTED
        }
        val attempts = p.getInt("attempts_$userId", 0) + 1
        val next = if (attempts >= MAX_CODE_ATTEMPTS) Status.LOCKED else Status.AWAITING
        p.edit().putInt("attempts_$userId", attempts).putString("status_$userId", next.name).apply()
        return next
    }

    /** Issues a new code (also after a lock) and returns it so it can be e-mailed again. */
    fun reissue(context: Context, userId: Long): String {
        val code = newCode()
        prefs(context).edit().putString("status_$userId", Status.AWAITING.name)
            .putString("code_$userId", PasswordHasher.hash(code)).putInt("attempts_$userId", 0).apply()
        logForTesting(userId, code)
        return code
    }

    /** Opens the device's e-mail app with the code addressed to the guardian. Returns false if no e-mail app exists. */
    fun emailGuardian(context: Context, guardianEmail: String, studentName: String, code: String): Boolean {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
            putExtra(Intent.EXTRA_EMAIL, arrayOf(guardianEmail))
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.consent_email_subject))
            putExtra(Intent.EXTRA_TEXT, context.getString(R.string.consent_email_body, studentName, code))
        }
        return try {
            context.startActivity(Intent.createChooser(intent, context.getString(R.string.consent_email_chooser))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (_: Exception) {
            false
        }
    }
}
