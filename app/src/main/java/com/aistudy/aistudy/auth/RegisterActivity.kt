package com.aistudy.aistudy.auth

import android.content.Intent
import android.database.sqlite.SQLiteConstraintException
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.aistudy.aistudy.MainActivity
import com.aistudy.aistudy.R
import com.aistudy.aistudy.database.AppDatabase
import com.aistudy.aistudy.database.ProfileDefaults

import com.aistudy.aistudy.database.User

class RegisterActivity : AppCompatActivity() {

    private lateinit var editFullName: EditText
    private lateinit var editEmail: EditText
    private lateinit var editPassword: EditText
    private lateinit var btnSubmit: Button
    private lateinit var editBirthYear: EditText
    private lateinit var groupGuardian: View
    private lateinit var editGuardianEmail: EditText
    private lateinit var checkGuardianConsent: CheckBox

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.auth_activity_register)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                maxOf(systemBars.bottom, ime.bottom)
            )
            insets
        }
        editFullName = findViewById(R.id.edit_full_name)
        editEmail = findViewById(R.id.edit_email)
        editPassword = findViewById(R.id.edit_password)
        btnSubmit = findViewById(R.id.btn_submit)
        editBirthYear = findViewById(R.id.edit_birth_year)
        groupGuardian = findViewById(R.id.group_guardian)
        editGuardianEmail = findViewById(R.id.edit_guardian_email)
        checkGuardianConsent = findViewById(R.id.check_guardian_consent)

        // Show the guardian step as soon as the birth year says the student is under 16.
        editBirthYear.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                val age = GuardianConsent.ageFor(s?.toString()?.toIntOrNull())
                groupGuardian.visibility =
                    if (age != null && GuardianConsent.needsConsent(age)) View.VISIBLE else View.GONE
            }
        })

        findViewById<View>(R.id.btn_toggle_mode).setOnClickListener { finish() }

        btnSubmit.setOnClickListener { register() }
    }

    private fun register() {
        val fullName = editFullName.text.toString().trim()
        val email = editEmail.text.toString().trim().lowercase()
        val password = editPassword.text.toString()

        if (fullName.isEmpty()) {
            Toast.makeText(this, R.string.auth_error_name_required, Toast.LENGTH_SHORT).show()
            return
        }
        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, R.string.auth_error_empty_fields, Toast.LENGTH_SHORT).show()
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            Toast.makeText(this, R.string.auth_error_invalid_email, Toast.LENGTH_SHORT).show()
            return
        }
        if (password.length < 6) {
            Toast.makeText(this, R.string.auth_error_password_short, Toast.LENGTH_SHORT).show()
            return
        }

        val birthYear = editBirthYear.text.toString().trim().toIntOrNull()
        val age = GuardianConsent.ageFor(birthYear)
        if (birthYear == null || age == null) {
            Toast.makeText(this, R.string.auth_error_birth_year, Toast.LENGTH_SHORT).show()
            return
        }
        val needsConsent = GuardianConsent.needsConsent(age)
        val guardianEmail = editGuardianEmail.text.toString().trim().lowercase()
        if (needsConsent) {
            if (!Patterns.EMAIL_ADDRESS.matcher(guardianEmail).matches() || guardianEmail == email) {
                Toast.makeText(this, R.string.auth_error_guardian_email, Toast.LENGTH_SHORT).show()
                return
            }
            if (!checkGuardianConsent.isChecked) {
                Toast.makeText(this, R.string.auth_error_guardian_consent, Toast.LENGTH_LONG).show()
                return
            }
        }

        val userDao = AppDatabase.getInstance(this).userDao()
        if (userDao.findByEmail(email) != null) {
            Toast.makeText(this, R.string.auth_error_email_taken, Toast.LENGTH_SHORT).show()
            return
        }

        val user = User(
            fullName = fullName,
            email = email,
            password = PasswordHasher.hash(password)
        )

        try {
            val userId = userDao.insert(user)
            getSharedPreferences(LoginActivity.PREFS_AUTH, MODE_PRIVATE)
                .edit()
                .putLong(LoginActivity.KEY_USER_ID, userId)
                .apply()

            ProfileDefaults.ensureExists(AppDatabase.getInstance(this).profileDao(), userId)
            val consentCode = GuardianConsent.register(this, userId, birthYear, if (needsConsent) guardianEmail else null)
            Toast.makeText(this, R.string.auth_success_register, Toast.LENGTH_SHORT).show()
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            if (consentCode != null) {
                // TC-03: the account stays AWAITING until the guardian's code is entered.
                Toast.makeText(this, R.string.consent_sent_to_guardian, Toast.LENGTH_LONG).show()
                GuardianConsent.emailGuardian(this, guardianEmail, fullName, consentCode)
            }
            finish()
        } catch (_: SQLiteConstraintException) {
            Toast.makeText(this, R.string.auth_error_email_taken, Toast.LENGTH_SHORT).show()
        }
    }
}
