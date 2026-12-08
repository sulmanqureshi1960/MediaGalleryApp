
package com.example.mediagallery.ui.auth

import android.content.Intent
import android.os.Bundle
import android.text.method.HideReturnsTransformationMethod
import android.text.method.PasswordTransformationMethod
import android.view.MotionEvent
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.mediagallery.R
import com.example.mediagallery.databinding.ActivityLoginBinding
import com.example.mediagallery.home.HomeActivity
import com.example.mediagallery.local.AppDatabase
import com.example.mediagallery.repository.UserRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var userRepository: UserRepository

    // Receive username returned from SignupActivity
    private val signupLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) { result ->

            if (result.resultCode == RESULT_OK) {

                val username = result.data
                    ?.getStringExtra("registered_username")

                if (!username.isNullOrBlank()) {
                    binding.etUsername.setText(username)
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val userDao = AppDatabase
            .getDatabase(applicationContext)
            .userDao()

        userRepository = UserRepository(userDao)

        // Setup eye icon inside the password EditText
        setupPasswordToggle()

        setupListeners()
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

    private fun setupListeners() {

        binding.btnLogin.setOnClickListener {

            val identifier = binding.etUsername.text.toString().trim()
            val password = binding.etPassword.text.toString()

            if (identifier.isBlank()) {
                binding.etUsername.error = "Username or Email is required"
                return@setOnClickListener
            }

            if (password.isBlank()) {
                binding.etPassword.error = "Password is required"
                return@setOnClickListener
            }

            loginUser(identifier, password)
        }

        binding.tvSignup.setOnClickListener {
            signupLauncher.launch(
                Intent(this, SignupActivity::class.java)
            )
        }
    }

    private fun loginUser(identifier: String, password: String) {

        binding.btnLogin.isEnabled = false

        lifecycleScope.launch {

            try {

                val result = withContext(Dispatchers.IO) {
                    userRepository.loginUser(identifier, password)
                }

                result.onSuccess { user ->

                    val preferences = getSharedPreferences(
                        "user_session",
                        MODE_PRIVATE
                    )

                    preferences.edit()
                        .putInt("user_id", user.id)
                        .putString("username", user.username)
                        .putString("email", user.email)
                        .apply()

                    Toast.makeText(
                        this@LoginActivity,
                        "Login successful!",
                        Toast.LENGTH_SHORT
                    ).show()

                    val intent = Intent(
                        this@LoginActivity,
                        HomeActivity::class.java
                    )

                    intent.flags =
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TASK

                    startActivity(intent)
                }

                result.onFailure { error ->

                    val message = when (error.message) {

                        "User not found" ->
                            getString(R.string.error_user_not_found)

                        "Incorrect password" ->
                            getString(R.string.error_incorrect_password)

                        else ->
                            getString(R.string.error_login_failed)
                    }

                    Toast.makeText(
                        this@LoginActivity,
                        message,
                        Toast.LENGTH_LONG
                    ).show()
                }

            } catch (e: Exception) {

                Toast.makeText(
                    this@LoginActivity,
                    getString(R.string.error_login_failed),
                    Toast.LENGTH_LONG
                ).show()

            } finally {
                binding.btnLogin.isEnabled = true
            }
        }
    }
}
