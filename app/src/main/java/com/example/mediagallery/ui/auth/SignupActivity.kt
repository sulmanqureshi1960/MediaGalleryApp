
package com.example.mediagallery.ui.auth

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.InputFilter
import android.text.TextWatcher
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.util.Patterns
import android.view.MotionEvent
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.mediagallery.R
import com.example.mediagallery.databinding.ActivitySignupBinding
import com.example.mediagallery.local.AppDatabase
import com.example.mediagallery.repository.UserRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SignupActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySignupBinding
    private lateinit var userRepository: UserRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivitySignupBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val userDao = AppDatabase
            .getDatabase(applicationContext)
            .userDao()

        userRepository = UserRepository(userDao)

        setupInputFilters()
        setupInputWatchers()
        setupUsernameValidation()
        setupEmailValidation()

        // Setup eye icon inside password EditText
        setupPasswordToggle()

        setupPasswordVisibility()
        setupListeners()
    }

    // Prevent spaces and stop email typing after .com
    private fun setupInputFilters() {

        val noSpacesFilter = InputFilter { source, _, _, _, _, _ ->

            if (source != null && source.any { it.isWhitespace() }) {
                source.filterNot { it.isWhitespace() }
            } else {
                null
            }
        }

        val emailDomainFilter = InputFilter { source, start, end, dest, dstart, dend ->

            val insertedText = source.subSequence(start, end).toString()

            // Allow deletion
            if (insertedText.isEmpty()) {
                return@InputFilter null
            }

            val currentText = dest.toString()

            val newText = buildString {
                append(currentText.substring(0, dstart))
                append(insertedText)
                append(currentText.substring(dend))
            }

            val atIndex = newText.lastIndexOf('@')

            if (atIndex >= 0) {

                val comIndex = newText.indexOf(
                    ".com",
                    startIndex = atIndex,
                    ignoreCase = true
                )

                if (comIndex >= 0) {

                    val comEnd = comIndex + 4
                    val insertionEnd = dstart + insertedText.length

                    // Block typing after .com
                    if (dstart >= comEnd) {
                        return@InputFilter ""
                    }

                    // Keep pasted text only up to .com
                    if (insertionEnd > comEnd) {

                        val allowedLength = (comEnd - dstart).coerceIn(
                            0,
                            insertedText.length
                        )

                        return@InputFilter insertedText.substring(
                            0,
                            allowedLength
                        )
                    }
                }
            }

            null
        }

        // Username filters
        binding.etUsername.filters += noSpacesFilter

        // Email filters
        binding.etEmail.filters = arrayOf(
            noSpacesFilter,
            emailDomainFilter
        )
    }

    // Username counter and password requirements
    private fun setupInputWatchers() {

        binding.etUsername.addTextChangedListener(object : TextWatcher {

            override fun beforeTextChanged(
                s: CharSequence?,
                start: Int,
                count: Int,
                after: Int
            ) {}

            override fun onTextChanged(
                s: CharSequence?,
                start: Int,
                before: Int,
                count: Int
            ) {
                // Clear previous error while user edits
                binding.etUsername.error = null
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        binding.etPassword.addTextChangedListener(object : TextWatcher {

            override fun beforeTextChanged(
                s: CharSequence?,
                start: Int,
                count: Int,
                after: Int
            ) {}

            override fun onTextChanged(
                s: CharSequence?,
                start: Int,
                before: Int,
                count: Int
            ) {
                updatePasswordRequirements(s.toString())
                binding.etPassword.error = null
            }

            override fun afterTextChanged(s: Editable?) {}
        })

        updatePasswordRequirements("")
    }

    // Validate username when user leaves the field
    private fun setupUsernameValidation() {

        binding.etUsername.setOnFocusChangeListener { _, hasFocus ->

            if (!hasFocus) {

                val username = binding.etUsername.text.toString().trim()

                binding.etUsername.error = when {
                    username.isEmpty() -> null

                    username.length < 3 ->
                        getString(R.string.error_username_length)

                    else -> null
                }
            }
        }
    }

    // Validate email when user leaves the email field
    private fun setupEmailValidation() {

        binding.etEmail.setOnFocusChangeListener { _, hasFocus ->

            if (!hasFocus) {
                validateEmail()
            } else {
                binding.tvEmailError.visibility = View.GONE
            }
        }
    }

    private fun validateEmail(): Boolean {

        val email = binding.etEmail.text.toString().trim()

        val errorMessage = when {
            email.isEmpty() ->
                getString(R.string.error_email_required)

            !Patterns.EMAIL_ADDRESS.matcher(email).matches() ->
                getString(R.string.error_email_invalid)

            else -> null
        }

        binding.tvEmailError.text = errorMessage ?: ""

        binding.tvEmailError.visibility =
            if (errorMessage != null) View.VISIBLE else View.GONE

        return errorMessage == null
    }

    // Show/hide password using the drawable inside EditText
    private fun setupPasswordToggle() {

        var isPasswordVisible = false

        binding.etPassword.setOnTouchListener { _, event ->

            // Detect touch on the right-side eye icon
            if (
                event.action == MotionEvent.ACTION_UP &&
                event.x >= (
                        binding.etPassword.width -
                                binding.etPassword.compoundPaddingRight
                        )
            ) {

                // Save cursor position
                val cursorPosition = binding.etPassword.selectionStart

                if (isPasswordVisible) {

                    // Hide password
                    binding.etPassword.transformationMethod =
                        PasswordTransformationMethod.getInstance()

                    binding.etPassword.setCompoundDrawablesRelativeWithIntrinsicBounds(
                        0,
                        0,
                        R.drawable.ic_visibility_off,
                        0
                    )

                    binding.etPassword.contentDescription =
                        getString(R.string.show_password)

                    isPasswordVisible = false

                } else {

                    // Show password
                    binding.etPassword.transformationMethod =
                        HideReturnsTransformationMethod.getInstance()

                    binding.etPassword.setCompoundDrawablesRelativeWithIntrinsicBounds(
                        0,
                        0,
                        R.drawable.ic_visibility,
                        0
                    )

                    binding.etPassword.contentDescription =
                        getString(R.string.hide_password)

                    isPasswordVisible = true
                }

                // Restore cursor position
                binding.etPassword.setSelection(
                    cursorPosition.coerceIn(
                        0,
                        binding.etPassword.text?.length ?: 0
                    )
                )

                return@setOnTouchListener true
            }

            false
        }
    }

    // Show password requirements only while password field is focused
    private fun setupPasswordVisibility() {

        binding.etPassword.setOnFocusChangeListener { _, hasFocus ->

            binding.layoutPasswordRequirements.visibility =
                if (hasFocus) View.VISIBLE else View.GONE
        }
    }

    // Update password requirement colors
//    private fun updatePasswordRequirements(password: String) {
//
//        updateRequirement(
//            binding.tvPasswordLength,
//            password.length >= 8
//        )
//
//        updateRequirement(
//            binding.tvPasswordUppercase,
//            password.any { it.isUpperCase() }
//        )
//
//        updateRequirement(
//            binding.tvPasswordLowercase,
//            password.any { it.isLowerCase() }
//        )
//
//        updateRequirement(
//            binding.tvPasswordNumber,
//            password.any { it.isDigit() }
//        )
//
//        updateRequirement(
//            binding.tvPasswordSpecial,
//            password.any {
//                !it.isLetterOrDigit() && !it.isWhitespace()
//            }
//        )
//    }

    //Simple password
    private fun updatePasswordRequirements(password: String) {

        updateRequirement(
            binding.tvPasswordLength,
            password.length >= 8
        )

    }

    private fun updateRequirement(
        textView: TextView,
        isValid: Boolean
    ) {

        val colorRes = if (isValid) {
            R.color.password_requirement_met
        } else {
            R.color.password_requirement_pending
        }

        textView.setTextColor(getColor(colorRes))
    }

    private fun setupListeners() {

        binding.btnSignup.setOnClickListener {

            val username = binding.etUsername.text.toString().trim()
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString()

            if (!validateInputs(username, password)) {
                return@setOnClickListener
            }

            registerUser(username, email, password)
        }

        binding.tvLogin.setOnClickListener {
            finish()
        }
    }

    // Validate all fields before registration
//    private fun validateInputs(
//        username: String,
//        password: String
//    ): Boolean {
//
//        if (username.isBlank()) {
//            binding.etUsername.error =
//                getString(R.string.error_username_required)
//            binding.etUsername.requestFocus()
//            return false
//        }
//
//        if (username.length < 3 || username.length > 8) {
//            binding.etUsername.error =
//                getString(R.string.error_username_length)
//            binding.etUsername.requestFocus()
//            return false
//        }
//
//        if (username.any { it.isWhitespace() }) {
//            binding.etUsername.error =
//                getString(R.string.error_username_spaces)
//            binding.etUsername.requestFocus()
//            return false
//        }
//
//        if (!validateEmail()) {
//            binding.etEmail.requestFocus()
//            return false
//        }
//
//        if (password.length < 8) {
//            binding.etPassword.error =
//                getString(R.string.error_password_length)
//            binding.etPassword.requestFocus()
//            return false
//        }
//
//        if (password.none { it.isUpperCase() }) {
//            binding.etPassword.error =
//                getString(R.string.error_password_uppercase)
//            binding.etPassword.requestFocus()
//            return false
//        }
//
//        if (password.none { it.isLowerCase() }) {
//            binding.etPassword.error =
//                getString(R.string.error_password_lowercase)
//            binding.etPassword.requestFocus()
//            return false
//        }
//
//        if (password.none { it.isDigit() }) {
//            binding.etPassword.error =
//                getString(R.string.error_password_number)
//            binding.etPassword.requestFocus()
//            return false
//        }
//
//        if (password.none {
//                !it.isLetterOrDigit() && !it.isWhitespace()
//            }) {
//            binding.etPassword.error =
//                getString(R.string.error_password_special)
//            binding.etPassword.requestFocus()
//            return false
//        }
//
//        return true
//    }
    // Simple Password validateinput
    private fun validateInputs(
        username: String,
        password: String
    ): Boolean {

        if (username.isBlank()) {
            binding.etUsername.error =
                getString(R.string.error_username_required)
            binding.etUsername.requestFocus()
            return false
        }

        if (username.length < 3 || username.length > 8) {
            binding.etUsername.error =
                getString(R.string.error_username_length)
            binding.etUsername.requestFocus()
            return false
        }

        if (username.any { it.isWhitespace() }) {
            binding.etUsername.error =
                getString(R.string.error_username_spaces)
            binding.etUsername.requestFocus()
            return false
        }

        if (!validateEmail()) {
            binding.etEmail.requestFocus()
            return false
        }

        if (password.length < 8) {
            binding.etPassword.error =
                getString(R.string.password_length_requirement)
            binding.etPassword.requestFocus()
            return false
        }

        return true
    }

    // Save user in Room database
    private fun registerUser(
        username: String,
        email: String,
        password: String
    ) {

        binding.btnSignup.isEnabled = false

        lifecycleScope.launch {

            try {

                val result = withContext(Dispatchers.IO) {
                    userRepository.registerUser(
                        username,
                        email,
                        password
                    )
                }

                result.onSuccess {

                    Toast.makeText(
                        this@SignupActivity,
                        getString(R.string.account_created_successfully),
                        Toast.LENGTH_LONG
                    ).show()

                    // Send registered username back to LoginActivity
                    val resultIntent = Intent().apply {
                        putExtra("registered_username", username)
                    }

                    setResult(Activity.RESULT_OK, resultIntent)
                    finish()
                }

                result.onFailure { error ->

                    val message = when (error.message) {

                        "Username already exists" ->
                            getString(R.string.error_username_taken)

                        "Email already exists" ->
                            getString(R.string.error_email_registered)

                        else ->
                            getString(R.string.error_registration_failed)
                    }

                    Toast.makeText(
                        this@SignupActivity,
                        message,
                        Toast.LENGTH_LONG
                    ).show()
                }

            } catch (e: Exception) {

                Toast.makeText(
                    this@SignupActivity,
                    getString(R.string.error_registration_failed),
                    Toast.LENGTH_LONG
                ).show()

            } finally {
                binding.btnSignup.isEnabled = true
            }
        }
    }
}
