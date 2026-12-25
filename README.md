# SimpleSMP Paper 1.0.4 — Personalização & Segurança

Port Java do plugin SimpleSMP para Paper 26.1+, substituindo a integração PumpkinMC/WASM por Bukkit/Paper APIs.

## Compilar

Requer Java 25 ou superior e Maven. O plugin gera bytecode Java 25 e declara `api-version: 26.1`. O workflow compila contra Paper 26.1.2, 26.2, 26.3 e 26.4.1:

```sh
mvn verify
```

O JAR fica em `target/simplesmp-paper-1.0.4.jar`. Use-o em `plugins/` de um servidor Paper. Paper 26.4.1 ainda está no canal beta; a compatibilidade nessa versão é preliminar.

## Recursos

- Registro/login com PBKDF2-HMAC-SHA256, PIN 2FA para equipe, códigos de recuperação de uso único e bloqueio por tentativas.
- AutoLogin desativado por padrão; ativação com confirmação de senha, HMAC do IP, validade de 12 horas e revogação por `/autologin off` ou `/logout`. A equipe sempre precisa de senha e 2FA.
- Vanish com invisibilidade II permanente sem partículas, ocultação dos jogadores e remoção do nome da lista TAB; efeito reaplicado automaticamente.
- Dez temas globais: Obsidiana, Carmesim, Ouro, Ametista, Cinza, Oceano, Floresta, Rosa, Meia-noite e Gelo.
- Fontes globais: clean, smallcaps, bold, runic, monospace e serif; aplicadas aos títulos e itens dos menus.
- Economia em Rubis, mineração/plantio, ranks, kits, loja, venda, pagamentos e menus.
- Clãs com convites temporários, banco, oficiais, relações, base e ranking.
- Eventos temporizados, spawn/warp/home, TPA, HUD, chat moderado, ferramentas staff e auditoria.
- Menus protegidos contra cliques/arrastes fora do inventário ativo e transações de loja com verificação de espaço.

Dados persistidos ficam em `plugins/SimpleSMP/data.yml`. Senhas/PINs são salvos como hashes PBKDF2; o IP do AutoLogin é armazenado apenas como HMAC. Na primeira inicialização desta versão, sessões antigas de AutoLogin são revogadas e o recurso fica desativado até o jogador ativá-lo novamente. Comandos que transportam senhas ou PINs passam por redação no evento de preprocess antes do redespacho interno.

## Comandos novos/alterados

- `/vanish`: alterna invisibilidade staff.
- `/themes`: abre o seletor visual de dez temas.
- `/theme <tema>`: define o tema global.
- `/font <clean|smallcaps|bold|runic|monospace|serif>`: define a fonte global.
- `/autologin status`, `/autologin on <senha>`, `/autologin off`: controla a sessão lembrada.

## Notas da versão 1.0.4

- Adiciona efeito de invisibilidade II sem partículas ao Vanish e reforça a ocultação da lista TAB.
- Expande o seletor para dez temas e seis fontes; aplica fonte a títulos e itens de menus.
- Torna AutoLogin opt-in, revoga sessões legadas na migração e impede bypass de senha/2FA para equipe.
- Aumenta a iteração PBKDF2 para novas senhas/PINs, mantendo verificação de hashes antigos.

## Desenvolvimento

O workflow do GitHub Actions compila o plugin em cada push e em execução manual. O projeto é distribuído sob GPL-3.0-or-later, conforme o plugin de origem.
