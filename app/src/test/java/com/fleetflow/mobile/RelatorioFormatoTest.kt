package com.fleetflow.mobile

import com.fleetflow.mobile.data.export.ArquivosRelatorio
import com.fleetflow.mobile.data.export.FiltrosRelatorio
import com.fleetflow.mobile.data.export.LinhasRelatorio
import com.fleetflow.mobile.data.export.PeriodoRelatorio
import com.fleetflow.mobile.data.export.RegimeRelatorio
import com.fleetflow.mobile.data.export.StatusRelatorio
import com.fleetflow.mobile.data.export.TipoRelatorio
import com.fleetflow.mobile.data.export.dataBrDaApi
import com.fleetflow.mobile.data.export.dataHoraBr
import com.fleetflow.mobile.data.export.inteiroBr
import com.fleetflow.mobile.data.export.moedaBr
import com.fleetflow.mobile.data.export.nomeArquivo
import com.fleetflow.mobile.data.export.numeroBr
import com.fleetflow.mobile.data.export.percentualBr
import com.fleetflow.mobile.data.export.placaBr
import com.fleetflow.mobile.data.export.tipoBr
import com.fleetflow.mobile.data.model.RelatorioCompleto
import com.fleetflow.mobile.data.model.RelatorioFinanceiroDto
import com.fleetflow.mobile.data.model.RelatorioGrupoDto
import com.fleetflow.mobile.data.model.RelatorioLogisticoDto
import com.fleetflow.mobile.data.model.CategoriaRelatorioDto
import com.fleetflow.mobile.data.model.TransacaoRelatorioDto
import com.fleetflow.mobile.data.model.ViagemRelatorioDto
import com.fleetflow.mobile.data.repository.RegrasCache
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Calendar

// Filtros, nomes de arquivo, formatação e linhas dos relatórios (entrega de 25/11).
class RelatorioFormatoTest {

    private val saoPaulo = ZoneId.of("America/Sao_Paulo")
    private val novembro = dia(2026, 11, 24)

    private fun dia(ano: Int, mes: Int, dia: Int): Calendar =
        Calendar.getInstance().apply { clear(); set(ano, mes - 1, dia) }

    private fun filtros(
        tipo: TipoRelatorio,
        periodo: PeriodoRelatorio = PeriodoRelatorio.ESTE_MES,
        regime: RegimeRelatorio = RegimeRelatorio.CAIXA,
        status: StatusRelatorio = StatusRelatorio.TODOS,
        hoje: Calendar = novembro,
    ) = FiltrosRelatorio.de(tipo, periodo, regime, status, hoje)

    // --- Períodos -----------------------------------------------------------------------------

    @Test
    fun periodosNoFimDoMesENaViradaDoAno() {
        assertEquals("2026-03-01" to "2026-03-31", PeriodoRelatorio.ESTE_MES.intervalo(dia(2026, 3, 31)))
        assertEquals("2026-02-01" to "2026-02-28", PeriodoRelatorio.MES_PASSADO.intervalo(dia(2026, 3, 31)))
        assertEquals("2025-12-01" to "2025-12-31", PeriodoRelatorio.MES_PASSADO.intervalo(dia(2026, 1, 15)))
        assertEquals("2025-02-01" to "2026-01-31", PeriodoRelatorio.ULTIMOS_12_MESES.intervalo(dia(2026, 1, 15)))
    }

    // --- Nome do arquivo (especificação: previsível, como fleetflow-financeiro-2026-09.pdf) -----

    @Test
    fun nomeDoArquivoComOMesEOsFiltros() {
        assertEquals("fleetflow-financeiro-2026-11.pdf", nomeArquivo(filtros(TipoRelatorio.FINANCEIRO), "pdf"))
        assertEquals(
            "fleetflow-financeiro-competencia-pendentes-2026-10.csv",
            nomeArquivo(
                filtros(TipoRelatorio.FINANCEIRO, PeriodoRelatorio.MES_PASSADO, RegimeRelatorio.COMPETENCIA, StatusRelatorio.PENDENTE),
                "csv",
            ),
        )
        assertEquals("fleetflow-logistico-2025-12-a-2026-11.pdf", nomeArquivo(filtros(TipoRelatorio.VIAGEM, PeriodoRelatorio.ULTIMOS_12_MESES), "pdf"))
        assertEquals("fleetflow-rentabilidade-veiculo-2026-11.csv", nomeArquivo(filtros(TipoRelatorio.VEICULO), "csv"))
    }

