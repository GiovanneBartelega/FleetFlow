package com.fleetflow.mobile.data.api

import com.fleetflow.mobile.data.model.CadastrarMotoristaDto
import com.fleetflow.mobile.data.model.MotoristaDto
import com.fleetflow.mobile.data.model.MotoristasPageDto
import com.google.gson.JsonObject
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PATCH
import retrofit2.http.Path

interface MotoristasApi {
    @GET("api/motoristas") suspend fun listar(): Response<MotoristasPageDto>
    @POST("api/motoristas") suspend fun criar(@Body body: CadastrarMotoristaDto): Response<MotoristaDto>
    @PATCH("api/motoristas/{id}") suspend fun atualizarCnh(@Path("id") id: String, @Body body: JsonObject): Response<MotoristaDto>
    @DELETE("api/motoristas/{id}") suspend fun excluir(@Path("id") id: String): Response<Unit>
}
