# Progresso

Registro curto de cada sessão de trabalho. A mais recente fica no topo.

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
