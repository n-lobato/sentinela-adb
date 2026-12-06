package io.github.nlobato.sentinela.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.nlobato.sentinela.monitor.Classificacao
import io.github.nlobato.sentinela.monitor.PropostaInicial
import io.github.nlobato.sentinela.monitor.ServicoAcessibilidade

private fun nome(servico: ServicoAcessibilidade) = servico.rotulo ?: servico.pacote

/**
 * Primeira abertura. Serviços de sistema entram aceitos; os instalados pelo usuário
 * só entram se forem marcados um por um (desmarcados por padrão).
 */
@Composable
fun CartaoConfiguracaoInicial(
    proposta: PropostaInicial,
    aoConcluir: (aceitos: Set<String>) -> Unit,
) {
    val marcados = remember { mutableStateMapOf<String, Boolean>() }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Configuração inicial", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                "Diga quais apps podem ter acesso de Acessibilidade neste celular. " +
                    "Daqui em diante, qualquer app fora desta lista será destacado.",
            )

            Text("Do sistema (aceitos automaticamente)", fontWeight = FontWeight.Medium)
            if (proposta.aceitosAutomaticamente.isEmpty()) {
                Text("Nenhum.", style = MaterialTheme.typography.bodySmall)
            } else {
                proposta.aceitosAutomaticamente.forEach {
                    Text("• ${nome(it)}", style = MaterialTheme.typography.bodySmall)
                }
            }

            Text("Instalados por você ou de origem desconhecida", fontWeight = FontWeight.Medium)
            if (proposta.paraConfirmar.isEmpty()) {
                Text(
                    "Nenhum app instalado por você tem Acessibilidade. Ótimo.",
                    style = MaterialTheme.typography.bodySmall,
                )
            } else {
                Text(
                    "Marque só os que você reconhece e usa de propósito. " +
                        "Um app desconhecido com este acesso pode controlar o celular.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                proposta.paraConfirmar.forEach { servico ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = marcados[servico.componente] == true,
                            onCheckedChange = { marcados[servico.componente] = it },
                        )
                        Column {
                            Text(nome(servico))
                            Text(servico.componente, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val aceitos = proposta.aceitosAutomaticamente.map { it.componente } +
                        proposta.paraConfirmar.filter { marcados[it.componente] == true }.map { it.componente }
                    aoConcluir(aceitos.toSet())
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Concluir configuração")
            }
        }
    }
}

@Composable
fun CartaoListaPermitida(
    classificacao: Classificacao,
    aoAceitar: (componente: String) -> Unit,
    aoRemover: (componente: String) -> Unit,
    aoRefazer: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Lista permitida", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

            if (classificacao.novos.isNotEmpty()) {
                Text(
                    "Fora da lista: ${classificacao.novos.size}",
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Bold,
                )
                classificacao.novos.forEach { servico ->
                    Column {
                        Text("NOVO: ${nome(servico)}", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Medium)
                        Text(servico.componente, style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { aoAceitar(servico.componente) }) {
                                Text("Eu reconheço, aceitar")
                            }
                        }
                    }
                }
            } else {
                Text("Nenhum serviço ativo fora da lista.")
            }

            Text("Ativos e permitidos", fontWeight = FontWeight.Medium)
            if (classificacao.permitidos.isEmpty()) {
                Text("Nenhum.", style = MaterialTheme.typography.bodySmall)
            } else {
                classificacao.permitidos.forEach { servico ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("• ${nome(servico)}", modifier = Modifier.weight(1f))
                        TextButton(onClick = { aoRemover(servico.componente) }) { Text("Remover") }
                    }
                }
            }

            TextButton(onClick = aoRefazer) { Text("Refazer configuração inicial") }
        }
    }
}
