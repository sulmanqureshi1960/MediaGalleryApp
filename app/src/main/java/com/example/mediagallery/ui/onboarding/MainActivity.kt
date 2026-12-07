package com.example.mediagallery.ui.onboarding

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.example.mediagallery.databinding.ActivityMainBinding
import android.content.Intent
import com.example.mediagallery.ui.auth.LoginActivity
import com.example.mediagallery.home.HomeActivity

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sessionPrefs = getSharedPreferences(
            "user_session",
            MODE_PRIVATE
        )

        if (sessionPrefs.contains("user_id")) {
            startActivity(Intent(this, HomeActivity::class.java))
            finish()
            return
        }

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupListeners()
    }


    private fun setupListeners() {
        binding.btnContinue.setOnClickListener {
            startActivity(
                Intent(this, LoginActivity::class.java))
        }
    }
}
