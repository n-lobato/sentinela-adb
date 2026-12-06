package io.github.nlobato.sentinela.monitor

enum class Prioridade { ALTA, NORMAL }

/** Tela das Configurações aberta ao tocar no alerta. */
enum class Destino { DESENVOLVEDOR, ACESSIBILIDADE }

data class Alerta(
    /** Identifica o alerta; alertas com a mesma chave substituem o anterior. */
    val chave: String,
    val prioridade: Prioridade,
    val titulo: String,
    val texto: String,
    val destino: Destino,
    /** Tipo que o botão "Eu uso isso de propósito" silencia; null se o alerta não pode ser silenciado. */
    val silenciavel: TipoMudanca?,
)

/**
 * E1-07. Decisões de 06/12/2026 (docs/PLANO-ETAPA-1.md):
 * - Depuração por Wi-Fi ligada e serviço de Acessibilidade fora da lista: prioridade alta, sem silenciar.
 * - Opções do desenvolvedor e depuração USB ligadas: prioridade normal, silenciáveis.
 * Desligar algo não gera alerta. Serviço na lista permitida não gera alerta.
 */
object PoliticaDeAlertas {

    fun decidir(
        mudancas: List<Mudanca>,
        permitidos: Set<String>,
        silenciados: Set<TipoMudanca>,
    ): List<Alerta> = mudancas.mapNotNull { m ->
        when (m.tipo) {
            TipoMudanca.DEPURACAO_WIFI ->
                if (!m.ligado) null
                else Alerta(
                    chave = "wifi",
                    prioridade = Prioridade.ALTA,
                    titulo = "Depuração por Wi-Fi foi ligada",
                    texto = "Se não foi você, desligue agora. Golpes usam esta opção para controlar o celular à distância.",
                    destino = Destino.DESENVOLVEDOR,
                    silenciavel = null,
                )

            TipoMudanca.SERVICO_ATIVADO -> {
                val servico = m.servico ?: return@mapNotNull null
                if (permitidos.any { Componente.mesmoServico(it, servico.componente) }) {
                    null
                } else {
                    val nome = servico.rotulo ?: servico.pacote
                    Alerta(
                        chave = "servico:${Componente.normalizar(servico.componente) ?: servico.componente}",
                        prioridade = Prioridade.ALTA,
                        titulo = "Um app ganhou controle da tela",
                        texto = "\"$nome\" recebeu acesso de Acessibilidade e pode ver e tocar na tela. " +
                            "Se você não reconhece, desative agora.",
                        destino = Destino.ACESSIBILIDADE,
                        silenciavel = null,
                    )
                }
            }

            TipoMudanca.OPCOES_DESENVOLVEDOR ->
                if (!m.ligado || m.tipo in silenciados) null
                else Alerta(
                    chave = "dev",
                    prioridade = Prioridade.NORMAL,
                    titulo = "Opções do desenvolvedor foram ligadas",
                    texto = "Se não foi você, pode ser o começo de um golpe. Toque para conferir.",
                    destino = Destino.DESENVOLVEDOR,
                    silenciavel = TipoMudanca.OPCOES_DESENVOLVEDOR,
                )

            TipoMudanca.DEPURACAO_USB ->
                if (!m.ligado || m.tipo in silenciados) null
                else Alerta(
                    chave = "usb",
                    prioridade = Prioridade.NORMAL,
                    titulo = "Depuração USB foi ligada",
                    texto = "Se não foi você, desligue. Toque para conferir.",
                    destino = Destino.DESENVOLVEDOR,
                    silenciavel = TipoMudanca.DEPURACAO_USB,
                )

            // A mudança geral acompanha a do serviço, que já gera o alerta certo.
            TipoMudanca.ACESSIBILIDADE_GERAL, TipoMudanca.SERVICO_DESATIVADO -> null
        }
    }
}
