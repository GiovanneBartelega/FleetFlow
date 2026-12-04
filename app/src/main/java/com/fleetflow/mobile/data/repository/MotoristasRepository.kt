package com.fleetflow.mobile.data.repository

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import com.fleetflow.mobile.data.api.ApiClient
import com.fleetflow.mobile.data.api.MotoristasApi
import com.fleetflow.mobile.data.model.CadastrarMotoristaDto
import com.fleetflow.mobile.data.model.ErrorResponseDto
import com.fleetflow.mobile.data.model.MotoristaDto
import com.google.gson.Gson
import retrofit2.Response
import java.io.IOException

// A lista fica apenas na sessão: acesso e cadastro exigem conexão com a API.
object MotoristasRepository {
    private lateinit var api: MotoristasApi
    val motoristas = mutableStateListOf<MotoristaDto>()

    fun init(context: Context) {
        if (!::api.isInitialized) api = ApiClient.getRetrofit(context.applicationContext).create(MotoristasApi::class.java)
    }

    suspend fun carregar() {
        val lista = conferir(api.listar()).data
        motoristas.clear()
        motoristas.addAll(lista)
    }

    suspend fun cadastrar(dados: CadastrarMotoristaDto) {
        val motorista = conferir(api.criar(dados))
        motoristas.removeAll { it.id == motorista.id }
        motoristas.add(motorista)
    }

    fun limpar() = motoristas.clear()

    private fun <T> conferir(response: Response<T>): T {
        if (!response.isSuccessful) {
            val erro = runCatching { Gson().fromJson(response.errorBody()?.string(), ErrorResponseDto::class.java) }.getOrNull()
            val detalhe = erro?.error?.details?.firstOrNull()?.let { listOfNotNull(it["campo"], it["mensagem"]).joinToString(": ") }
            throw IllegalStateException(detalhe?.takeIf { it.isNotBlank() } ?: erro?.error?.message ?: "Erro ${response.code()} ao comunicar com a API.")
        }
        return response.body() ?: throw IllegalStateException("A API retornou uma resposta vazia.")
    }
}
