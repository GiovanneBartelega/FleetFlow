package com.fleetflow.mobile

import com.fleetflow.mobile.data.export.RelatorioCsv
import com.fleetflow.mobile.data.export.TipoRelatorio
import com.fleetflow.mobile.data.model.CategoriaRelatorioDto
import com.fleetflow.mobile.data.model.RelatorioCompleto
import com.fleetflow.mobile.data.model.RelatorioFinanceiroDto
import com.fleetflow.mobile.data.model.RelatorioGrupoDto
import com.fleetflow.mobile.data.model.RelatorioLogisticoDto
import com.fleetflow.mobile.data.model.RelatorioResponseDto
import com.fleetflow.mobile.data.model.RelatorioTotaisDto
import com.fleetflow.mobile.data.model.TotaisFinanceiroDto
import com.fleetflow.mobile.data.model.TransacaoRelatorioDto
import com.fleetflow.mobile.data.model.ViagemRelatorioDto
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

// CSV da exportação (especificação, Módulo 6, e US14): uma linha por registro, sem formatação,
// UTF-8 com BOM, ";" e vírgula decimal, sem símbolo de moeda, datas em dd/MM/yyyy.
class RelatorioCsvTest {

    private val saoPaulo = ZoneId.of("America/Sao_Paulo")
    private val toquio = ZoneId.of("Asia/Tokyo")

    private fun linhas(csv: String) = csv.removeSuffix("\r\n").split("\r\n")

    // --- Financeiro (US14) ------------------------------------------------------------------

    private val financeiro = RelatorioCompleto(
        financeiro = RelatorioFinanceiroDto(
            totais = TotaisFinanceiroDto(transacoes = 3, receitas = 2500.0, despesas = 1280.5, resultado = 1219.5),
            transacoes = listOf(
                TransacaoRelatorioDto("m1", "2026-11-03", "Frete Campinas", "Frete", "Entrada", "Pix", 2500.0, "Pago"),
                TransacaoRelatorioDto("m2", "2026-11-04", "Diesel; posto \"Rodovia\"", "Combustível", "Saida", "Cartão", 780.0, "Pago"),
                TransacaoRelatorioDto("m3", "2026-11-30", "Pedágio", "Pedágio", "Saida", "Dinheiro", 500.5, "Pendente"),
            ),
            resumoPorCategoria = listOf(
                CategoriaRelatorioDto("c1", "Frete", "Entrada", 1, 2500.0),
                CategoriaRelatorioDto("c2", "Combustível", "Saida", 1, 780.0),
            ),
        )
    )

    @Test
    fun financeiroTemUmaLinhaPorTransacaoComDataDescricaoCategoriaValorEStatus() {
        val l = linhas(RelatorioCsv.gerar(financeiro, TipoRelatorio.FINANCEIRO, saoPaulo))
        assertEquals("Data;Descrição;Categoria;Tipo;Forma de pagamento;Status;Valor (R$)", l[0])
        assertEquals("03/11/2026;Frete Campinas;Frete;Entrada;Pix;Pago;2500,00", l[1])
        assertEquals("04/11/2026;\"Diesel; posto \"\"Rodovia\"\"\";Combustível;Saída;Cartão;Pago;780,00", l[2])
        assertEquals("30/11/2026;Pedágio;Pedágio;Saída;Dinheiro;Pendente;500,50", l[3])
        assertEquals(4, l.size)   // cabeçalho + 3 transações; o resumo e o total ficam no PDF
    }

    @Test
    fun dataDaTransacaoNaoMudaDeDiaEmOutroFuso() {
        // A data da transação é um dia (coluna DATE), não um instante: não passa por fuso.
        val l = linhas(RelatorioCsv.gerar(financeiro, TipoRelatorio.FINANCEIRO, toquio))
        assertTrue(l[1].startsWith("03/11/2026;"))
    }

    @Test
    fun progressoContaCadaLinhaDeDados() {
        val contagens = mutableListOf<Int>()
        RelatorioCsv.escrever(financeiro, TipoRelatorio.FINANCEIRO, StringBuilder(), saoPaulo) { contagens += it }
        assertEquals(listOf(1, 2, 3), contagens)
    }

    // --- Logístico ----------------------------------------------------------------------------

    @Test
    fun logisticoTemUmaLinhaPorViagemComLitrosEConsumo() {
        val completo = RelatorioCompleto(
            logistico = RelatorioLogisticoDto(
                linhas = listOf(
                    // 01:30 de 10/11 em UTC ainda é 09/11 em São Paulo. A API manda sem o "Z".
                    ViagemRelatorioDto(
                        "v1", "2026-11-10 01:30:00.000", "Varginha para Campinas", "ABC1D24", "Maria Silva",
                        320.0, 2500.0, 780.0, 1720.0, 2.4375, 40.0, 8.0,
                    ),
                    ViagemRelatorioDto("v2", "2026-11-12T15:00:00.000Z", "Varginha para BH", "XYZ9A87", "João", 0.0, 0.0, 200.0, -200.0, null, 0.0, null),
                )
            )
        )
        val l = linhas(RelatorioCsv.gerar(completo, TipoRelatorio.VIAGEM, saoPaulo))
        assertEquals(
            "Data;Rota;Veículo;Motorista;Km rodados;Receitas (R$);Despesas (R$);Resultado (R$);Custo por km (R$);Litros;Consumo médio (km/L)",
            l[0],
        )
        assertEquals("09/11/2026;Varginha para Campinas;ABC-1D24;Maria Silva;320;2500,00;780,00;1720,00;2,44;40,00;8,00", l[1])
        // Custo por km e consumo que a API não calcula (sem km ou sem litros) ficam vazios.
        assertEquals("12/11/2026;Varginha para BH;XYZ-9A87;João;0;0,00;200,00;-200,00;;0,00;", l[2])
        assertEquals(3, l.size)
    }

