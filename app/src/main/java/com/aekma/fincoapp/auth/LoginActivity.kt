package com.aekma.fincoapp.auth

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.aekma.fincoapp.MainActivity
import com.aekma.fincoapp.data.network.RetrofitClient
import com.aekma.fincoapp.data.network.dto.LoginRequest
import com.aekma.fincoapp.data.storage.TokenStore
import com.aekma.fincoapp.databinding.ActivityLoginBinding
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {
    private lateinit var binding: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnLogin.setOnClickListener { submitLogin() }
        binding.linkRegister.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun submitLogin() {
        val email = binding.inputEmail.text?.toString()?.trim().orEmpty()
        val password = binding.inputPassword.text?.toString()?.trim().orEmpty()

        var ok = true
        if (email.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.layoutEmail.error = "Email inválido"
            ok = false
        } else binding.layoutEmail.error = null

        if (password.isBlank()) {
            binding.layoutPassword.error = "Requerido"
            ok = false
        } else binding.layoutPassword.error = null

        if (!ok) return

        binding.progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val api = RetrofitClient.getApiService(this@LoginActivity)
                val resp = api.login(LoginRequest(email, password))
                if (resp.isSuccessful) {
                    val body = resp.body()
                    val token = body?.data?.token
                    if (body?.success == true && !token.isNullOrBlank()) {
                        val store = TokenStore(this@LoginActivity)
                        store.saveToken(token)
                        body.data?.user?.profile?.let { store.saveProfile(it) }
                        Toast.makeText(this@LoginActivity, "Inicio de sesión correcto", Toast.LENGTH_SHORT).show()
                        startActivity(Intent(this@LoginActivity, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        })
                        return@launch
                    }
                }

                val raw = resp.errorBody()?.string()
                val (msg, fieldErrors) = parseErrors(raw)
                binding.layoutEmail.error = fieldErrors["email"]
                binding.layoutPassword.error = fieldErrors["password"]
                Toast.makeText(this@LoginActivity, msg, Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(this@LoginActivity, e.message ?: "Error de red", Toast.LENGTH_LONG).show()
            } finally {
                binding.progress.visibility = View.GONE
            }
        }
    }

    private fun parseErrors(raw: String?): Pair<String, Map<String, String?>> {
        if (raw.isNullOrBlank()) return "Credenciales inválidas" to emptyMap()
        return try {
            val obj = org.json.JSONObject(raw)
            val message = obj.optString("message", "Error")
            val errors = mutableMapOf<String, String?>()
            if (obj.has("errors")) {
                val eobj = obj.getJSONObject("errors")
                errors["email"] = eobj.optJSONArray("email")?.optString(0)
                errors["password"] = eobj.optJSONArray("password")?.optString(0)
            }
            message to errors
        } catch (e: Exception) {
            "Error" to emptyMap()
        }
    }
}
