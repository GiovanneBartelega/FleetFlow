package com.fleetflow.mobile.data.export

import com.fleetflow.mobile.data.repository.RegrasCache
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale

// Parte "pura" (sem Android): filtros, nomes de arquivo e formatação pt-BR. Fica separada para
// ser testada no JVM (RelatorioFormatoTest) e reaproveitada pela tela, pelo PDF e pelo CSV.

private val PT_BR = Locale("pt", "BR")
private val DIA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy")
private val DIA_HORA: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm")

enum class PeriodoRelatorio(val rotulo: String) {
    ESTE_MES("Este mês"),
    MES_PASSADO("Mês passado"),
    ULTIMOS_12_MESES("12 meses");

    // Datas no formato que a API espera (AAAA-MM-DD). O "fim" é inclusivo.
    fun intervalo(hoje: Calendar = Calendar.getInstance()): Pair<String, String> {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val inicio = hoje.clone() as Calendar
        val fim = hoje.clone() as Calendar
        when (this) {
            ESTE_MES -> {
                inicio.set(Calendar.DAY_OF_MONTH, 1)
                fim.set(Calendar.DAY_OF_MONTH, fim.getActualMaximum(Calendar.DAY_OF_MONTH))
            }
            MES_PASSADO -> {
                inicio.set(Calendar.DAY_OF_MONTH, 1)
                inicio.add(Calendar.MONTH, -1)
                fim.set(Calendar.DAY_OF_MONTH, 1)
                fim.add(Calendar.MONTH, -1)
                fim.set(Calendar.DAY_OF_MONTH, fim.getActualMaximum(Calendar.DAY_OF_MONTH))
            }
            ULTIMOS_12_MESES -> {
                inicio.set(Calendar.DAY_OF_MONTH, 1)
                inicio.add(Calendar.MONTH, -11)
                fim.set(Calendar.DAY_OF_MONTH, fim.getActualMaximum(Calendar.DAY_OF_MONTH))
            }
        }
        return fmt.format(inicio.time) to fmt.format(fim.time)
    }
}

// Os relatórios da tela. FINANCEIRO é o da US14 (todas as transações do período) e VIAGEM é o
// logístico (uma linha por viagem); os outros três são a rentabilidade agrupada da tela do Douglas.
enum class TipoRelatorio(
    val rotulo: String,           // chip da tela
    val titulo: String,           // título do PDF e assunto do compartilhamento
    val arquivo: String,          // parte do nome do arquivo
    val agrupar: String? = null,  // rentabilidade: parâmetro "agrupar" da API
    val coluna: String = "",      // rentabilidade: título da primeira coluna
) {
    FINANCEIRO("Financeiro", "Relatório financeiro", "financeiro"),
    VIAGEM("Por viagem", "Relatório logístico por viagem", "logistico"),
    VEICULO("Por veículo", "Rentabilidade por veículo", "rentabilidade-veiculo", "veiculo", "Veículo"),
    ROTA("Por rota", "Rentabilidade por rota", "rentabilidade-rota", "rota", "Rota"),
    MOTORISTA("Por motorista", "Rentabilidade por motorista", "rentabilidade-motorista", "motorista", "Motorista");

    companion object {
        // O financeiro é do Administrador e do Financeiro; o Gestor de Frota exporta o
        // logístico e vê a rentabilidade da frota.
        fun disponiveis(podeFinanceiro: Boolean): List<TipoRelatorio> =
            if (podeFinanceiro) entries.toList() else entries.filter { it != FINANCEIRO }
    }
}

enum class RegimeRelatorio(val param: String, val rotulo: String) {
    CAIXA("caixa", "Caixa (pago)"),
    COMPETENCIA("competencia", "Competência"),
}

// Status das transações do relatório financeiro. No regime de caixa só entram as pagas, então o
// filtro só aparece (e só vale) no regime de competência.
enum class StatusRelatorio(val param: String?, val rotulo: String, val arquivo: String?) {
    TODOS(null, "Todos", null),
    PAGO("Pago", "Pagos", "pagos"),
    PENDENTE("Pendente", "Pendentes", "pendentes"),
}

// Os filtros da tela, com as datas já calculadas: o arquivo exportado bate com o que está na tela.
data class FiltrosRelatorio(
    val tipo: TipoRelatorio,
    val periodo: PeriodoRelatorio,
    val regime: RegimeRelatorio,
    val status: StatusRelatorio,
    val inicio: String,   // AAAA-MM-DD
    val fim: String,      // AAAA-MM-DD, inclusivo
) {
    val titulo: String get() = tipo.titulo

    val statusAplicado: StatusRelatorio
        get() = if (tipo == TipoRelatorio.FINANCEIRO && regime == RegimeRelatorio.COMPETENCIA) status
        else StatusRelatorio.TODOS

    val endpoint: String
        get() = when (tipo) {
            TipoRelatorio.FINANCEIRO -> "financeiro"
            TipoRelatorio.VIAGEM -> "logistico"
            else -> "rentabilidade"
        }

    // Parâmetros da chamada à API (GET /api/relatorios/<endpoint>).
    fun query(): Map<String, String> = buildMap {
        put("inicio", inicio)
        put("fim", fim)
        put("regime", regime.param)
        tipo.agrupar?.let { put("agrupar", it) }
        statusAplicado.param?.let { put("status", it) }
    }

    // Chave do cache local dos painéis: o mesmo filtro cai sempre na mesma linha.
    fun chaveCache(): String = RegrasCache.chave("relatorios/$endpoint", query())

    // Linha de filtros do cabeçalho do PDF (especificação: o PDF diz o período e os filtros).
    fun descricao(): String = buildString {
        append("Período: ${dataBr(inicio)} a ${dataBr(fim)}")
        append("   ·   Regime: ${regime.rotulo}")
        if (statusAplicado != StatusRelatorio.TODOS) append("   ·   Status: ${statusAplicado.rotulo}")
    }

    companion object {
        fun de(
            tipo: TipoRelatorio,
            periodo: PeriodoRelatorio,
            regime: RegimeRelatorio,
            status: StatusRelatorio = StatusRelatorio.TODOS,
            hoje: Calendar = Calendar.getInstance(),
        ): FiltrosRelatorio {
            val (inicio, fim) = periodo.intervalo(hoje)
            return FiltrosRelatorio(tipo, periodo, regime, status, inicio, fim)
        }
    }
}

