# Modelo de ameaças (rascunho 0.1)

## Ativos protegidos

- Controle da tela e das entradas do usuário.
- Credenciais bancárias, PINs e códigos digitados.
- Integridade das configurações de segurança do aparelho.

## Adversário

App malicioso instalado fora da Google Play (sideload), disfarçado de app legítimo, que segue esta linha do tempo:

| Fase | O que o malware faz | O SentinelaADB consegue perceber? |
|---|---|---|
| A. Instalação | app é instalado | Não é objetivo. Play Protect cobre parte disso. |
| B. Acessibilidade | vítima concede o serviço | **Sim.** A lista de serviços ativos muda. É o melhor momento para avisar. |
| C. Opções do desenvolvedor | malware toca 7 vezes no número da versão | **Sim**, se a leitura de `development_settings_enabled` funcionar. |
| D. Depuração sem fio | malware liga e lê o código de pareamento | **Talvez.** Depende de o Android permitir ler `adb_wifi_enabled` (PoC vai responder). |
| E. Shell pelo ADB | malware tem uid de shell | **Não de forma confiável.** O malware pode encerrar ou desativar o SentinelaADB e apagar notificações. |

Entre B e E podem passar segundos.

**Desligamento pela própria interface (achado em 6/12/2026):** a partir do Android 13, o painel "Apps ativos" tem um botão "Parar" para cada serviço em primeiro plano. Um malware com Acessibilidade (fase B) pode abrir esse painel e tocar em "Parar", sem precisar do shell. Defesa prevista no E1-09: tratar o interruptor dentro do app como a única forma "oficial" de desligar a vigia; qualquer outra interrupção gera aviso e religamento. Por isso a etapa 1 depende de aviso em tempo real (ContentObserver em serviço de primeiro plano), e não só de checagem periódica.

## Premissas

- O SentinelaADB foi instalado **antes** da infecção.
- O sistema operacional não está comprometido (sem root malicioso).
- O responsável configurou a lista permitida com o aparelho limpo.

## O que o SentinelaADB não faz

- Não impede a infecção.
- Não remove o malware.
- Não garante funcionar depois da fase E.

## Riscos criados pelo próprio app

| Risco | Mitigação |
|---|---|
| Vazar a lista de apps (pode revelar saúde, religião, finanças) | sem permissão de internet; nada sai do aparelho |
| Virar vetor de abuso | não pede Acessibilidade nem administrador do dispositivo |
| Alerta falso gerar pânico ou descrédito | lista permitida e textos calmos, com instrução do que fazer |
| Backup na nuvem expor o histórico | `allowBackup="false"` |
