package com.example.wildlifecheckin

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.RadioGroup
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class LoginActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val session = SessionManager(this)
        if (session.isLoggedIn()) {
            openMain()
            return
        }

        setContentView(R.layout.activity_login)

        val etName = findViewById<EditText>(R.id.etLoginName)
        val etPassword = findViewById<EditText>(R.id.etLoginPassword)
        val rgRole = findViewById<RadioGroup>(R.id.rgRole)
        val etAdminCode = findViewById<EditText>(R.id.etAdminCode)
        val tvError = findViewById<TextView>(R.id.tvLoginError)
        val btnLogin = findViewById<Button>(R.id.btnLogin)

        rgRole.setOnCheckedChangeListener { _, checkedId ->
            etAdminCode.visibility = if (checkedId == R.id.rbAdmin) View.VISIBLE else View.GONE
        }

        btnLogin.setOnClickListener {
            val name = etName.text.toString().trim()
            val password = etPassword.text.toString()

            if (name.length < 2) {
                etName.error = "Enter full name"
                return@setOnClickListener
            }
            if (password.length < 6) {
                etPassword.error = "Password must be at least 6 characters"
                return@setOnClickListener
            }

            tvError.text = ""
            btnLogin.isEnabled = false

            Thread {
                try {
                    val result = login(name, password)
                    val user = result.getJSONObject("user")
                    val role = if (user.getString("role").equals("admin", ignoreCase = true))
                        UserRole.ADMIN else UserRole.RESEARCHER

                    runOnUiThread {
                        session.saveSession(user.getString("name"), "VERIFIED", role, result.getString("token"))
                        openMain()
                    }
                } catch (e: Exception) {
                    runOnUiThread {
                        tvError.text = "Login failed: ${e.message}"
                        btnLogin.isEnabled = true
                    }
                }
            }.start()
        }
    }

    private fun openMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
    private fun login(name: String, password: String): org.json.JSONObject {
        val connection = java.net.URL("http://100.113.152.62/wildlife_api/login.php")
            .openConnection() as java.net.HttpURLConnection
        try {
            connection.connectTimeout = 10000
            connection.readTimeout = 10000
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")

            val body = org.json.JSONObject().put("name", name).put("password", password)
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

            val code = connection.responseCode
            if (code == 401) throw Exception("Invalid name or password")
            if (code != 200) throw Exception("HTTP $code")

            return org.json.JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        } finally {
            connection.disconnect()
        }
    }
}