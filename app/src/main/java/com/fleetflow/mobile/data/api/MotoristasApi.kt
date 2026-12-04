package com.fleetflow.mobile.data.api

import com.fleetflow.mobile.data.model.CadastrarMotoristaDto
import com.fleetflow.mobile.data.model.MotoristaDto
import com.fleetflow.mobile.data.model.MotoristasPageDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface MotoristasApi {
    @GET("api/motoristas") suspend fun listar(): Response<MotoristasPageDto>
    @POST("api/motoristas") suspend fun criar(@Body body: CadastrarMotoristaDto): Response<MotoristaDto>
}
