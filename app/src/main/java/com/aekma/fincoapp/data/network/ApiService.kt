package com.aekma.fincoapp.data.network

import com.aekma.fincoapp.data.network.dto.LoginRequest
import com.aekma.fincoapp.data.network.dto.LoginResponse
import com.aekma.fincoapp.data.network.dto.RegisterRequest
import com.aekma.fincoapp.data.network.dto.RegisterResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface ApiService {
    @POST("/api/auth/login")
    suspend fun login(@Body body: LoginRequest): Response<LoginResponse>

    @POST("/api/auth/register")
    suspend fun register(@Body body: RegisterRequest): Response<RegisterResponse>
}
