# SimpleSMP Paper 1.2.0 — Temas Automáticos & AntiCheat

Port Java do SimpleSMP para Paper 26.1+, substituindo a integração PumpkinMC/WASM por Bukkit/Paper APIs.

## Compilar

Requer Java 25 ou superior e Maven. O plugin gera bytecode Java 25 e declara `api-version: 26.1`. O workflow compila contra Paper 26.1.2, 26.2, 26.3 e 26.4.1:

```sh
mvn verify
```

O JAR fica em `target/simplesmp-paper-1.2.0.jar`. Use-o em `plugins/` de um servidor Paper. Paper 26.4.1 ainda está no canal beta; a compatibilidade nessa versão é preliminar.

## Recursos

- Gerenciador adaptativo: ajusta a frequência de atualização da HUD conforme TPS, memória JVM e população.
- Limpeza periódica de referências temporárias expiradas/desconectadas.
- `/resources`: diagnóstico de TPS, memória, jogadores e perfil dinâmico.
- `/fastping`: sondagem TCP assíncrona de destinos backend configurados, com indicação do menor tempo de conexão observado pelo host.
- FastPing é diagnóstico/recomendação: um plugin Paper não move a conexão TCP de um jogador para outro servidor. Redirecionamento real exige proxy/balanceador (por exemplo, Velocity).


- Tela de autenticação persistente: o jogador permanece conectado até autenticar, sem timeout automático; nome oculto da lista TAB enquanto não autenticado, tela/título e partículas temáticas 3D com atualização contínua.
- Bloqueio de todo dano recebido e ataques iniciados por jogadores não autenticados, além dos bloqueios de movimento, interação e chat.
- AutoLogin valida HMAC do endereço IP exato apresentado pelo Paper; validade permanece limitada a 12 horas e staff sempre exige senha + 2FA. Em redes com proxy, configure corretamente o encaminhamento de IP real (Velocity/Paper), nunca use o IP compartilhado do proxy.
- Monitoramento FastPing em segundo plano, 24 horas por dia, com intervalo configurável; `/fastpingstatus` exibe o destino com menor tempo de conexão. Isso mede TCP do host do servidor e não altera ping já estabelecido de clientes.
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



### AutoLogin atrás de proxy

O AutoLogin compara o endereço IP que o Paper recebe na conexão. Se usar Velocity, configure corretamente o modern forwarding (e o forwarding-secret) no proxy e habilite o modo de forwarding correspondente no Paper. Sem isso, o servidor pode enxergar apenas o IP do proxy, o que não identifica os jogadores individualmente. O SimpleSMP não armazena IP em texto puro.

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
- `/fastpingstatus`: consulta o monitoramento FastPing contínuo.
- `/fastping`: testa destinos TCP configurados (e recomenda o de menor latência observada pelo servidor).
- `/resources`: mostra TPS, uso de memória JVM, jogadores online e perfil adaptativo.
- `/ping`: mostra a latência de conexão do jogador.

## Configuração FastPing

Edite `plugins/SimpleSMP/config.yml`:

```yaml
network:
  fastping:
    enabled: true
    timeout-ms: 1000
    targets:
      - "Lobby|127.0.0.1|25565"
      - "Survival|10.0.0.12|25565"
performance:
  adaptive:
    enabled: true
  hud-refresh-ms: 2000
```

Cada destino usa `Nome|host|porta`. As sondagens executam fora da thread principal. Configure somente backends sob sua administração. Para rotear jogadores automaticamente, conecte os backends por proxy e use a telemetria para orientar a configuração do proxy.

## Notas da versão 1.2.0

- Frequência da HUD adaptada automaticamente conforme TPS e pressão de memória.
- Limpeza de estados temporários expirados e referências de jogadores desconectados.
- Diagnóstico de recursos via `/resources`.
- FastPing TCP assíncrono, sem bloquear a thread principal.
- Recomendação do backend com menor tempo de conexão observado pelo host; o roteamento efetivo permanece na camada de proxy.

## Desenvolvimento

O workflow do GitHub Actions compila o plugin em cada push e em execução manual. O projeto é distribuído sob GPL-3.0-or-later.


## SimpleSMP 1.2.0 — Núcleo visual unificado

- VisualEngine centraliza paletas, fontes, gradientes, símbolos e a apresentação do TAB e da barra inferior (ActionBar).
- Tema `custom` configurável em `config.yml` com `primary`, `accent`, `highlight`, `text` e `muted`. Ative com `/theme custom`.
- Fonte bitmap pixelada própria gerada em `plugins/SimpleSMP/SimpleSMP-ResourcePack.zip`, com seleção via `/font pixel`; estilos Unicode alternativos continuam disponíveis.
- Efeitos 3D são partículas nativas de baixo volume durante a autenticação; interfaces 2D usam componentes nativos do Minecraft (TAB, ActionBar e inventários).
- TAB, login, scorebar e efeitos 3D são módulos independentes; a fonte bitmap real depende de resource pack hospedado e aceito pelo cliente.
- Fontes e símbolos são decorativos; leitores de tela e clientes com fontes limitadas podem renderizar alguns caracteres de forma diferente.


## SimpleSMP 1.2.0-1 — ConfigCache

- `ConfigCache` cria um snapshot imutável das opções do `config.yml` na inicialização, na thread principal.
- FastPing, monitoramento assíncrono, comandos FastPing e perfil adaptativo consomem valores em cache, sem consultar Bukkit Configuration em loops de rede.
- O tema customizado também lê sua paleta do snapshot em memória.
- Os destinos FastPing são copiados para uma lista imutável e validados pelo monitor existente. O monitor mede conectividade TCP do host; não redireciona conexões dos jogadores nem reduz magicamente a latência do servidor.
- Alterações manuais em `config.yml` passam a valer após reiniciar o plugin/servidor nesta versão.


