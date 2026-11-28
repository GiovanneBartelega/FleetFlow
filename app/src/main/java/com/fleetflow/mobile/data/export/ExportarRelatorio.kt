package com.fleetflow.mobile.data.export

import android.content.Context
import com.fleetflow.mobile.data.model.RelatorioCompleto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.BufferedWriter
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStreamWriter

// Gera o arquivo do relatório em segundo plano, na pasta que o FileProvider compartilha
// (cache/relatorios, declarada em res/xml/file_paths.xml).
//
// Especificação, Módulo 6: relatório grande (mais de 5.000 linhas) é exportado em segundo plano,
// com progresso. A geração roda fora da tela, num escopo do app: a pessoa pode sair da tela de
// relatórios e voltar; o estado (com o progresso) fica aqui. Se a tela estiver aberta quando o
// arquivo ficar pronto, o share sheet abre na hora; senão, a tela mostra o aviso "pronto" com o
// botão Compartilhar quando a pessoa voltar.
object ExportarRelatorio {

    enum class Formato(val extensao: String, val mime: String, val rotulo: String) {
        PDF("pdf", "application/pdf", "PDF"),
        CSV("csv", "text/csv", "CSV"),
    }

    sealed interface Estado {
        data object Parado : Estado
        data class Gerando(val formato: Formato, val feitas: Int, val total: Int) : Estado
        data class Pronto(
            val arquivo: File,
            val formato: Formato,
            val assunto: String,
            val compartilharJa: Boolean,   // a tela estava aberta quando terminou
        ) : Estado
        data class Falhou(val formato: Formato) : Estado
    }

    private val _estado = MutableStateFlow<Estado>(Estado.Parado)
    val estado: StateFlow<Estado> = _estado.asStateFlow()

    // A tela de relatórios está visível (em primeiro plano)? Atualizado pela própria tela.
    @Volatile var telaVisivel: Boolean = false

    private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val gerando: Boolean get() = _estado.value is Estado.Gerando

    // Começa a exportação. Uma por vez: com outra em andamento, não faz nada.
    fun iniciar(
        context: Context,
        formato: Formato,
        completo: RelatorioCompleto,
        filtros: FiltrosRelatorio,
        origem: OrigemDados,
    ) {
        if (gerando) return
        val app = context.applicationContext
        val total = LinhasRelatorio.quantidade(completo)
        _estado.value = Estado.Gerando(formato, 0, total)
        escopo.launch {
            _estado.value = try {
                val arquivo = gerar(app, formato, completo, filtros, origem) { feitas ->
                    // Atualiza a barra a cada 1% (ou a cada linha, nos relatórios pequenos).
                    val passo = maxOf(1, total / 100)
                    if (feitas % passo == 0 || feitas == total) _estado.value = Estado.Gerando(formato, feitas, total)
                }
                Estado.Pronto(arquivo, formato, "FleetFlow: ${filtros.titulo.lowercase()}", compartilharJa = telaVisivel)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Estado.Falhou(formato)
            } catch (e: OutOfMemoryError) {
                Estado.Falhou(formato)
            }
        }
    }

    // A tela já compartilhou (ou a pessoa dispensou o aviso): volta ao normal.
    fun concluir() {
        if (_estado.value !is Estado.Gerando) _estado.value = Estado.Parado
    }

    fun gerar(
        context: Context,
        formato: Formato,
        completo: RelatorioCompleto,
        filtros: FiltrosRelatorio,
        origem: OrigemDados,
        progresso: (Int) -> Unit = {},
    ): File {
        val pasta = CompartilharArquivo.pastaRelatorios(context)
        ArquivosRelatorio.limparAntigos(pasta, System.currentTimeMillis())
        val arquivo = File(pasta, nomeArquivo(filtros, formato.extensao))
        // Grava num temporário e troca no fim: um compartilhamento nunca pega arquivo pela metade.
        val temporario = File(pasta, arquivo.name + ".tmp")
        when (formato) {
            Formato.PDF -> RelatorioPdf.gerar(context, temporario, completo, filtros, origem, progresso)
            Formato.CSV -> FileOutputStream(temporario).use { saida ->
                saida.write(RelatorioCsv.BOM)
                BufferedWriter(OutputStreamWriter(saida, Charsets.UTF_8)).use { escritor ->
                    RelatorioCsv.escrever(completo, filtros.tipo, escritor, progresso = progresso)
                }
            }
        }
        if (arquivo.exists()) arquivo.delete()
        if (!temporario.renameTo(arquivo)) {
            temporario.copyTo(arquivo, overwrite = true)
            temporario.delete()
        }
        return arquivo
    }
}
