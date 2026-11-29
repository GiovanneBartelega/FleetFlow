package com.fleetflow.mobile.data.repository

import android.content.Context
import com.fleetflow.mobile.data.api.ApiClient
import com.fleetflow.mobile.data.api.RelatoriosApi
import com.fleetflow.mobile.data.export.FiltrosRelatorio
import com.fleetflow.mobile.data.export.TipoRelatorio
import com.fleetflow.mobile.data.model.ErrorResponseDto
import com.fleetflow.mobile.data.model.RelatorioCompleto
import com.google.gson.Gson
import retrofit2.Response

// Relatórios da API (contrato de 25/11, docs/CONTRATO-RELATORIOS-25-11.md):
// - financeiro: GET /api/relatorios/financeiro (transações, totais e resumo por categoria);
// - por viagem: GET /api/relatorios/logistico (uma linha por viagem encerrada);
// - por veículo, rota ou motorista: GET /api/relatorios/rentabilidade.
// O /consolidado junta o financeiro e o logístico numa resposta só. A tela mostra um relatório
// por vez e o Gestor de Frota não pode receber o financeiro, então ela chama cada um separado.
//
// A tela usa pelo cache local dos painéis (rememberPainel): sem conexão, ficam os números salvos
// e a exportação continua funcionando (especificação, Módulo 6).
// Sem rede, a exceção do Retrofit (IOException) passa direto: o painel mostra "sem conexão".
// Erro da API vira ApiException com uma mensagem que dá para mostrar.
object RelatorioRepository {

    suspend fun carregar(context: Context, filtros: FiltrosRelatorio): RelatorioCompleto {
        val api = ApiClient.getRetrofit(context).create(RelatoriosApi::class.java)
        val query = filtros.query()
        return when (filtros.tipo) {
            TipoRelatorio.FINANCEIRO -> RelatorioCompleto(financeiro = verificar(api.financeiro(query)))
            TipoRelatorio.VIAGEM -> RelatorioCompleto(logistico = verificar(api.logistico(query)))
            else -> RelatorioCompleto(rentabilidade = verificar(api.rentabilidade(query)))
        }
    }

    private fun <T> verificar(resposta: Response<T>): T {
        if (resposta.isSuccessful) {
            return resposta.body() ?: throw ApiException(null, "O servidor devolveu um relatório vazio")
        }
        val erro = runCatching {
            Gson().fromJson(resposta.errorBody()?.string(), ErrorResponseDto::class.java)?.error
        }.getOrNull()
        val mensagem = when (resposta.code()) {
            401 -> "Sessão expirada. Entre de novo"
            403 -> "Seu perfil não tem acesso a este relatório"
            else -> erro?.message?.takeIf { it.isNotBlank() } ?: "Erro ${resposta.code()} no servidor"
        }
        throw ApiException(erro?.code, mensagem)
    }
}