    @Test
    fun intervaloQueNaoEMesInteiroUsaAsDatas() {
        val f = FiltrosRelatorio(
            TipoRelatorio.ROTA, PeriodoRelatorio.ESTE_MES, RegimeRelatorio.CAIXA, StatusRelatorio.TODOS, "2026-11-05", "2026-11-20",
        )
        assertEquals("fleetflow-rentabilidade-rota-2026-11-05-a-2026-11-20.csv", nomeArquivo(f, "csv"))
    }

    // --- Filtros e permissão -------------------------------------------------------------------

    @Test
    fun statusSoValeNoFinanceiroPorCompetencia() {
        // No regime de caixa só entram as pagas: o status escolhido não vai para a API.
        val caixa = filtros(TipoRelatorio.FINANCEIRO, status = StatusRelatorio.PENDENTE)
        assertEquals(StatusRelatorio.TODOS, caixa.statusAplicado)
        assertFalse("status" in caixa.query())

        val competencia = filtros(TipoRelatorio.FINANCEIRO, regime = RegimeRelatorio.COMPETENCIA, status = StatusRelatorio.PENDENTE)
        assertEquals("Pendente", competencia.query()["status"])
        assertTrue(competencia.descricao().endsWith("Status: Pendentes"))

        val logistico = filtros(TipoRelatorio.VIAGEM, regime = RegimeRelatorio.COMPETENCIA, status = StatusRelatorio.PENDENTE)
        assertFalse("status" in logistico.query())
    }

    @Test
    fun cadaRelatorioChamaSeuEndpointComSuaChaveDeCache() {
        assertEquals(
            "relatorios/financeiro?fim=2026-11-30&inicio=2026-11-01&regime=caixa",
            filtros(TipoRelatorio.FINANCEIRO).chaveCache(),
        )
        assertEquals(
            "relatorios/logistico?fim=2026-11-30&inicio=2026-11-01&regime=competencia",
            filtros(TipoRelatorio.VIAGEM, regime = RegimeRelatorio.COMPETENCIA).chaveCache(),
        )
        assertEquals(
            "relatorios/rentabilidade?agrupar=motorista&fim=2026-11-30&inicio=2026-11-01&regime=caixa",
            filtros(TipoRelatorio.MOTORISTA).chaveCache(),
        )
        assertEquals("Relatório financeiro", filtros(TipoRelatorio.FINANCEIRO).titulo)
        assertEquals("Relatório logístico por viagem", filtros(TipoRelatorio.VIAGEM).titulo)
    }

    @Test
    fun gestorDeFrotaNaoVeORelatorioFinanceiro() {
        assertEquals(TipoRelatorio.FINANCEIRO, TipoRelatorio.disponiveis(podeFinanceiro = true).first())
        val gestor = TipoRelatorio.disponiveis(podeFinanceiro = false)
        assertFalse(TipoRelatorio.FINANCEIRO in gestor)
        assertEquals(TipoRelatorio.VIAGEM, gestor.first())
    }

    // --- Formatação -----------------------------------------------------------------------------

    @Test
    fun formatosEmPortugues() {
        assertEquals("1.234.567,89", numeroBr(1234567.891))
        assertEquals("R$ -150,00", moedaBr(-150.0))
        assertEquals("99,8%", percentualBr(99.8))
        assertEquals("—", percentualBr(null))
        assertEquals("34.915", inteiroBr(34915))
        assertEquals("BRA-2D20", placaBr("BRA2D20"))
        assertEquals("BRA-2D20", placaBr("BRA-2D20"))
        assertEquals("Saída", tipoBr("Saida"))
        assertEquals("Entrada", tipoBr("Entrada"))
    }

