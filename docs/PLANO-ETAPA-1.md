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
| E1-04 | Lista permitida guardada no aparelho (Room). Na primeira abertura, o app registra os serviços que já existem como "linha de base" e pede confirmação | Ao ativar um serviço fora da lista, ele é marcado como novo; os da linha de base não | teste instrumentado com o serviço falso |
| E1-05 | Agrupar avisos próximos (janela de cerca de 2 segundos) e comparar com o último estado antes de alertar | Uma ação nas Configurações gera **um** registro, não dois ou quatro | teste instrumentado (ligar/desligar por shell) e aparelho real |
| E1-06 | Serviço em primeiro plano com o observador, notificação fixa discreta e reinício ao ligar o celular | Com o app fechado e a tela apagada por 30 minutos, ligar a Depuração por Wi-Fi ainda gera alerta | aparelho real |
| E1-07 | Notificação de alerta com atalho para a tela certa das Configurações | Tocar no alerta abre a Depuração por Wi-Fi ou a lista de Acessibilidade | aparelho real |
| E1-08 | Histórico local de eventos (Room), visível na tela principal | Os alertas das últimas 24 h aparecem com horário, mesmo depois de reiniciar o celular | aparelho real |
| E1-09 | Verificação periódica (WorkManager, 15 min) como rede de segurança, que relê o estado e religa o serviço se ele tiver morrido | Matar o processo pelo sistema e esperar: o serviço volta e uma mudança feita nesse intervalo aparece no histórico | aparelho real |
| E1-10 | Assinatura de release com chave guardada nos Secrets do GitHub | Uma versão nova instala **por cima** da anterior, sem desinstalar | aparelho real |

## Pontos técnicos a confirmar antes de codificar

- **Tipo do serviço em primeiro plano.** Desde o Android 14 o serviço precisa declarar um tipo. O candidato é `specialUse`, que na Google Play exige justificativa. Confirmar na documentação atual antes do E1-06.
- **Início ao ligar o celular.** O Android 15 proíbe iniciar alguns tipos de serviço a partir do `BOOT_COMPLETED`. Confirmar se `specialUse` está liberado.
- **Permissão de notificação.** Desde o Android 13 é preciso pedir `POST_NOTIFICATIONS` ao usuário.
- **Bateria.** Medir o consumo no G7 Power por 24 horas com o serviço ativo. O observador não faz consultas periódicas, então a expectativa é de impacto baixo, mas precisa ser medido.

## Decisões que dependem do Nícolas

1. **Linha de base:** aceitar automaticamente os serviços que já existem na primeira abertura, ou pedir que o usuário confirme um por um?
2. **Opções do desenvolvedor e depuração USB:** alertar sempre, ou só quando a Depuração por Wi-Fi for ligada? Quem usa Shizuku ou faz desenvolvimento receberia alertas toda hora.
3. **Chave de release (E1-10):** gerar a chave no seu computador e cadastrá-la nos Secrets do repositório. Eu explico o passo a passo, mas a chave não deve passar por mim.

## Testes de ponta a ponta da etapa

Ao final, repetir no G7 Power um roteiro que imite o ataque, com o app fechado: ativar um serviço de Acessibilidade novo, ligar as opções do desenvolvedor e ligar a Depuração por Wi-Fi. A etapa só termina se os três alertas chegarem, sem duplicatas, e ficarem no histórico.
