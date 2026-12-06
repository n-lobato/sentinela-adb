package io.github.nlobato.sentinela.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun CartaoVigia(
    ligada: Boolean,
    aoAlternar: (Boolean) -> Unit,
    silenciados: Int = 0,
    aoReativarAlertas: () -> Unit = {},
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Vigia em segundo plano", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    if (ligada) {
                        "Ligada. O app percebe mudanças mesmo fora da tela e mostra um aviso fixo na barra de notificações."
                    } else {
                        "Desligada. O app só percebe mudanças enquanto está aberto."
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
                if (silenciados > 0) {
                    Text(
                        "Alertas silenciados: $silenciados",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    TextButton(onClick = aoReativarAlertas) { Text("Reativar todos os alertas") }
                }
            }
            Switch(checked = ligada, onCheckedChange = aoAlternar)
        }
    }
}
