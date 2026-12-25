# SimpleSMP Paper 1.0.5 — Temas Automáticos & AntiCheat

Port Java do SimpleSMP para Paper 26.1+, substituindo a integração PumpkinMC/WASM por Bukkit/Paper APIs.

## Compilar

Requer Java 25 ou superior e Maven. O plugin gera bytecode Java 25 e declara `api-version: 26.1`. O workflow compila contra Paper 26.1.2, 26.2, 26.3 e 26.4.1:

```sh
mvn verify
```

O JAR fica em `target/simplesmp-paper-1.0.5.jar`. Use-o em `plugins/` de um servidor Paper. Paper 26.4.1 ainda está no canal beta; a compatibilidade nessa versão é preliminar.

## Recursos

- Registro/login com PBKDF2-HMAC-SHA256, 2FA para equipe, códigos de recuperação de uso único e bloqueio por tentativas.
- AutoLogin opt-in; ativação com confirmação de senha, HMAC do IP, validade de 12 horas e revogação por `/autologin off` ou `/logout`. Equipe sempre exige senha e 2FA.
- Vanish com invisibilidade II sem partículas, ocultação dos jogadores e remoção do nome da lista TAB.
- Dez temas e seis fontes; no modo automático, o tema acompanha clima, dimensão e ciclo dia/noite do mundo principal, e a fonte acompanha a paleta. Não é necessário trocar tema manualmente.
- O modo manual continua disponível para administradores; `/theme auto` e `/font auto` restauram a seleção dinâmica.
- AntiCheat interno conservador com detecção de velocidade anormal e voo/hover sustentado, alertas para equipe e registro em `/seclog`. Operadores têm bypass somente dessas verificações de movimento.
- O AntiCheat interno não é baseado em pacotes e não substitui uma solução especializada contra cheats avançados; ele evita punições automáticas e gera alertas para revisão da equipe.
- Economia em Rubis, mineração/plantio, ranks, kits, loja, venda, pagamentos e menus.
- Clãs com convites temporários, banco, oficiais, relações, base e ranking.
- Eventos temporizados, spawn/warp/home, TPA, HUD, chat moderado, ferramentas staff e auditoria.
- Menus protegidos contra cliques/arrastes fora do inventário ativo e transações de loja com verificação de espaço.

Dados persistidos ficam em `plugins/SimpleSMP/data.yml`. Senhas/PINs são hashes PBKDF2; o IP do AutoLogin é armazenado apenas como HMAC. Sessões automáticas antigas foram revogadas na migração para 1.0.4.

## Comandos

- `/theme auto`: ativa tema automático por clima, dimensão e horário.
- `/theme <tema>`: define um tema manual até retornar ao automático.
- `/themes`: abre o seletor visual; o slot do compasso restaura o modo automático.
- `/font auto`: faz a fonte acompanhar automaticamente o tema.
- `/font <clean|smallcaps|bold|runic|monospace|serif>`: define fonte manual.
- `/anticheat status`: exibe o estado das verificações (e `/seclog` mostra alertas).
- `/vanish`: alterna invisibilidade staff.
- `/autologin status`, `/autologin on <senha>`, `/autologin off`: controla sessão lembrada.

## Notas da versão 1.0.5

- Tema e fonte automáticos por clima, dimensão e ciclo dia/noite, com atualização periódica e atualização imediata do HUD/TAB.
- Modos automáticos e manuais para tema e fonte.
- Adiciona verificações conservadoras de velocidade e hover sustentado, com alertas/auditoria e bypass exclusivo para operadores.
- Mantém autenticação e 2FA obrigatórios para operadores; o bypass não libera comandos staff.

## Desenvolvimento

O workflow do GitHub Actions compila o plugin em cada push e em execução manual. O projeto é distribuído sob GPL-3.0-or-later.
