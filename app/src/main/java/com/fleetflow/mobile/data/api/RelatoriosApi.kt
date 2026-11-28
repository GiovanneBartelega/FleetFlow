package com.fleetflow.mobile.data.api

import com.fleetflow.mobile.data.model.RelatorioFinanceiroDto
import com.fleetflow.mobile.data.model.RelatorioLogisticoDto
import com.fleetflow.mobile.data.model.RelatorioResponseDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.QueryMap

// Relatórios da API (contrato em docs/CONTRATO-RELATORIOS-25-11.md).
interface RelatoriosApi {
    @GET("api/relatorios/rentabilidade")
    suspend fun rentabilidade(@QueryMap query: Map<String, String>): Response<RelatorioResponseDto>

    @GET("api/relatorios/financeiro")
    suspend fun financeiro(@QueryMap query: Map<String, String>): Response<RelatorioFinanceiroDto>

    @GET("api/relatorios/logistico")
    suspend fun logistico(@QueryMap query: Map<String, String>): Response<RelatorioLogisticoDto>
}
