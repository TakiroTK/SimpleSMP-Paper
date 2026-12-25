# SimpleSMP Paper 1.0.3 — Carmesim Imperial

Port Java do plugin SimpleSMP para Paper 26.1+, substituindo a integração PumpkinMC/WASM por Bukkit/Paper APIs.

## Compilar

Requer Java 25 ou superior e Maven. O plugin gera bytecode Java 25 e declara `api-version: 26.1`. O workflow compila contra Paper 26.1.2, 26.2, 26.3 e 26.4.1:

```sh
mvn verify
```

O JAR fica em `target/simplesmp-paper-1.0.3.jar`. Use-o em `plugins/` de um servidor Paper. Paper 26.4.1 ainda está no canal beta; a compatibilidade nessa versão é preliminar, não uma certificação para um lançamento estável.

## Recursos portados

- Registro/login com PBKDF2, PIN 2FA para equipe, códigos de recuperação, auto-login por hash HMAC do IP e bloqueio durante autenticação.
- Economia em Rubis, recompensas por mineração/plantio, ranks, kits, loja, venda, pagamentos e menus.
- Clãs com convites temporários, banco, oficiais, relações, base e ranking.
- Identidade visual Carmesim Imperial para menus, painéis, títulos e interface do servidor.
- Menus protegidos contra cliques/arrastes fora do inventário ativo e transações de loja com verificação de espaço antes da entrega.
- Eventos temporizados, pontos de spawn/warp/home, pedidos TPA e retorno.
- Chat com moderação, HUD/lista de jogadores, menus staff, comandos de moderação e auditoria.

Dados persistidos ficam em `plugins/SimpleSMP/data.yml`. Senhas/PINs são salvos como PBKDF2; o IP usado no auto-login é armazenado apenas como HMAC.

Os comandos de equipe exigem `simplesmp.staff` e autenticação por senha + PIN. Essa permissão é concedida a operadores por padrão.

## Notas da versão 1.0.3

- Corrige o ciclo de vida dos inventários personalizados e o rastreamento do menu ativo.
- Corrige a entrega parcial sem cobrança na loja quando o inventário não tem espaço suficiente.
- Torna UUIDs inválidos na lista de operadores confiáveis não fatais ao carregamento.
- Exige autenticação reforçada para ferramentas da equipe e invalida códigos 2FA de recuperação após o uso.
- Valida ajustes administrativos de saldo e restringe `/sell` aos itens catalogados.
- Define Carmesim Imperial como tema inicial; temas já selecionados são preservados.

## Desenvolvimento

O workflow do GitHub Actions compila o plugin em cada push e em execução manual. O projeto é distribuído sob GPL-3.0-or-later, conforme o plugin de origem.
