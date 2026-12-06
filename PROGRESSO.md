# Progresso

Registro curto de cada sessão de trabalho. A mais recente fica no topo.

## 2026-12-06: E1-06 aprovado no aparelho real (v0.5.0-dev, PR #4)

- Hipótese do congelamento confirmada: com a vigia ligada e o app fora da tela por mais de 4 horas, as mudanças foram registradas no segundo em que aconteceram, sem "percebido ao voltar".
- Ao ativar a Depuração por Wi-Fi, o registro mostrou ligada, desligada e ligada em 2 segundos. Explicação provável: o Android desliga a opção enquanto pede "Permitir depuração nesta rede?". Uma janela de tempo (desenho original do E1-05) teria escondido essa sequência.
- Após reiniciar o celular, o aviso "SentinelaADB está vigiando" voltou sozinho.
- Achado de segurança: o painel "Apps ativos" do Android 13+ tem um botão "Parar". Um malware com Acessibilidade pode tocá-lo. Registrado no modelo de ameaças; tratar no E1-09.

## 2026-12-06: E1-05 aprovado no aparelho real (v0.4.0-dev, PR #3)

- Uma linha por ação, com o novo estado e o nome do serviço. Os pares repetidos sumiram.
- **Achado importante:** as três mudanças apareceram como "percebido ao voltar". Com o app em segundo plano, os avisos do sistema não foram processados na hora. Hipótese mais provável: o congelamento de apps em segundo plano (padrão desde o Android 14). Na prática, sem serviço em primeiro plano o app não vigia quando não está na tela.
- Critério adicional para o E1-06: com o serviço ativo, as mudanças devem ser registradas na hora, sem "percebido ao voltar".

## 2026-12-06: E1-04 aprovado no aparelho real (v0.3.0-dev, PR #2)

- Configuração inicial com o Menu de acessibilidade desligado; ao ligar, o app mostrou "NOVO: Menu de acessibilidade"; após o aceite, passou para os permitidos.
- Comportamento mantido: só os serviços ativos na configuração entram na linha de base; um serviço de sistema ligado depois aparece como novo e é aceito uma vez.
- Observação: o registro de mudanças vive só na memória da tela e some quando o Android recria a tela. Será resolvido pelo histórico persistente (E1-08).

## 2026-12-06: E1-03 aprovado (PR #1)

- Causa da lista vazia no emulador: o `UiAutomation` que o teste usa para o shell suprime, por padrão, os outros serviços de Acessibilidade. Com `FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES`, o serviço falso aparece no `AccessibilityManager` em 500 ms.
- O F04 agora exige o serviço nas duas vias e conjuntos iguais. Verde em Android 11, 12, 13, 14 e 15.
- Primeira mudança feita por Pull Request, com a matriz de emuladores rodando antes do merge.

## 2026-12-06: E1-01 e E1-02 aprovados no aparelho real (v0.2.0-dev)

- As duas vias mostram o mesmo componente, na forma completa, e o nome "Menu de acessibilidade".
- Avisos duplicados confirmados de novo: cada ação nas Configurações gerou avisos em pares. Reforça o E1-05.

## 2026-12-06: teste no aparelho real e fim da etapa 0

Aparelho: Motorola G7 Power, LineageOS 22.2 (Android 15, API 35). APK instalado pela página de releases.

- As quatro leituras funcionaram sem permissão especial. A Depuração por Wi-Fi apareceu como LIGADA, o que o emulador não conseguia mostrar.
- O observador em tempo real registrou todas as mudanças feitas nas Configurações, no mesmo segundo.
- O AccessibilityManager listou o Menu de acessibilidade. A lista vazia nos emuladores era limitação do teste, não do Android.
- Achados que entram na etapa 1:
  1. `Settings.Secure` grava o componente com o nome completo da classe; o `AccessibilityManager` usa a forma curta (`pacote/.Classe`). Comparar texto puro geraria alerta falso. O teste F04 tem o mesmo defeito.
  2. O nome exibido é o do pacote (`com.android.systemui...`), não o nome que o usuário vê nas Configurações.
  3. Uma única ação gera avisos repetidos (dois para a Acessibilidade, pares para a depuração). É preciso agrupar e alertar só quando o estado muda.

**Conclusão da etapa 0:** a ideia se sustenta tecnicamente no Android 11 a 15. O limite continua o do modelo de ameaças: depois que o malware obtém shell pelo ADB, ele pode neutralizar o app.

Observação de produto: a tela "Permitir que ... tenha controle total do seu dispositivo?" é a que os malwares tentam fazer a vítima aceitar. Boa candidata para o modo responsável (etapa 2).

## 2026-12-05: correções do review do Copilot

- Acessibilidade (geral) ausente passa a ser lida como "desligada".
- Cópia do relatório trata falha e não duplica o aviso do sistema no Android 13+.
- F05 passa a exigir o aviso da depuração sem fio.
- Testes em emuladores também rodam em Pull Requests; ações do Actions atualizadas.
- Adiados: chave de release nos Secrets (antes da etapa 1) e exigência sobre o AccessibilityManager (falta entender por que volta vazio).

## 2026-12-05: resultados dos emuladores (Android 11, 12, 13, 14 e 15)

Resultado idêntico nas cinco versões:

- **Opções do desenvolvedor e depuração USB:** o app lê corretamente. Em aparelho novo a chave das opções do desenvolvedor nem existe; o leitor passou a tratar isso como "desligada".
- **Depuração sem fio:** o Android **não bloqueou** a leitura da chave oculta `adb_wifi_enabled` em nenhuma versão. Porém o emulador desfaz o "ligado" na hora (sem Wi-Fi real), então só lemos o valor 0. Falta ver o valor 1 num celular de verdade.
- **Observador em tempo real:** recebeu os avisos das opções do desenvolvedor e da depuração sem fio (ligou e desligou), mesmo quando a mudança durou menos de meio segundo. É a melhor notícia da PoC: o desenho da etapa 1 com ContentObserver se sustenta.
- **Acessibilidade:** `Settings.Secure` mostrou o serviço falso na hora, com nome do app. `AccessibilityManager` devolveu lista vazia mesmo após 10 s. Hipótese: o sistema não chegou a ligar o serviço do APK de teste. Decisão provisória: usar `Settings.Secure` como fonte principal.

## 2026-12-05: sessão 1

- Escrita a especificação (`docs/ESPECIFICACAO.md`) e o rascunho do modelo de ameaças.
- Codificada a prova de conceito (F01 a F06) e o workflow de build (F07).
- **O código ainda não foi compilado.** O ambiente onde foi escrito não tinha Android SDK nem acesso à rede.

- Repositório público criado em n-lobato/sentinela-adb.
- Adicionados testes em emuladores (F08) e release com APK (F09).
- Aparelho real de teste: Motorola G7 Power com LineageOS 22.2 (Android 15).

### Próximos passos

1. Subir para o GitHub e conferir se o workflow fica verde (F07). Se falhar, corrigir os erros de compilação primeiro.
2. Instalar o APK num aparelho com Android 11 ou mais novo e seguir `docs/ROTEIRO-DE-TESTE.md`.
3. Colar o relatório gerado pelo app aqui na próxima sessão e atualizar o `features.json`.
4. Só então decidir o desenho da etapa 1.
