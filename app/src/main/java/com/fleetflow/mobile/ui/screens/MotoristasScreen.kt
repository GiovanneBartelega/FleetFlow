package com.fleetflow.mobile.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.fleetflow.mobile.data.model.CadastrarMotoristaDto
import com.fleetflow.mobile.data.repository.MotoristasRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.io.IOException
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun MotoristasScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var criando by remember { mutableStateOf(false) }
    var carregando by remember { mutableStateOf(false) }
    var erro by remember { mutableStateOf<String?>(null) }
    var mensagem by remember { mutableStateOf<String?>(null) }
    fun carregar() {
        scope.launch {
            carregando = true
            erro = null
            try { MotoristasRepository.carregar() }
            catch (e: CancellationException) { throw e }
            catch (e: IOException) { erro = "Sem conexão. Conecte-se para carregar os motoristas." }
            catch (e: Exception) { erro = e.message ?: "Não foi possível carregar motoristas." }
            finally { carregando = false }
        }
    }
    LaunchedEffect(Unit) { MotoristasRepository.init(context); carregar() }
    Scaffold(floatingActionButton = {
        FloatingActionButton(onClick = { criando = true }) { Icon(Icons.Filled.Add, "Cadastrar motorista") }
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            Text("Motoristas", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(vertical = 12.dp))
            Text("Cadastre o e-mail que o motorista usará para entrar com Google e selecione-o ao abrir uma viagem.")
            if (carregando) LinearProgressIndicator(Modifier.fillMaxWidth())
            erro?.let { Text(it, color = MaterialTheme.colorScheme.error); TextButton(onClick = { carregar() }) { Text("Tentar novamente") } }
            mensagem?.let { Text(it, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(vertical = 8.dp)) }
            if (!carregando && erro == null && MotoristasRepository.motoristas.isEmpty()) {
                Text("Nenhum motorista cadastrado. Toque em + para cadastrar.", modifier = Modifier.padding(top = 20.dp))
            }
            LazyColumn(contentPadding = PaddingValues(top = 12.dp, bottom = 88.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(MotoristasRepository.motoristas, key = { it.id }) { motorista ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp)) {
                            Text(motorista.nome, style = MaterialTheme.typography.titleMedium)
                            Text(motorista.email, style = MaterialTheme.typography.bodyMedium)
                            motorista.categoriaCnh?.let { Text("CNH: $it", style = MaterialTheme.typography.bodySmall) }
                            motorista.validadeCnh?.let { Text("Validade: $it", style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }
            }
        }
    }
    if (criando) FormularioMotorista(
        onCancelar = { criando = false },
        onSalvo = { criando = false; mensagem = "Motorista cadastrado. Ele já pode ser selecionado em Abrir viagem." },
    )
}

@Composable
private fun FormularioMotorista(onCancelar: () -> Unit, onSalvo: () -> Unit) {
    val scope = rememberCoroutineScope()
    var nome by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var cnh by remember { mutableStateOf("") }
    var validade by remember { mutableStateOf("") }
    var erro by remember { mutableStateOf<String?>(null) }
    var salvando by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!salvando) onCancelar() },
        title = { Text("Cadastrar motorista") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Informe o mesmo e-mail que o motorista usa para entrar com Google.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(nome, { nome = it.take(120) }, label = { Text("Nome") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(email, { email = it.take(254) }, label = { Text("E-mail Google") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(cnh, { cnh = it.uppercase().take(2) }, label = { Text("Categoria CNH (opcional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(validade, { validade = it.take(10) }, label = { Text("Validade CNH: DD/MM/AAAA (opcional)") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text), modifier = Modifier.fillMaxWidth())
                erro?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            Button(enabled = !salvando, onClick = {
                val data = if (validade.isBlank()) null else runCatching {
                    LocalDate.parse(validade.trim(), DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(java.time.format.ResolverStyle.STRICT)).toString()
                }.getOrNull()
                erro = when {
                    nome.trim().length < 2 -> "Informe o nome completo do motorista."
                    !android.util.Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> "Informe um e-mail válido."
                    validade.isNotBlank() && data == null -> "Informe uma data válida no formato DD/MM/AAAA."
                    else -> null
                }
                if (erro == null) {
                    salvando = true
                    scope.launch {
                        try {
                            MotoristasRepository.cadastrar(CadastrarMotoristaDto(nome.trim(), email.trim(), cnh.trim().ifBlank { null }, data))
                            onSalvo()
                        } catch (e: CancellationException) { throw e }
                        catch (e: IOException) { erro = "Sem conexão. Conecte-se para cadastrar o motorista." }
                        catch (e: Exception) { erro = e.message ?: "Não foi possível cadastrar o motorista." }
                        finally { salvando = false }
                    }
                }
            }) { Text(if (salvando) "Salvando..." else "Salvar") }
        },
        dismissButton = { TextButton(enabled = !salvando, onClick = onCancelar) { Text("Cancelar") } },
    )
}
