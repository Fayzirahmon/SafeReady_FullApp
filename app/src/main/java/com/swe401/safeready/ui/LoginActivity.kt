package com.swe401.safeready.ui

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import com.swe401.safeready.R
import com.swe401.safeready.data.DatabaseHelper

/** Login page for students, parents and admins. The role stored in the database decides the next screen. */
class LoginActivity : AppCompatActivity() {

    private lateinit var databaseHelper: DatabaseHelper
    private lateinit var emailLayout: TextInputLayout
    private lateinit var passwordLayout: TextInputLayout
    private lateinit var emailInput: TextInputEditText
    private lateinit var passwordInput: TextInputEditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)
        databaseHelper = DatabaseHelper.getInstance(this)

        emailLayout = findViewById(R.id.loginEmailLayout)
        passwordLayout = findViewById(R.id.loginPasswordLayout)
        emailInput = findViewById(R.id.loginEmail)
        passwordInput = findViewById(R.id.loginPassword)

        // Email filled in when coming back from a successful signup
        intent.getStringExtra(EXTRA_EMAIL)?.let {
            emailInput.setText(it)
            passwordInput.requestFocus()
        }

        val loginButton = findViewById<MaterialButton>(R.id.loginButton)
        loginButton.setOnClickListener { attemptLogin() }
        passwordInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin()
                true
            } else {
                false
            }
        }

        // Explicit intent to the signup page
        findViewById<MaterialButton>(R.id.goToSignupButton).setOnClickListener {
            startActivity(Intent(this, SignupActivity::class.java))
        }

        Motion.springPress(loginButton)
        if (savedInstanceState == null) Motion.staggerIn(listOf(findViewById(R.id.loginForm)), 100)
    }

    private fun attemptLogin() {
        val email = emailInput.text?.toString()?.trim().orEmpty()
        val password = passwordInput.text?.toString().orEmpty()

        // Check the fields before asking the database
        emailLayout.error = when {
            email.isEmpty() -> getString(R.string.error_email_empty)
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> getString(R.string.error_email_invalid)
            else -> null
        }
        passwordLayout.error = if (password.isEmpty()) getString(R.string.error_password_empty) else null
        if (emailLayout.error != null || passwordLayout.error != null) return

        val user = databaseHelper.login(email, password)
        if (user == null) {
            passwordLayout.error = getString(R.string.error_login_failed)
            Motion.shake(findViewById(R.id.loginForm))
            Motion.hapticReject(passwordInput)
            return
        }

        Toast.makeText(this, getString(R.string.login_welcome, user.name.substringBefore(' ')), Toast.LENGTH_SHORT).show()
        AuthRouter.loginAndOpenHome(this, user)
    }

    companion object {
        const val EXTRA_EMAIL = "extra_email"
    }
}
