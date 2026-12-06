package io.github.nlobato.sentinela.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.nlobato.sentinela.monitor.Classificacao
import io.github.nlobato.sentinela.monitor.EstadoDispositivo
import io.github.nlobato.sentinela.monitor.PropostaInicial
import io.github.nlobato.sentinela.monitor.Leitura
import io.github.nlobato.sentinela.monitor.Relatorio
import io.github.nlobato.sentinela.monitor.ServicoAcessibilidade

@Composable
fun TelaProvaDeConceito(
    estado: EstadoDispositivo,
    registro: List<String>,
    falhasObservador: List<String>,
    preenchimento: PaddingValues,
    aoAtualizar: () -> Unit,
    aoCopiarRelatorio: () -> Unit,
    aoAbrirDesenvolvedor: () -> Unit,
    aoAbrirAcessibilidade: () -> Unit,
    listaConfigurada: Boolean,
    proposta: PropostaInicial,
    classificacao: Classificacao,
    aoConcluirConfiguracao: (Set<String>) -> Unit,
    aoAceitar: (String) -> Unit,
    aoRemover: (String) -> Unit,
    aoRefazerConfiguracao: () -> Unit,
    vigiaLigada: Boolean,
    silenciados: Int,
    aoReativarAlertas: () -> Unit,
    aoAlternarVigia: (Boolean) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.padding(preenchimento),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Text("SentinelaADB", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    "Prova de conceito. Última leitura: ${Relatorio.hora(estado.momento)}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }

        item { CartaoVigia(vigiaLigada, aoAlternarVigia, silenciados, aoReativarAlertas) }

        item {
            if (listaConfigurada) {
                CartaoListaPermitida(classificacao, aoAceitar, aoRemover, aoRefazerConfiguracao)
            } else {
                CartaoConfiguracaoInicial(proposta, aoConcluirConfiguracao)
            }
        }

        item {
            Cartao("Configurações sensíveis") {
                LinhaLeitura("Opções do desenvolvedor", estado.opcoesDesenvolvedor)
                LinhaLeitura("Depuração USB", estado.depuracaoUsb)
                LinhaLeitura("Depuração sem fio", estado.depuracaoSemFio)
                LinhaLeitura("Acessibilidade (geral)", estado.acessibilidadeLigada)
            }
        }

        item { CartaoServicos("Serviços de Acessibilidade (Settings.Secure)", estado.servicosPorSettings) }
        item { CartaoServicos("Serviços de Acessibilidade (AccessibilityManager)", estado.servicosPorManager) }

        item {
            Cartao("Registro de mudanças") {
                if (falhasObservador.isNotEmpty()) {
                    falhasObservador.forEach {
                        Text("Não foi possível observar: $it", color = MaterialTheme.colorScheme.error)
                    }
                }
                if (registro.isEmpty()) {
                    Text("Nenhuma mudança desde que o app foi aberto.")
                } else {
                    registro.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = aoCopiarRelatorio, modifier = Modifier.fillMaxWidth()) {
                    Text("Copiar relatório")
                }
                OutlinedButton(onClick = aoAtualizar, modifier = Modifier.fillMaxWidth()) {
                    Text("Ler de novo")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = aoAbrirDesenvolvedor, modifier = Modifier.weight(1f)) {
                        Text("Abrir opções do desenvolvedor")
                    }
                    OutlinedButton(onClick = aoAbrirAcessibilidade, modifier = Modifier.weight(1f)) {
                        Text("Abrir Acessibilidade")
                    }
                }
            }
        }
    }
}

@Composable
private fun Cartao(titulo: String, conteudo: @Composable () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            conteudo()
        }
    }
}

@Composable
private fun LinhaLeitura(nome: String, leitura: Leitura<Boolean>) {
    val cor = when {
        leitura is Leitura.Falha -> MaterialTheme.colorScheme.error
        leitura is Leitura.Ok && leitura.valor -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.onSurface
    }
    Column {
        Text(nome, fontWeight = FontWeight.Medium)
        Text(Relatorio.descrever(leitura), color = cor, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun CartaoServicos(titulo: String, leitura: Leitura<List<ServicoAcessibilidade>>) {
    Cartao(titulo) {
        when (leitura) {
            is Leitura.Falha -> Text(
                "Não foi possível ler (${leitura.motivo})",
                color = MaterialTheme.colorScheme.error,
            )
            is Leitura.Ok ->
                if (leitura.valor.isEmpty()) {
                    Text("Nenhum serviço ativo.")
                } else {
                    leitura.valor.forEach { Text("• ${Relatorio.descrever(it)}", style = MaterialTheme.typography.bodySmall) }
                }
        }
    }
}
