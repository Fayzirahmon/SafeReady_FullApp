package com.swe401.safeready.ui

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.RadioGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.swe401.safeready.R
import com.swe401.safeready.data.DatabaseHelper
import com.swe401.safeready.data.Role

/** Signup page: name, email, password and role. New accounts are inserted into the users table. */
class SignupActivity : AppCompatActivity() {

    private lateinit var databaseHelper: DatabaseHelper
    private lateinit var roleGroup: RadioGroup
    private lateinit var adminCodeLayout: TextInputLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_signup)
        databaseHelper = DatabaseHelper.getInstance(this)

        setSupportActionBar(findViewById<MaterialToolbar>(R.id.toolbar))
        supportActionBar?.title = getString(R.string.signup_title)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        roleGroup = findViewById(R.id.signupRoleGroup)
        adminCodeLayout = findViewById(R.id.signupAdminCodeLayout)

        // The admin code box only appears when the Admin role is chosen
        roleGroup.setOnCheckedChangeListener { _, checkedId ->
            adminCodeLayout.visibility = if (checkedId == R.id.roleAdmin) View.VISIBLE else View.GONE
            if (checkedId == R.id.roleAdmin) Motion.staggerIn(listOf(adminCodeLayout))
        }

        val signupButton = findViewById<MaterialButton>(R.id.signupButton)
        Motion.springPress(signupButton)
        signupButton.setOnClickListener { attemptSignup() }

        findViewById<MaterialButton>(R.id.goToLoginButton).setOnClickListener { finish() }
    }

    private fun selectedRole(): Role = when (roleGroup.checkedRadioButtonId) {
        R.id.roleParent -> Role.PARENT
        R.id.roleAdmin -> Role.ADMIN
        else -> Role.STUDENT
    }

    private fun attemptSignup() {
        val nameLayout = findViewById<TextInputLayout>(R.id.signupNameLayout)
        val emailLayout = findViewById<TextInputLayout>(R.id.signupEmailLayout)
        val passwordLayout = findViewById<TextInputLayout>(R.id.signupPasswordLayout)
        val confirmLayout = findViewById<TextInputLayout>(R.id.signupConfirmLayout)

        val name = findViewById<TextInputEditText>(R.id.signupName).text?.toString()?.trim().orEmpty()
        val email = findViewById<TextInputEditText>(R.id.signupEmail).text?.toString()?.trim().orEmpty()
        val password = findViewById<TextInputEditText>(R.id.signupPassword).text?.toString().orEmpty()
        val confirm = findViewById<TextInputEditText>(R.id.signupConfirm).text?.toString().orEmpty()
        val adminCode = findViewById<TextInputEditText>(R.id.signupAdminCode).text?.toString()?.trim().orEmpty()
        val role = selectedRole()

        // Validate every field and show the problem under the field
        nameLayout.error = when {
            name.isEmpty() -> getString(R.string.error_name)
            name.length < 2 -> getString(R.string.error_name_short)
            else -> null
        }
        emailLayout.error = when {
            email.isEmpty() -> getString(R.string.error_email_empty)
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> getString(R.string.error_email_invalid)
            databaseHelper.emailExists(email) -> getString(R.string.error_email_taken)
            else -> null
        }
        passwordLayout.error = if (isStrongPassword(password)) null else getString(R.string.error_password_weak)
        confirmLayout.error = if (confirm != password) getString(R.string.error_password_match) else null
        adminCodeLayout.error =
            if (role == Role.ADMIN && adminCode != DatabaseHelper.ADMIN_SIGNUP_CODE) getString(R.string.error_admin_code) else null

        val hasError = listOf(nameLayout, emailLayout, passwordLayout, confirmLayout, adminCodeLayout).any { it.error != null }
        if (hasError) {
            Motion.hapticReject(roleGroup)
            return
        }

        val newId = databaseHelper.insertUser(name, email, password, role)
        if (newId == -1L) {
            Toast.makeText(this, R.string.signup_failed, Toast.LENGTH_SHORT).show()
            return
        }

        Toast.makeText(this, getString(R.string.signup_success, role.label), Toast.LENGTH_LONG).show()
        // Explicit intent back to Login with the new email filled in
        startActivity(
            Intent(this, LoginActivity::class.java)
                .putExtra(LoginActivity.EXTRA_EMAIL, email)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        )
        finish()
    }

    /** At least 6 characters with at least one letter and one number. */
    private fun isStrongPassword(password: String): Boolean =
        password.length >= 6 && password.any { it.isLetter() } && password.any { it.isDigit() }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