    // --- Rentabilidade (tela do Douglas) -------------------------------------------------------

    private val porVeiculo = RelatorioCompleto(
        rentabilidade = RelatorioResponseDto(
            grupos = listOf(
                RelatorioGrupoDto(
                    chave = "v1", rotulo = "BRA2D20", viagens = 3, receita = 1234567.891, despesa = 2500.0,
                    lucro = 1232067.89, margemPercentual = 99.8, kmRodados = 1520.0, custoPorKm = 1.6447,
                    litros = 410.5, consumoMedioKmL = 3.7028,
                ),
                RelatorioGrupoDto(chave = "v2", rotulo = "XYZ9A87", viagens = 1, despesa = 150.0, lucro = -150.0),
            ),
            totais = RelatorioTotaisDto(viagens = 4, receita = 1234567.891, despesa = 2650.0, lucro = 1231917.89),
        )
    )

    @Test
    fun rentabilidadeComCabecalhoNaPrimeiraLinhaESemTotal() {
        val l = linhas(RelatorioCsv.gerar(porVeiculo, TipoRelatorio.VEICULO, saoPaulo))
        assertEquals(
            "Veículo;Viagens;Receitas (R$);Despesas (R$);Resultado (R$);Margem (%);Km rodados;Custo por km (R$);Litros;Consumo médio (km/L)",
            l[0],
        )
        assertEquals(3, l.size)   // cabeçalho + 2 grupos, sem título, filtros nem TOTAL
        assertFalse(l.any { it.startsWith("TOTAL") || it.startsWith("Relatório") || it.startsWith("Período") })
    }

    @Test
    fun numerosComVirgulaSemMilharESemMoeda() {
        val l = linhas(RelatorioCsv.gerar(porVeiculo, TipoRelatorio.VEICULO, saoPaulo))
        assertEquals("BRA-2D20;3;1234567,89;2500,00;1232067,89;99,8;1520;1,64;410,50;3,70", l[1])
        // Valor que a API não calcula fica vazio; negativo leva o sinal.
        assertEquals("XYZ-9A87;1;0,00;150,00;-150,00;;0;;0,00;", l[2])
    }

    // --- Regras gerais ------------------------------------------------------------------------

    @Test
    fun aspasQuandoTemPontoEVirgulaOuQuebraDeLinha() {
        assertEquals("\"Rota; A\"", RelatorioCsv.escapar("Rota; A"))
        assertEquals("\"linha\nnova\"", RelatorioCsv.escapar("linha\nnova"))
        assertEquals("\"diz \"\"oi\"\"\"", RelatorioCsv.escapar("diz \"oi\""))
        assertEquals("simples", RelatorioCsv.escapar("simples"))
    }

    @Test
    fun textoQueComecaComoFormulaNaoViraFormulaNoExcel() {
        assertEquals("'=1+1", RelatorioCsv.escapar("=1+1"))
        assertEquals("'+55 35", RelatorioCsv.escapar("+55 35"))
        assertEquals("'@soma", RelatorioCsv.escapar("@soma"))
        assertEquals("-150,00", RelatorioCsv.escapar("-150,00"))   // número negativo continua número
    }

    @Test
    fun arquivoEmUtf8ComBomELinhasCrlf() {
        val csv = RelatorioCsv.gerar(financeiro, TipoRelatorio.FINANCEIRO, saoPaulo)
        val bytes = RelatorioCsv.bytes(csv)
        assertArrayEquals(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()), bytes.copyOfRange(0, 3))
        assertEquals(csv, String(bytes.copyOfRange(3, bytes.size), Charsets.UTF_8))
        assertTrue(csv.endsWith("\r\n"))
        assertFalse(csv.replace("\r\n", "").contains("\n"))
    }

    @Test
    fun semRegistrosFicaSoOCabecalho() {
        val financeiroVazio = RelatorioCsv.gerar(RelatorioCompleto(financeiro = RelatorioFinanceiroDto()), TipoRelatorio.FINANCEIRO, saoPaulo)
        assertEquals(listOf("Data;Descrição;Categoria;Tipo;Forma de pagamento;Status;Valor (R$)"), linhas(financeiroVazio))
        val rotaVazia = RelatorioCsv.gerar(RelatorioCompleto(rentabilidade = RelatorioResponseDto()), TipoRelatorio.ROTA, saoPaulo)
        assertEquals(1, linhas(rotaVazia).size)
        assertTrue(rotaVazia.startsWith("Rota;Viagens;"))
    }
}
