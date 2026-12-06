package com.example.mediagallery.ui.auth

import android.os.Bundle
import android.util.Patterns
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.mediagallery.local.AppDatabase
import com.example.mediagallery.repository.UserRepository
import com.example.mediagallery.databinding.ActivitySignupBinding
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

        setupListeners()
    }

    private fun setupListeners() {

        binding.btnSignup.setOnClickListener {

            val username = binding.etUsername.text.toString().trim()
            val email = binding.etEmail.text.toString().trim()
            val password = binding.etPassword.text.toString()

            if (!validateInputs(username, email, password)) {
                return@setOnClickListener
            }

            registerUser(username, email, password)
        }

        binding.tvLogin.setOnClickListener {
            finish()
        }
    }


    private fun validateInputs(
        username: String,
        email: String,
        password: String
    ): Boolean {

        if (username.isBlank()) {
            binding.etUsername.error = "Username is required"
            return false
        }

        if (email.isBlank()) {
            binding.etEmail.error = "Email is required"
            return false
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.etEmail.error = "Enter a valid email"
            return false
        }

        if (password.length < 8) {
            binding.etPassword.error =
                "Password must be at least 8 characters"
            return false
        }

        if (!password.any { it.isUpperCase() }) {
            binding.etPassword.error =
                "Include at least one uppercase letter"
            return false
        }

        if (!password.any { it.isLowerCase() }) {
            binding.etPassword.error =
                "Include at least one lowercase letter"
            return false
        }

        if (!password.any { it.isDigit() }) {
            binding.etPassword.error =
                "Include at least one number"
            return false
        }

        if (!password.any { !it.isLetterOrDigit() }) {
            binding.etPassword.error =
                "Include at least one special character"
            return false
        }

        return true
    }


    private fun registerUser(
        username: String,
        email: String,
        password: String
    ) {

        binding.btnSignup.isEnabled = false

        lifecycleScope.launch {

            val result = withContext(Dispatchers.IO) {
                userRepository.registerUser(
                    username,
                    email,
                    password
                )
            }

            binding.btnSignup.isEnabled = true

            result.onSuccess {

                Toast.makeText(
                    this@SignupActivity,
                    "Account created successfully!",
                    Toast.LENGTH_LONG
                ).show()

                finish()
            }

            result.onFailure { error ->

                val message = when (error.message) {
                    "Username already exists" ->
                        "This username is already taken"

                    "Email already exists" ->
                        "This email is already registered"

                    else ->
                        "Registration failed. Please try again."
                }

                Toast.makeText(
                    this@SignupActivity,
                    message,
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
