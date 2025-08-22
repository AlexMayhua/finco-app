package com.aekma.fincoapp.data.network

import com.aekma.fincoapp.data.network.dto.LoginRequest
import com.aekma.fincoapp.data.network.dto.LoginResponse
import com.aekma.fincoapp.data.network.dto.RegisterRequest
import com.aekma.fincoapp.data.network.dto.RegisterResponse
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.PartMap
import retrofit2.http.PUT
import com.aekma.fincoapp.data.network.dto.ProfileResponse
import com.aekma.fincoapp.data.network.dto.ProfileUpdateRequest

interface ApiService {
    @POST("/api/auth/login")
    suspend fun login(@Body body: LoginRequest): Response<LoginResponse>

    @POST("/api/auth/register")
    suspend fun register(@Body body: RegisterRequest): Response<RegisterResponse>

    @GET("/api/profile/me")
    suspend fun getProfile(): Response<ProfileResponse>

    @Multipart
    @PUT("/api/profile")
    suspend fun updateProfile(
        @PartMap fields: Map<String, @JvmSuppressWildcards RequestBody>,
        @Part profile_photo_file: MultipartBody.Part? = null,
    ): Response<ProfileResponse>

    @PUT("/api/profile")
    suspend fun updateProfileJson(@Body body: ProfileUpdateRequest): Response<ProfileResponse>
}