## Fontes bitmap personalizadas (1.2.0-1)

O plugin gera um resource pack real em `plugins/SimpleSMP/SimpleSMP-ResourcePack.zip`, com uma fonte bitmap pixelada no namespace `simplesmp:default`. Para o cliente renderizar essa fonte, hospede o ZIP em uma URL HTTPS pública e configure:

```yaml
visual:
  fonts:
    resource-pack-url: "https://seu-host/SimpleSMP-ResourcePack.zip"
    pack-format: 64
```

O servidor envia o pacote aos jogadores quando a URL está configurada. Sem hospedagem/URL, a fonte bitmap é gerada localmente, mas os clientes usam a fonte padrão. O valor `pack-format` precisa corresponder à versão do cliente. O estilo `/font pixel` usa a fonte bitmap; `/font smallcaps`, `bold`, `italic` e `monospace` permanecem como alternativas Unicode.


## Núcleo visual modular — fontes, temas e símbolos

Os renderizadores ficam separados por responsabilidade: `FontEngine`, `ThemeEngine`, `SymbolRegistry`, `TabRenderer`, `LoginRenderer`, `ScorebarRenderer` e `WorldEffectRenderer`.

### Famílias de fonte bitmap
Na primeira inicialização/entrada, o plugin gera `plugins/SimpleSMP/SimpleSMP-ResourcePack.zip` com quatro famílias bitmap independentes:
- `pixel`: monoespaçada em negrito, visual pixel.
- `elegant`: serifada.
- `techno`: sans-serif em negrito.
- `mono`: monoespaçada regular.

Use `/font pixel|elegant|techno|mono`. `/font smallcaps|bold|italic|runic` oferece alternativas Unicode. `/font auto` devolve o controle ao modo automático.

**Importante para testar as fontes no cliente:** o servidor gera o ZIP localmente, mas não consegue servir esse arquivo por uma URL pública sozinho. Hospede o ZIP em HTTPS e configure `visual.fonts.resource-pack-url`; o jogador também precisa aceitar o resource pack. Sem isso, a UI continua funcional, mas o Minecraft usa a fonte padrão do cliente.

### Temas e símbolos
`/theme custom` lê as cinco cores em `visual.custom`. Os temas predefinidos incluem Crimson, Obsidian, Gold, Amethyst, Ocean, Forest, Rose, Midnight, Ash e Ice. O catálogo semântico de símbolos cobre marca, segurança, economia, clãs, ranks, eventos, ferramentas, menus e estado de jogadores.


### Distribuição automática do resource pack (1.2.0-1)

O plugin agora pode servir o ZIP gerado por um endpoint HTTP interno e enviar o pacote aos jogadores com SHA-1 de integridade e prompt. Configure no `config.yml`:

```yaml
visual:
  fonts:
    resource-pack-url: ""
    required: false
    server:
      enabled: true
      bind-address: "127.0.0.1"
      port: 8765
      public-base-url: "https://packs.seudominio.com"
```

Aponte o domínio HTTPS/reverse proxy para a porta configurada no servidor (rota `/simplesmp/resourcepack.zip`). A URL pública deve ser acessível pelos clientes. O plugin não abre portas no firewall, não cria DNS nem emite certificados TLS; isso precisa estar configurado na hospedagem. Se já houver uma URL de CDN/host, use `resource-pack-url` e deixe `public-base-url` vazio. O resource pack é opcional por padrão; altere `required` para `true` apenas se quiser exigir a aceitação.


## Fontes sem resource pack — modo padrão

As fontes `pixel`, `elegant`, `techno`, `mono`, `bold`, `italic`, `bolditalic`, `double` e `smallcaps` são aplicadas por substituição Unicode diretamente no Java. Não exigem ZIP, hospedagem HTTPS, configuração de proxy ou aceitação de pacote pelo jogador. Caracteres acentuados, emojis e símbolos não cobertos permanecem inalterados para preservar a leitura. A aparência final depende dos glifos disponíveis na fonte instalada no cliente Minecraft. A geração e o envio de resource pack ficam desativados no modo source-only.


## Núcleo visual adaptável

O núcleo visual permite criar temas adicionais sem recompilar o plugin. Edite `visual.themes` em `config.yml` e crie uma chave por tema:

```yaml
visual:
  themes:
    pumpkin:
      primary: "&5"
      accent: "&d"
      highlight: "&c"
      text: "&f"
      muted: "&8"
```

Depois de reiniciar o plugin, aplique com `/theme pumpkin`. Os temas padrão continuam disponíveis; paletas novas são carregadas em um snapshot de configuração e não são consultadas repetidamente em loops de renderização.

O mecanismo de fontes converte alfabetos Unicode por code point, preservando pares substitutos, códigos de cor legacy e caracteres sem equivalente. A disponibilidade dos glifos depende da fonte instalada no cliente. Este modo não envia resource packs.


## Recursos visuais externos

Artes oficiais, logotipo, ícone, banner e previews de temas ficam no repositório privado [SimpleSMP-Resources](https://github.com/TakiroTK/SimpleSMP-Resources). Eles são recursos de branding/documentação em SVG. O plugin Paper não carrega SVG como textura de HUD/TAB diretamente; para exibição dentro do cliente, os recursos precisam ser convertidos para PNG e empacotados em um resource pack com metadados compatíveis com a versão exata do Minecraft. O modo Unicode sem pacote permanece como fallback.
