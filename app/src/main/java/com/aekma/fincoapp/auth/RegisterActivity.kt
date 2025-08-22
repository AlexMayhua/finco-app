package com.aekma.fincoapp.auth

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.aekma.fincoapp.data.network.RetrofitClient
import com.aekma.fincoapp.data.network.dto.RegisterRequest
import com.aekma.fincoapp.databinding.ActivityRegisterBinding
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRegisterBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.btnRegister.setOnClickListener { submitRegister() }
        binding.toolbar.setNavigationOnClickListener { finish() }
    }

    private fun submitRegister() {
        val name = binding.inputName.text?.toString()?.trim().orEmpty()
        val email = binding.inputEmail.text?.toString()?.trim().orEmpty()
        val password = binding.inputPassword.text?.toString()?.trim().orEmpty()
        val confirm = binding.inputConfirm.text?.toString()?.trim().orEmpty()

        var ok = true
        if (name.isBlank()) { binding.layoutName.error = "Requerido"; ok = false } else binding.layoutName.error = null
        if (email.isBlank() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) { binding.layoutEmail.error = "Email inválido"; ok = false } else binding.layoutEmail.error = null
        if (password.length < 8) { binding.layoutPassword.error = "Mínimo 8 caracteres"; ok = false } else binding.layoutPassword.error = null
        if (confirm != password) { binding.layoutConfirm.error = "No coincide"; ok = false } else binding.layoutConfirm.error = null
        if (!ok) return

        binding.progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val api = RetrofitClient.getApiService(this@RegisterActivity)
                val resp = api.register(RegisterRequest(name, email, password, confirm))
                if (resp.isSuccessful) {
                    val body = resp.body()
                    val msg = body?.message ?: "Registro exitoso. Inicia sesión."
                    Toast.makeText(this@RegisterActivity, msg, Toast.LENGTH_SHORT).show()
                    startActivity(Intent(this@RegisterActivity, LoginActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    })
                    finish()
                    return@launch
                }
                val raw = resp.errorBody()?.string()
                val (msg, fieldErrors) = parseErrors(raw)
                binding.layoutName.error = fieldErrors["name"]
                binding.layoutEmail.error = fieldErrors["email"]
                binding.layoutPassword.error = fieldErrors["password"]
                binding.layoutConfirm.error = fieldErrors["password_confirmation"]
                Toast.makeText(this@RegisterActivity, msg, Toast.LENGTH_LONG).show()
            } catch (e: Exception) {
                Toast.makeText(this@RegisterActivity, e.message ?: "Error de red", Toast.LENGTH_LONG).show()
            } finally {
                binding.progress.visibility = View.GONE
            }
        }
    }

    private fun parseErrors(raw: String?): Pair<String, Map<String, String?>> {
        if (raw.isNullOrBlank()) return "Datos inválidos" to emptyMap()
        return try {
            val obj = org.json.JSONObject(raw)
            val message = obj.optString("message", "Error")
            val errors = mutableMapOf<String, String?>()
            if (obj.has("errors")) {
                val eobj = obj.getJSONObject("errors")
                errors["name"] = eobj.optJSONArray("name")?.optString(0)
                errors["email"] = eobj.optJSONArray("email")?.optString(0)
                errors["password"] = eobj.optJSONArray("password")?.optString(0)
                errors["password_confirmation"] = eobj.optJSONArray("password_confirmation")?.optString(0)
            }
            message to errors
        } catch (e: Exception) {
            "Error" to emptyMap()
        }
    }
}
