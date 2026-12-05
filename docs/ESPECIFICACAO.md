# SentinelaADB: especificação do produto

Versão do documento: 0.1 (dezembro de 2026)

## 1. Problema

Famílias de malware para Android como TZRat, RatHat, RedHook e ToxicPanda seguem um roteiro parecido:

1. Convencem a vítima a conceder o serviço de Acessibilidade (geralmente fingindo ser o Chrome, uma atualização do sistema ou um app de banco).
2. Usam a Acessibilidade para tocar na tela sozinhas: ligam as Opções do desenvolvedor, ativam a Depuração sem fio e leem o código de pareamento.
3. Pareiam o próprio aparelho com o ADB local e ganham acesso de shell. A partir daí conseguem transmitir a tela, tocar em qualquer lugar, religar a Acessibilidade e atrapalhar a desinstalação.

Usuários comuns, e idosos em especial, não percebem essas mudanças nas configurações.

## 2. Proposta

Um app Android leve, sem internet, que percebe essas mudanças e avisa de forma clara, com atalho para desfazer.

Posicionamento honesto: **alerta precoce e trilha de auditoria**, não antivírus. Depois que o malware obtém shell pelo ADB, ele consegue neutralizar o SentinelaADB. O valor está em avisar nas etapas 1 e 2, antes ou logo no início da etapa 3.

## 3. Público

- Principal: o familiar que instala e configura o app no celular de um parente (o "responsável").
- Secundário: o próprio dono do aparelho, que recebe o alerta.
- Terciário: pessoas técnicas que querem saber quando a depuração está ligada.

## 4. Fora do escopo (por enquanto)

- Servidor, conta, telemetria ou qualquer envio de dados.
- Permissão de Acessibilidade para o próprio app.
- Permissão `QUERY_ALL_PACKAGES`.
- Remoção automática de malware.
- Ler a lista de aparelhos pareados no ADB (o sistema não permite a apps comuns).

## 5. Etapas

Cada etapa só começa quando a anterior cumprir seus critérios de aceite no aparelho real.

### Etapa 0: prova de conceito (esta versão, 0.1.0-poc)

Objetivo: descobrir o que um app comum consegue ler em Android 11 a 15, sem permissões especiais.

Funcionalidades: ver `features.json`, itens `F01` a `F06`.

Pergunta que a etapa responde: as três leituras (opções do desenvolvedor, depuração sem fio e serviços de Acessibilidade) funcionam, e o aviso em tempo real (ContentObserver) dispara?

### Etapa 1: MVP de alerta

Só depois da etapa 0. Itens previstos: lista permitida, serviço em primeiro plano com ContentObserver, notificação, histórico local (Room) e verificação periódica (WorkManager) como rede de segurança.

### Etapa 2: modo responsável

Textos em linguagem simples, guia para o familiar, configuração protegida por PIN.

### Etapa 3: publicação

Assinatura de release, F-Droid e depois Google Play (com formulário de dados declarando "nenhum dado coletado").

## 6. Decisões técnicas da etapa 0

| Tema | Decisão | Motivo |
|---|---|---|
| Linguagem e UI | Kotlin + Jetpack Compose | padrão atual do Android |
| minSdk | 26 (Android 8) | cobre aparelhos antigos; depuração sem fio só aparece a partir do 11 |
| targetSdk | 35 (Android 15) | exigência atual da Google Play |
| Internet | nenhuma permissão `INTERNET` | prova verificável de que nada sai do aparelho |
| Visibilidade de pacotes | `<queries>` só para apps que declaram serviço de Acessibilidade | mostra o nome do app sem pedir `QUERY_ALL_PACKAGES` |
| Depuração sem fio | leitura da chave `adb_wifi_enabled` | não é constante pública; a PoC vai dizer se o Android deixa ler |

## 7. Riscos conhecidos

- A chave `adb_wifi_enabled` pode estar bloqueada para apps comuns a partir do Android 12.
- A lista do `AccessibilityManager` pode vir diferente da lista em `Settings.Secure`.
- Fabricantes (Xiaomi, Samsung, Motorola) matam processos em segundo plano. Afeta a etapa 1.
- Falsos positivos: Shizuku, gerenciadores de senha e apps de automação usam esses recursos legitimamente.