    @Test
    fun datasDaApi() {
        // Dia (coluna DATE): fica como está, em qualquer fuso.
        assertEquals("03/11/2026", dataBrDaApi("2026-11-03", ZoneId.of("Asia/Tokyo")))
        // Instante em UTC: vai para o fuso do aparelho. Com "Z", com offset ou sem nada (logístico).
        assertEquals("09/11/2026", dataBrDaApi("2026-11-10T01:30:00.000Z", saoPaulo))
        assertEquals("09/11/2026", dataBrDaApi("2026-11-10T01:30:00+00:00", saoPaulo))
        assertEquals("09/11/2026", dataBrDaApi("2026-11-10 01:30:00.000", saoPaulo))
        assertEquals("10/11/2026", dataBrDaApi("2026-11-10 01:30:00", ZoneId.of("UTC")))
        assertEquals("", dataBrDaApi(null, saoPaulo))
        assertEquals("", dataBrDaApi("  ", saoPaulo))
        val hora = ZonedDateTime.of(2026, 11, 24, 17, 20, 0, 0, saoPaulo).toInstant().toEpochMilli()
        assertEquals("24/11/2026 às 17:20", dataHoraBr(hora, saoPaulo))
    }

    // --- Linhas ---------------------------------------------------------------------------------

    @Test
    fun linhasDoLogisticoNaOrdemDaApiComPlacaFormatada() {
        val linhas = LinhasRelatorio.porViagem(
            RelatorioLogisticoDto(
                linhas = listOf(
                    ViagemRelatorioDto(id = "b", data = "2026-11-05", rota = "C para D", veiculo = "BBB2222", motorista = "Bia"),
                    ViagemRelatorioDto(id = "abcdef1234", data = "2026-11-06", rota = " ", veiculo = null, motorista = null),
                )
            )
        )
        assertEquals(listOf("C para D", "Viagem abcdef12"), linhas.map { it.rota })
        assertEquals(listOf("BBB-2222", ""), linhas.map { it.veiculo })
        assertEquals(listOf("Bia", ""), linhas.map { it.motorista })
    }

    @Test
    fun rotuloDoGrupoComPlacaEGrupoSemVinculo() {
        assertEquals("BRA-2D20", LinhasRelatorio.rotuloGrupo(RelatorioGrupoDto(chave = "v", rotulo = "BRA2D20"), TipoRelatorio.VEICULO))
        assertEquals("Varginha - BH", LinhasRelatorio.rotuloGrupo(RelatorioGrupoDto(chave = "r", rotulo = "Varginha - BH"), TipoRelatorio.ROTA))
        assertEquals("(sem vínculo)", LinhasRelatorio.rotuloGrupo(RelatorioGrupoDto(), TipoRelatorio.MOTORISTA))
    }

    @Test
    fun quantidadeDeLinhasParaOProgressoEVazio() {
        val financeiro = RelatorioCompleto(
            financeiro = RelatorioFinanceiroDto(
                transacoes = List(3) { TransacaoRelatorioDto(id = "m$it") },
                resumoPorCategoria = List(2) { CategoriaRelatorioDto(categoriaId = "c$it") },
            )
        )
        assertEquals(5, LinhasRelatorio.quantidade(financeiro))   // 3 transações + 2 categorias no PDF
        assertFalse(LinhasRelatorio.vazio(financeiro))
        assertTrue(LinhasRelatorio.vazio(RelatorioCompleto(financeiro = RelatorioFinanceiroDto())))
        assertTrue(LinhasRelatorio.vazio(RelatorioCompleto(logistico = RelatorioLogisticoDto())))
        assertTrue(LinhasRelatorio.vazio(RelatorioCompleto()))
    }

    // --- Cache e pasta de relatórios ------------------------------------------------------------

    @Test
    fun relatorioGrandeDemaisNaoVaiParaOCache() {
        assertTrue(RegrasCache.cabeNoCache("x".repeat(RegrasCache.MAXIMO_JSON)))
        assertFalse(RegrasCache.cabeNoCache("x".repeat(RegrasCache.MAXIMO_JSON + 1)))
    }

    @Test
    fun faxinaApagaSoOQueTemMaisDeUmDia() {
        val pasta: File = Files.createTempDirectory("relatorios").toFile()
        val agora = 1_800_000_000_000L
        val recente = File(pasta, "fleetflow-financeiro-2026-11.pdf").apply { writeText("x"); setLastModified(agora - 60_000) }
        val antigo = File(pasta, "fleetflow-financeiro-2026-10.pdf").apply { writeText("x"); setLastModified(agora - ArquivosRelatorio.GUARDAR_MS - 1) }

        ArquivosRelatorio.limparAntigos(pasta, agora)

        assertTrue(recente.exists())   // pode estar sendo enviado pelo Gmail agora
        assertFalse(antigo.exists())
        pasta.deleteRecursively()
    }
}
