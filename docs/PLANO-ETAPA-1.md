# Plano da etapa 1: MVP de alerta

Versão do documento: 0.1 (6 de dezembro de 2026). Base: resultados da etapa 0 em `PROGRESSO.md`.

## Objetivo

O app passa a vigiar sozinho, com o celular em uso normal, e avisa quando aparece um serviço de Acessibilidade fora da lista permitida ou quando as opções do desenvolvedor, a depuração USB ou a Depuração por Wi-Fi são ligadas.

## O que fica fora da etapa 1

Modo responsável e textos para idosos (etapa 2), publicação em loja (etapa 3), servidor ou qualquer envio de dados (nunca no MVP).

## Itens, em ordem de execução

Um item por vez. Cada um só começa quando o anterior cumprir o critério de aceite.

| Id | Item | Critério de aceite | Como verificar |
|---|---|---|---|
| E1-01 | Normalizar componentes de Acessibilidade (`ComponentName`), para que a forma curta e a completa sejam o mesmo serviço | O Menu de acessibilidade aparece como **um** serviço igual nas duas vias | teste unitário com as duas strings do relatório do G7 Power |
| E1-02 | Mostrar o nome do serviço como nas Configurações, não o nome do pacote | O relatório do G7 Power mostra "Menu de acessibilidade" | aparelho real |
| E1-03 | Corrigir o teste F04 com a normalização e investigar por que o serviço falso não aparece no `AccessibilityManager` do emulador | F04 passa a conferir as duas vias, ou documenta o motivo de não conseguir | matriz de emuladores verde |
| E1-04 | Lista permitida guardada no aparelho (preferências privadas do app; ver nota abaixo). Na primeira abertura, o app registra os serviços que já existem como "linha de base" e pede confirmação | Ao ativar um serviço fora da lista, ele é marcado como novo; os da linha de base não | teste instrumentado com o serviço falso |
| E1-05 | A cada aviso, reler o estado e registrar só o que mudou desde a última leitura (ver nota abaixo) | Uma ação nas Configurações gera **um** registro, não dois ou quatro | teste instrumentado (ligar/desligar por shell) e aparelho real |
| E1-06 | Serviço em primeiro plano com o observador, notificação fixa discreta e reinício ao ligar o celular | Com o app fechado e a tela apagada por 30 minutos, ligar a Depuração por Wi-Fi gera registro na hora, **sem** "percebido ao voltar"; depois de reiniciar o celular, a vigia volta sozinha | teste instrumentado e aparelho real |
| E1-07 | Notificação de alerta com atalho para a tela certa das Configurações | Tocar no alerta abre a Depuração por Wi-Fi ou a lista de Acessibilidade | aparelho real |
| E1-08 | Histórico local de eventos (Room), visível na tela principal | Os alertas das últimas 24 h aparecem com horário, mesmo depois de reiniciar o celular | aparelho real |
| E1-09 | Verificação periódica (WorkManager, 15 min) como rede de segurança, que relê o estado e religa o serviço se ele tiver morrido | Matar o processo pelo sistema e esperar: o serviço volta e uma mudança feita nesse intervalo aparece no histórico | aparelho real |
| E1-10 | Assinatura de release com chave guardada nos Secrets do GitHub | Uma versão nova instala **por cima** da anterior, sem desinstalar | aparelho real |

**Nota sobre o E1-04 (6/12/2026):** o plano previa o Room. Como a lista é só um conjunto pequeno de nomes, foram usadas as preferências privadas do Android, que ficam no aparelho e fora do backup. O Room entra no E1-08 (histórico), onde há consultas por data.

**Nota sobre o E1-05 (6/12/2026):** o plano previa agrupar avisos numa janela de cerca de 2 segundos. A ideia foi trocada porque abria uma brecha: um liga-desliga dentro da janela terminaria no mesmo estado e não seria registrado. Reler o estado a cada aviso e comparar com a última leitura elimina os duplicados sem perder mudanças rápidas.

## Pontos técnicos a confirmar antes de codificar

- **Tipo do serviço em primeiro plano (confirmado em 6/12/2026):** `specialUse`, com a permissão `FOREGROUND_SERVICE_SPECIAL_USE` e a explicação do uso na propriedade `android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE` do manifesto. A Google Play revisa essa explicação na publicação.
- **Início ao ligar o celular (confirmado em 6/12/2026):** o Android 15 impede o `BOOT_COMPLETED` de iniciar só seis tipos (`dataSync`, `camera`, `mediaPlayback`, `phoneCall`, `mediaProjection`, `microphone`). O `specialUse` não está entre eles.
- **Permissão de notificação.** Desde o Android 13 é preciso pedir `POST_NOTIFICATIONS` ao usuário.
- **Bateria.** Medir o consumo no G7 Power por 24 horas com o serviço ativo. O observador não faz consultas periódicas, então a expectativa é de impacto baixo, mas precisa ser medido.

## Decisões tomadas (6 de dezembro de 2026)

1. **Linha de base:** na primeira abertura, os serviços de Acessibilidade **de sistema** entram aceitos. Os **instalados pelo usuário** aparecem em destaque, com o nome das Configurações, e só entram na lista se a pessoa confirmar cada um. Motivo: o app pode ser instalado num celular que já está infectado.
2. **Níveis de alerta, tudo ligado por padrão:**
   - Depuração por Wi-Fi e serviço de Acessibilidade novo: prioridade alta, sem opção de silenciar.
   - Opções do desenvolvedor e depuração USB: prioridade normal, com o botão "Eu uso isso de propósito", que silencia só aquele item. As opções do desenvolvedor são ligadas antes da Depuração por Wi-Fi no ataque, por isso são o aviso mais precoce.
3. **Chave de release:** fica para o E1-10. O Nícolas gera no próprio computador, guarda no gerenciador de senhas com cópia fora do computador e cadastra nos Secrets do GitHub. A chave não passa pelo Claude.

## Testes de ponta a ponta da etapa

Ao final, repetir no G7 Power um roteiro que imite o ataque, com o app fechado: ativar um serviço de Acessibilidade novo, ligar as opções do desenvolvedor e ligar a Depuração por Wi-Fi. A etapa só termina se os três alertas chegarem, sem duplicatas, e ficarem no histórico.
