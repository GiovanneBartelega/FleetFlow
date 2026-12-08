package com.fleetflow.mobile.data.repository

import android.content.Context
import androidx.compose.runtime.mutableStateListOf
import com.fleetflow.mobile.data.api.ApiClient
import com.fleetflow.mobile.data.api.MotoristasApi
import com.fleetflow.mobile.data.model.CadastrarMotoristaDto
import com.fleetflow.mobile.data.model.ErrorResponseDto
import com.fleetflow.mobile.data.model.MotoristaDto
import com.google.gson.Gson
import com.google.gson.JsonObject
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

    // A API responde 200 quando reativa uma conta e 201 para novo cadastro.
    suspend fun cadastrar(dados: CadastrarMotoristaDto): Pair<MotoristaDto, Boolean> {
        val resposta = api.criar(dados)
        val motorista = conferir(resposta)
        motoristas.removeAll { it.id == motorista.id }
        motoristas.add(motorista)
        return motorista to (resposta.code() == 200)
    }

    suspend fun excluir(id: String) {
        val resposta = api.excluir(id)
        verificarErro(resposta)
        motoristas.removeAll { it.id == id }
    }

    suspend fun atualizarCnh(id: String, categoria: String?, validade: String?): MotoristaDto {
        val dados = JsonObject().apply {
            if (categoria != null) addProperty("categoriaCnh", categoria)
            if (validade != null) addProperty("validadeCnh", validade)
        }
        val motorista = conferir(api.atualizarCnh(id, dados))
        val indice = motoristas.indexOfFirst { it.id == motorista.id }
        if (indice >= 0) motoristas[indice] = motorista else motoristas.add(motorista)
        return motorista
    }

    fun limpar() = motoristas.clear()

    private fun <T> conferir(response: Response<T>): T {
        verificarErro(response)
        return response.body() ?: throw IllegalStateException("A API retornou uma resposta vazia.")
    }

    private fun verificarErro(response: Response<*>) {
        if (!response.isSuccessful) {
            val erro = runCatching { Gson().fromJson(response.errorBody()?.string(), ErrorResponseDto::class.java) }.getOrNull()
            val detalhe = erro?.error?.details?.firstOrNull()?.let { listOfNotNull(it["campo"], it["mensagem"]).joinToString(": ") }
            throw IllegalStateException(detalhe?.takeIf { it.isNotBlank() } ?: erro?.error?.message ?: "Erro ${response.code()} ao comunicar com a API.")
        }
    }
}
