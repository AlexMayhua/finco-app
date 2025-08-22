package com.aekma.fincoapp.profile

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Patterns
import android.app.DatePickerDialog
import java.util.Calendar
import java.text.SimpleDateFormat
import java.util.Locale
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import com.aekma.fincoapp.data.network.RetrofitClient
import com.aekma.fincoapp.data.storage.TokenStore
import com.aekma.fincoapp.databinding.ActivityProfileBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import coil.load

class ProfileActivity : AppCompatActivity() {
    private lateinit var binding: ActivityProfileBinding
    private var imageUri: Uri? = null

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            imageUri = uri
            binding.ivAvatar.setImageURI(uri)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupGenderDropdown()
        setupBirthDatePicker()
        binding.toolbar.setNavigationOnClickListener { finish() }
        binding.btnPickImage.setOnClickListener { pickImage.launch("image/*") }
        binding.btnSave.setOnClickListener { submitUpdate() }

        // Precarga desde caché si existe y verifica token
        lifecycleScope.launch {
            val store = TokenStore(this@ProfileActivity)
            store.getProfile()?.let { fillForm(it) }
            val token = store.getToken()
            if (token.isNullOrBlank()) {
                Toast.makeText(this@ProfileActivity, "Sesión expirada", Toast.LENGTH_SHORT).show()
                finish()
                return@launch
            }
            loadProfile() // luego refresca desde API
        }
    }

    private fun setupGenderDropdown() {
        val genders = listOf("male", "female", "other")
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, genders)
        binding.inputGender.setAdapter(adapter)
    }

    private fun loadProfile() {
        binding.progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val api = RetrofitClient.getApiService(this@ProfileActivity)
                val resp = api.getProfile()
                if (resp.isSuccessful) {
                    val p = resp.body()?.data
                    if (p != null) fillForm(p)
                } else {
                    if (resp.code() == 401) {
                        TokenStore(this@ProfileActivity).clear()
                        Toast.makeText(this@ProfileActivity, "Sesión expirada", Toast.LENGTH_SHORT).show()
                        finish()
                        return@launch
                    }
                    Toast.makeText(this@ProfileActivity, resp.errorBody()?.string() ?: "Error", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@ProfileActivity, e.message ?: "Error", Toast.LENGTH_LONG).show()
            } finally {
                binding.progress.visibility = View.GONE
            }
        }
    }

    private fun fillForm(p: com.aekma.fincoapp.data.network.dto.Profile) {
        binding.inputFirstName.setText(p.first_name ?: "")
        binding.inputLastName.setText(p.last_name ?: "")
        binding.inputBirthDate.setText(p.birth_date ?: "")
        binding.inputGender.setText(p.gender ?: "", false)
        binding.inputPhone.setText(p.phone ?: "")
        binding.inputAddress.setText(p.address ?: "")
        binding.inputBio.setText(p.bio ?: "")
        binding.inputOccupation.setText(p.occupation ?: "")
        // Cargar foto con Coil si hay URL
        p.profile_photo_url?.let { url ->
            if (url.isNotBlank()) {
                binding.ivAvatar.load(url) {
                    crossfade(true)
                }
            }
        }
    }

    private fun setupBirthDatePicker() {
        // Evitar teclado
        binding.inputBirthDate.showSoftInputOnFocus = false
        val openPicker = View.OnClickListener {
            val cal = Calendar.getInstance()
            // Si ya hay una fecha, usarla
            val txt = binding.inputBirthDate.text?.toString()?.trim().orEmpty()
            if (txt.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
                try {
                    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                    cal.time = sdf.parse(txt) ?: cal.time
                } catch (_: Exception) {}
            }
            val y = cal.get(Calendar.YEAR)
            val m = cal.get(Calendar.MONTH)
            val d = cal.get(Calendar.DAY_OF_MONTH)
            val dlg = DatePickerDialog(this, { _, year, month, dayOfMonth ->
                val pickCal = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth)
                }
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                binding.inputBirthDate.setText(sdf.format(pickCal.time))
            }, y, m, d)
            dlg.show()
        }
        binding.inputBirthDate.setOnClickListener(openPicker)
        binding.layoutBirthDate.setEndIconOnClickListener(openPicker)
    }

    private fun submitUpdate() {
        val firstName = binding.inputFirstName.text?.toString()?.trim().orEmpty()
        val lastName = binding.inputLastName.text?.toString()?.trim().orEmpty()
        val birthDate = binding.inputBirthDate.text?.toString()?.trim().orEmpty()
        val gender = binding.inputGender.text?.toString()?.trim().orEmpty()
        val phone = binding.inputPhone.text?.toString()?.trim().orEmpty()
        val address = binding.inputAddress.text?.toString()?.trim().orEmpty()
        val bio = binding.inputBio.text?.toString()?.trim().orEmpty()
        val occupation = binding.inputOccupation.text?.toString()?.trim().orEmpty()
        val profilePhoto = binding.inputProfilePhotoUrl.text?.toString()?.trim().orEmpty()

        var ok = true
        if (firstName.isBlank()) { binding.layoutFirstName.error = "Requerido"; ok = false } else binding.layoutFirstName.error = null
        if (lastName.isBlank()) { binding.layoutLastName.error = "Requerido"; ok = false } else binding.layoutLastName.error = null
        if (birthDate.isNotBlank() && !birthDate.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
            binding.layoutBirthDate.error = "Formato YYYY-MM-DD"; ok = false
        } else binding.layoutBirthDate.error = null
        if (gender.isNotBlank() && gender !in listOf("male", "female", "other")) {
            binding.layoutGender.error = "male|female|other"; ok = false
        } else binding.layoutGender.error = null
        if (profilePhoto.isNotBlank() && !Patterns.WEB_URL.matcher(profilePhoto).matches()) {
            binding.layoutProfilePhotoUrl.error = "URL inválida"; ok = false
        } else binding.layoutProfilePhotoUrl.error = null
        if (!ok) return

        binding.progress.visibility = View.VISIBLE
        lifecycleScope.launch {
            try {
                val api = RetrofitClient.getApiService(this@ProfileActivity)
                val filePart = withContext(Dispatchers.IO) { imageUri?.toMultipart("profile_photo_file") }
                val resp = if (filePart != null) {
                    val parts = mutableMapOf<String, RequestBody>()
                    fun add(name: String, value: String) { if (value.isNotBlank()) parts[name] = value.toRequestBody("text/plain".toMediaTypeOrNull()) }
                    add("first_name", firstName)
                    add("last_name", lastName)
                    add("birth_date", birthDate)
                    add("gender", gender)
                    add("phone", phone)
                    add("address", address)
                    add("bio", bio)
                    add("occupation", occupation)
                    api.updateProfile(parts, filePart)
                } else {
                    val body = com.aekma.fincoapp.data.network.dto.ProfileUpdateRequest(
                        first_name = firstName.ifBlank { null },
                        last_name = lastName.ifBlank { null },
                        birth_date = birthDate.ifBlank { null },
                        gender = gender.ifBlank { null },
                        phone = phone.ifBlank { null },
                        address = address.ifBlank { null },
                        profile_photo = profilePhoto.ifBlank { null },
                        bio = bio.ifBlank { null },
                        occupation = occupation.ifBlank { null },
                    )
                    api.updateProfileJson(body)
                }
                if (resp.isSuccessful) {
                    Toast.makeText(this@ProfileActivity, resp.body()?.message ?: "Actualizado", Toast.LENGTH_SHORT).show()
                    resp.body()?.data?.let {
                        fillForm(it)
                        TokenStore(this@ProfileActivity).saveProfile(it)
                    }
                } else {
                    if (resp.code() == 401) {
                        TokenStore(this@ProfileActivity).clear()
                        Toast.makeText(this@ProfileActivity, "Sesión expirada", Toast.LENGTH_SHORT).show()
                        finish()
                        return@launch
                    }
                    val raw = resp.errorBody()?.string()
                    val (msg, fieldErrors) = parseErrors(raw)
                    binding.layoutFirstName.error = fieldErrors["first_name"]
                    binding.layoutLastName.error = fieldErrors["last_name"]
                    binding.layoutBirthDate.error = fieldErrors["birth_date"]
                    binding.layoutGender.error = fieldErrors["gender"]
                    binding.layoutPhone.error = fieldErrors["phone"]
                    binding.layoutAddress.error = fieldErrors["address"]
                    binding.layoutProfilePhotoUrl.error = fieldErrors["profile_photo"]
                    binding.layoutBio.error = fieldErrors["bio"]
                    binding.layoutOccupation.error = fieldErrors["occupation"]
                    Toast.makeText(this@ProfileActivity, msg, Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                Toast.makeText(this@ProfileActivity, e.message ?: "Error", Toast.LENGTH_LONG).show()
            } finally {
                binding.progress.visibility = View.GONE
            }
        }
    }

    private fun parseErrors(raw: String?): Pair<String, Map<String, String?>> {
        if (raw.isNullOrBlank()) return "Error" to emptyMap()
        return try {
            val obj = org.json.JSONObject(raw)
            val message = obj.optString("message", "Error")
            val errors = mutableMapOf<String, String?>()
            if (obj.has("errors")) {
                val eobj = obj.getJSONObject("errors")
                listOf("first_name","last_name","birth_date","gender","phone","address","profile_photo","profile_photo_file","bio","occupation").forEach {
                    errors[it] = eobj.optJSONArray(it)?.optString(0)
                }
            }
            message to errors
        } catch (e: Exception) {
            "Error" to emptyMap()
        }
    }

    private fun Uri.toMultipart(name: String): MultipartBody.Part? {
        return try {
            val mime = contentResolver.getType(this) ?: "image/*"
            val input = contentResolver.openInputStream(this) ?: return null
            val temp = File.createTempFile("profile_photo_", ".tmp", cacheDir)
            temp.outputStream().use { out -> input.copyTo(out) }
            val req = temp.asRequestBody(mime.toMediaTypeOrNull())
            MultipartBody.Part.createFormData(name, "photo", req)
        } catch (_: Exception) {
            null
        }
    }
}
