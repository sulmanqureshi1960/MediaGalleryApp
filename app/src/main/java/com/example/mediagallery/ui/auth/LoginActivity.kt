package com.example.mediagallery.ui.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.mediagallery.local.AppDatabase
import com.example.mediagallery.repository.UserRepository
import com.example.mediagallery.databinding.ActivityLoginBinding
import com.example.mediagallery.home.HomeActivity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var userRepository: UserRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val userDao = AppDatabase
            .getDatabase(applicationContext)
            .userDao()

        userRepository = UserRepository(userDao)

        setupListeners()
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
            startActivity(Intent(this, SignupActivity::class.java))
        }
    }

    private fun loginUser(identifier: String, password: String) {

        binding.btnLogin.isEnabled = false

        lifecycleScope.launch {

            val result = withContext(Dispatchers.IO) {
                userRepository.loginUser(identifier, password)
            }

            binding.btnLogin.isEnabled = true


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

                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK

                startActivity(intent)
            }


            result.onFailure {

                Toast.makeText(
                    this@LoginActivity,
                    "Invalid username/email or password",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }
}
