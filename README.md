# SimpleSMP Paper

Port Java do plugin SimpleSMP para Paper 1.21.4+, substituindo a integração PumpkinMC/WASM por Bukkit/Paper APIs.

## Compilar

Requer Java 26.3 ou superior no servidor e Maven para compilar. O workflow usa o JDK 27 mais recente disponível e gera bytecode Java 26 (`--release 26`):

```sh
mvn test
```

O JAR fica em `target/simplesmp-paper-1.0.0.jar`. Use-o em `plugins/` de um servidor Paper executado com Java 26.3 ou superior.

## Recursos portados

- Registro/login com PBKDF2, PIN 2FA para equipe, códigos de recuperação, auto-login por hash HMAC do IP e bloqueio durante autenticação.
- Economia em Rubis, recompensas por mineração/plantio, ranks, kits, loja, venda, pagamentos e menus.
- Clãs com convites temporários, banco, oficiais, relações, base e ranking.
- Eventos temporizados, pontos de spawn/warp/home, pedidos TPA e retorno.
- Chat com moderação, HUD/lista de jogadores, menus staff, comandos de moderação e auditoria.

Dados persistidos ficam em `plugins/SimpleSMP/data.yml`. Senhas/PINs são salvos como PBKDF2; o IP usado no auto-login é armazenado apenas como HMAC.

Os comandos de equipe exigem `simplesmp.staff` e autenticação por senha + PIN. Essa permissão é concedida a operadores por padrão.

## Desenvolvimento

O workflow do GitHub Actions compila o plugin em cada push e em execução manual. O projeto é distribuído sob GPL-3.0-or-later, conforme o plugin de origem.
