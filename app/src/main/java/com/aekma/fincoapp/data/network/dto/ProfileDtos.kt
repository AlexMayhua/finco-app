package com.aekma.fincoapp.data.network.dto

data class ProfileResponse(
    val success: Boolean? = null,
    val message: String? = null,
    val data: Profile? = null,
    val errors: Map<String, List<String>>? = null,
)

data class Profile(
    val id: Int? = null,
    val user_id: String? = null,
    val first_name: String? = null,
    val last_name: String? = null,
    val birth_date: String? = null,
    val gender: String? = null,
    val phone: String? = null,
    val address: String? = null,
    val profile_photo: String? = null,
    val profile_photo_url: String? = null,
    val bio: String? = null,
    val occupation: String? = null,
    val created_at: String? = null,
    val updated_at: String? = null,
)

data class ProfileUpdateRequest(
    val first_name: String? = null,
    val last_name: String? = null,
    val birth_date: String? = null,
    val gender: String? = null,
    val phone: String? = null,
    val address: String? = null,
    val profile_photo: String? = null,
    val bio: String? = null,
    val occupation: String? = null,
)