// De onde vieram os números do arquivo: hora em que a API respondeu e se, na hora de exportar,
// o app estava sem conexão (especificação: sem conexão, avisa a data do último sync no rodapé).
data class OrigemDados(val atualizadoEm: Long, val semConexao: Boolean)

// Especificação: nome de arquivo previsível, como fleetflow-financeiro-2026-09.pdf. Os filtros
// entram no nome: fleetflow-financeiro-competencia-pendentes-2026-11.csv,
// fleetflow-logistico-2025-12-a-2026-11.pdf, fleetflow-rentabilidade-veiculo-2026-10.pdf.
fun nomeArquivo(filtros: FiltrosRelatorio, extensao: String): String {
    val partes = listOfNotNull(
        "fleetflow",
        filtros.tipo.arquivo,
        if (filtros.regime == RegimeRelatorio.COMPETENCIA) "competencia" else null,
        filtros.statusAplicado.arquivo,
        periodoArquivo(filtros.inicio, filtros.fim),
    )
    return partes.joinToString("-") + ".$extensao"
}

// Um mês fechado vira "2026-11"; meses inteiros, "2025-12-a-2026-11"; o resto, as duas datas.
internal fun periodoArquivo(inicio: String, fim: String): String {
    val i = runCatching { LocalDate.parse(inicio) }.getOrNull()
    val f = runCatching { LocalDate.parse(fim) }.getOrNull()
    if (i == null || f == null) return "$inicio-a-$fim"
    val mesesInteiros = i.dayOfMonth == 1 && f.dayOfMonth == f.lengthOfMonth()
    return when {
        mesesInteiros && i.year == f.year && i.month == f.month ->
            String.format(Locale.ROOT, "%04d-%02d", i.year, i.monthValue)
        mesesInteiros ->
            String.format(Locale.ROOT, "%04d-%02d-a-%04d-%02d", i.year, i.monthValue, f.year, f.monthValue)
        else -> "$inicio-a-$fim"
    }
}

// "2026-11-01" -> "01/11/2026"
fun dataBr(iso: String): String {
    val p = iso.split("-")
    return if (p.size == 3) "${p[2]}/${p[1]}/${p[0]}" else iso
}

// Data que vem da API -> "dd/MM/yyyy".
// - "2026-11-03" (coluna DATE, como a data das transações): o dia como está, sem fuso.
// - "2026-11-09T23:56:00.000Z" (ISO, a maioria dos endpoints) e "2026-11-09 23:56:00.000"
//   (data do relatório logístico, em UTC sem o Z): convertidas para o fuso do aparelho. Uma
//   viagem fechada às 23:56 do dia 09 em São Paulo é 02:56 do dia 10 em UTC.
fun dataBrDaApi(valor: String?, zona: ZoneId = ZoneId.systemDefault()): String {
    val v = valor?.trim().orEmpty()
    if (v.isEmpty()) return ""
    if (v.length == 10) return dataBr(v)
    instanteDaApi(v)?.let { return it.atZone(zona).format(DIA) }
    return if (v.length > 10) dataBr(v.take(10)) else v
}

internal fun instanteDaApi(valor: String): Instant? {
    val iso = valor.trim().replace(' ', 'T')
    return runCatching { OffsetDateTime.parse(iso).toInstant() }.getOrNull()
        ?: runCatching { LocalDateTime.parse(iso).toInstant(ZoneOffset.UTC) }.getOrNull()
}

// Hora do aparelho -> "23/11/2026 às 19:46".
fun dataHoraBr(millis: Long, zona: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochMilli(millis).atZone(zona).format(DIA_HORA)

// "ABC1D23" -> "ABC-1D23", como na Frota e nas Viagens.
fun placaBr(placa: String): String =
    if (placa.length == 7 && '-' !in placa) "${placa.substring(0, 3)}-${placa.substring(3)}" else placa

// Tipo da categoria como a API manda ("Entrada"/"Saida") -> como a tela escreve.
fun tipoBr(tipo: String?): String = when {
    tipo == null -> ""
    tipo.equals("Saida", ignoreCase = true) || tipo.equals("Saída", ignoreCase = true) -> "Saída"
    tipo.equals("Entrada", ignoreCase = true) -> "Entrada"
    else -> tipo
}

fun ehEntrada(tipo: String?): Boolean = tipo.equals("Entrada", ignoreCase = true)

fun moedaBr(v: Double): String = "R$ " + numeroBr(v, 2)

// 1234.5 -> "1.234,50"
fun numeroBr(v: Double, casas: Int = 2): String =
    String.format(PT_BR, "%,.${casas}f", v)

// 34915 -> "34.915"
fun inteiroBr(v: Int): String = String.format(PT_BR, "%,d", v)

fun percentualBr(v: Double?): String = if (v == null) "—" else numeroBr(v, 1) + "%"

fun moedaOuTraco(v: Double?): String = if (v == null) "—" else moedaBr(v)

fun numeroOuTraco(v: Double?, casas: Int = 2): String = if (v == null) "—" else numeroBr(v, casas)
