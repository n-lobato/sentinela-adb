# Roteiro de teste da prova de conceito

Faça num aparelho real com **Android 11 ou mais novo**. Se possível, repita em dois aparelhos de fabricantes diferentes. O emulador do Android Studio serve para os passos 1, 2 e 4, mas a depuração sem fio pode não se comportar igual a um celular de verdade.

Antes de começar: anote a versão do Android em Configurações > Sobre o telefone.

## Passo 1: leitura inicial

1. Instale o APK e abra o SentinelaADB.
2. Confira se cada valor na tela bate com o que você vê em Configurações.

**Pronto quando:** todas as leituras batem, ou as que falharam mostram um motivo.

## Passo 2: Opções do desenvolvedor e depuração USB (F01, F02, F05)

1. Toque em "Abrir opções do desenvolvedor". Se não existir, ative tocando 7 vezes em "Número da versão".
2. Ligue e desligue a Depuração USB.
3. Volte ao SentinelaADB.

**Pronto quando:** os valores mudaram e o registro mostra uma linha para cada mudança.

## Passo 3: depuração sem fio (F03, F05)

1. Conecte o celular a uma rede Wi-Fi.
2. Em Opções do desenvolvedor, ligue "Depuração sem fio". Depois desligue.
3. Volte ao SentinelaADB.

**Pronto quando:** o valor acompanhou o interruptor **ou** a tela mostrou por que a leitura foi bloqueada. Anote qual dos dois aconteceu: essa é a principal resposta da PoC.

## Passo 4: Acessibilidade (F04, F05)

1. Toque em "Abrir Acessibilidade".
2. Ative um serviço inofensivo, como o "Menu de acessibilidade". Evite o TalkBack, que muda o jeito de usar a tela.
3. Volte ao SentinelaADB, confira as duas listas, depois desative o serviço e confira de novo.

**Pronto quando:** o serviço aparece nas duas listas, com o nome do app, e some ao desativar. Anote se as duas listas divergiram.

## Passo 5: relatório (F06)

1. Toque em "Copiar relatório".
2. Cole o texto na próxima conversa sobre o projeto.

**Pronto quando:** o texto tem versão do Android, fabricante, leituras e registro.

## Resultado da etapa 0

| Aparelho | Android | F01 | F02 | F03 | F04 | F05 | Observações |
|---|---|---|---|---|---|---|---|
| Motorola G7 Power (LineageOS 22.2) | 15 | ok | ok | ok (leu LIGADA) | ok (duas vias) | ok (avisos duplicados) | componente em formatos diferentes nas duas vias; rótulo mostra o pacote |
