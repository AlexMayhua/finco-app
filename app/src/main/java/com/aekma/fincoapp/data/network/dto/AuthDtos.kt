package com.aekma.fincoapp.data.network.dto

data class LoginRequest(
    val email: String,
    val password: String,
)

data class LoginResponse(
    val success: Boolean? = null,
    val message: String? = null,
    val data: LoginData? = null,
    val errors: Map<String, List<String>>? = null,
)

data class LoginData(
    val user: UserSummary? = null,
    val token: String? = null,
    val token_type: String? = null,
)

data class UserSummary(
    val id: Int? = null,
    val name: String? = null,
    val email: String? = null,
    val profile: Profile? = null,
)

data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String,
    val password_confirmation: String,
)

data class RegisterResponse(
    val success: Boolean? = null,
    val message: String? = null,
    val data: LoginData? = null,
    val errors: Map<String, List<String>>? = null,
)
