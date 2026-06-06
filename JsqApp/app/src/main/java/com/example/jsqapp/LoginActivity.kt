package com.example.jsqapp

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.jsqapp.databinding.ActivityLoginBinding

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        loadSavedCredentials()

        binding.btnLogin.setOnClickListener { attemptLogin() }
        binding.btnRegister.setOnClickListener {
            Toast.makeText(this, R.string.register_hint, Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadSavedCredentials() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val remember = prefs.getBoolean(KEY_REMEMBER, false)
        binding.cbRemember.isChecked = remember
        if (remember) {
            binding.etUsername.setText(prefs.getString(KEY_USERNAME, ""))
            binding.etPassword.setText(prefs.getString(KEY_PASSWORD, ""))
        }
    }

    private fun attemptLogin() {
        val username = binding.etUsername.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()

        if (username == VALID_USERNAME && password == VALID_PASSWORD) {
            saveCredentials(username, password)
            startActivity(Intent(this, MainActivity::class.java))
            finish()
        } else {
            Toast.makeText(this, R.string.login_error, Toast.LENGTH_SHORT).show()
        }
    }

    private fun saveCredentials(username: String, password: String) {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            putBoolean(KEY_REMEMBER, binding.cbRemember.isChecked)
            if (binding.cbRemember.isChecked) {
                putString(KEY_USERNAME, username)
                putString(KEY_PASSWORD, password)
            } else {
                remove(KEY_USERNAME)
                remove(KEY_PASSWORD)
            }
            apply()
        }
    }

    companion object {
        const val VALID_USERNAME = "zong"
        const val VALID_PASSWORD = "123456"
        private const val PREFS_NAME = "login_prefs"
        private const val KEY_REMEMBER = "remember"
        private const val KEY_USERNAME = "username"
        private const val KEY_PASSWORD = "password"
    }
}
