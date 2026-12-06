# SentinelaADB

Alerta precoce para Android quando um app ganha controle da tela pela Acessibilidade ou liga a depuração sem fio, técnica usada por malwares bancários recentes como TZRat, RatHat, RedHook e ToxicPanda.

> **Status: etapa 0 (prova de conceito) concluída.** Testada em emuladores Android 11 a 15 e num Android 15 real. Ainda não gera alertas em segundo plano; isso é a etapa 1 (`docs/PLANO-ETAPA-1.md`).

## O que a prova de conceito faz

- Mostra se as Opções do desenvolvedor, a Depuração USB e a Depuração sem fio estão ligadas.
- Lista os serviços de Acessibilidade ativos por duas vias do sistema, para comparar.
- Registra na hora cada mudança dessas configurações enquanto o app está aberto.
- Gera um relatório em texto para colar e analisar.

## Privacidade

- O app **não tem permissão de internet**. Nada do que ele lê pode sair do aparelho.
- Não pede Acessibilidade, administrador do dispositivo nem acesso à lista completa de apps.
- Backup automático desligado.

## Como obter o APK

**Direto no celular:** baixe o `.apk` na página de Releases e instale.

**Pelo GitHub Actions:** a cada envio para a branch `main`, o workflow "Build do APK" gera o arquivo `sentinela-adb-debug`. Baixe na aba Actions, descompacte e instale no celular.

**Pelo Android Studio:** abra a pasta do projeto, espere a sincronização do Gradle e rode no aparelho. Ou use `scripts/instalar.ps1` (Windows) ou `scripts/instalar.sh` (Linux/Mac) com o celular ligado por USB.

Requisitos: JDK 17 e Android SDK 35.

## Como testar

**Automático:** o workflow "Testes em emuladores" roda a prova de conceito em Android 11, 12, 13, 14 e 15. Ele simula o ataque: liga as opções por shell (como o malware faz depois de obter ADB) e ativa um serviço de Acessibilidade falso. O resumo de cada execução mostra o que o app conseguiu ler.

**Manual, num celular real:**

Siga `docs/ROTEIRO-DE-TESTE.md`. É preciso um aparelho com Android 11 ou mais novo para testar a depuração sem fio.

## Documentos

- `docs/ESPECIFICACAO.md`: problema, escopo, etapas e decisões.
- `docs/threat-model.md`: o que o app consegue e não consegue detectar.
- `features.json`: funcionalidades, critérios de aceite e status.
- `PROGRESSO.md`: registro das sessões de trabalho.
- `docs/PLANO-ETAPA-1.md`: plano do MVP de alerta.

## Referências

- [ESET: pesquisa sobre o TZRat](https://www.eset.com/blog/en/research/silent-takeover-new-android-malware-secretly-streams-screens/)
- [Help Net Security: TZRat liga o modo desenvolvedor para espionar telas](https://www.helpnetsecurity.com/?p=392692)
- [The Hacker News: RatHat abusa do ADB](https://thehackernews.com/2026/09/rathat-android-malware-abuses-adb-to.html)
- [Group-IB: RedHook e a depuração sem fio](https://group-ib.com/blog/redhook-android-rat-upgraded)

## Licença

MIT. Veja `LICENSE`.
