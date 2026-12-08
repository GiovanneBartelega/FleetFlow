package com.fleetflow.mobile.ui.components

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

// Datas e números das telas 2.0, sempre em pt-BR e no fuso do aparelho.

private val BR = Locale.forLanguageTag("pt-BR")
private val DATA_BR: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val DIA_MES: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM")
private val HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

// "2026-12-03" ou "2026-12-03T10:00:00Z" -> data local. Null se vazio ou inválido.
fun dataDaApi(texto: String?): LocalDate? {
    if (texto.isNullOrBlank()) return null
    return runCatching { Instant.parse(texto).atZone(ZoneId.systemDefault()).toLocalDate() }.getOrNull()
        ?: runCatching { LocalDate.parse(texto.take(10)) }.getOrNull()
}

// "dd/MM/yyyy" (como a tela de Finanças guarda) -> data. Null se vazio ou inválido.
fun dataDaTela(texto: String?): LocalDate? {
    if (texto.isNullOrBlank()) return null
    return runCatching { LocalDate.parse(texto, DATA_BR) }.getOrNull()
}

fun dataBr(data: LocalDate): String = data.format(DATA_BR)

fun dataBr(texto: String?): String = dataDaApi(texto)?.let { dataBr(it) } ?: "—"

fun diaMes(data: LocalDate): String = data.format(DIA_MES)

// ISO-8601 com hora -> "06:20" no fuso do aparelho.
fun horaBr(iso: String?): String {
    if (iso.isNullOrBlank()) return "—"
    return runCatching { Instant.parse(iso).atZone(ZoneId.systemDefault()).format(HORA) }.getOrDefault("—")
}

// "Hoje", "Ontem", "Amanhã" ou "Qui, 26 nov" (e o ano quando não é o atual).
fun diaRelativo(data: LocalDate, hoje: LocalDate = LocalDate.now()): String = when (data) {
    hoje -> "Hoje"
    hoje.minusDays(1) -> "Ontem"
    hoje.plusDays(1) -> "Amanhã"
    else -> {
        val semana = data.dayOfWeek.getDisplayName(TextStyle.SHORT, BR).replace(".", "").replaceFirstChar { it.uppercase() }
        val mes = data.month.getDisplayName(TextStyle.SHORT, BR).replace(".", "")
        val ano = if (data.year != hoje.year) " de ${data.year}" else ""
        "$semana, ${data.dayOfMonth} $mes$ano"
    }
}

// Mês por extenso com inicial maiúscula: "Novembro".
fun nomeMes(data: LocalDate): String = data.month.getDisplayName(TextStyle.FULL, BR).replaceFirstChar { it.uppercase() }

// Mês abreviado: "Nov".
fun mesCurto(data: LocalDate): String =
    data.month.getDisplayName(TextStyle.SHORT, BR).replace(".", "").replaceFirstChar { it.uppercase() }

// Quanto tempo desde o instante: "há 3 h 25 min", "há 12 min", "há 2 dias".
fun haQuantoTempo(iso: String?, agora: Instant = Instant.now()): String? {
    if (iso.isNullOrBlank()) return null
    val inicio = runCatching { Instant.parse(iso) }.getOrNull() ?: return null
    val d = Duration.between(inicio, agora)
    if (d.isNegative) return "agora"
    val dias = d.toDays()
    val horas = d.toHours() % 24
    val minutos = d.toMinutes() % 60
    return when {
        dias >= 2 -> "há $dias dias"
        dias == 1L -> "há 1 dia e $horas h"
        d.toHours() >= 1 -> "há ${d.toHours()} h ${minutos} min"
        d.toMinutes() >= 1 -> "há ${d.toMinutes()} min"
        else -> "agora"
    }
}

// Saudação pela hora do dia.
fun saudacao(hora: Int = java.time.LocalTime.now().hour): String = when (hora) {
    in 5..11 -> "Bom dia"
    in 12..17 -> "Boa tarde"
    else -> "Boa noite"
}

// Primeiro nome para a saudação: "Ana Ribeiro" -> "Ana".
fun primeiroNome(nome: String): String = nome.trim().split(" ").firstOrNull { it.isNotBlank() } ?: nome

// 120000 -> "120.000"
fun inteiroBr(valor: Int): String = numeroBr(valor.toDouble(), 0)

fun inteiroBr(valor: Long): String = numeroBr(valor.toDouble(), 0)

// Hora de "atualizado às" a partir de milissegundos: "Hoje, 13:42" ou "02/12, 13:42".
fun atualizadoEm(millis: Long?): String? {
    if (millis == null) return null
    val momento = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    val dia = momento.toLocalDate()
    val hoje = LocalDate.now()
    val parteDia = when (dia) {
        hoje -> "hoje"
        hoje.minusDays(1) -> "ontem"
        else -> diaMes(dia)
    }
    return "$parteDia às ${momento.format(HORA)}"
}
