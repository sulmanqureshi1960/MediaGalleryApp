package com.example.mediagallery.ui.profile

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.mediagallery.databinding.ActivityProfileBinding

class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        loadUserProfile()
        setupListeners()
        binding.btnBack.setOnClickListener {
            finish()
        }
    }

    private fun loadUserProfile() {

        val preferences = getSharedPreferences(
            "user_session",
            MODE_PRIVATE
        )

        val username = preferences.getString(
            "username",
            "User"
        )

        val email = preferences.getString(
            "email",
            "No email available"
        )

        binding.tvUsername.text = username
        binding.tvEmail.text = email

        binding.tvAccountUsername.text = username
        binding.tvAccountEmail.text = email
    }

    private fun setupListeners() {

        binding.btnLogout.setOnClickListener {

            val preferences = getSharedPreferences(
                "user_session",
                MODE_PRIVATE
            )

            preferences.edit()
                .clear()
                .apply()

            val intent = android.content.Intent(
                this,
                com.example.mediagallery.ui.auth.LoginActivity::class.java
            )

            intent.flags =
                android.content.Intent.FLAG_ACTIVITY_NEW_TASK or
                        android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK

            startActivity(intent)
            finish()
        }
    }
}
