package com.fleetflow.mobile.data.model

data class MotoristaDto(
    val id: String,
    val nome: String,
    val email: String,
    val categoriaCnh: String? = null,
    val validadeCnh: String? = null,
)

data class MotoristasPageDto(val data: List<MotoristaDto>)

data class CadastrarMotoristaDto(
    val nome: String,
    val email: String,
    val categoriaCnh: String? = null,
    val validadeCnh: String? = null,
)
