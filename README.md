# SimpleSMP Paper 1.2.0-1

Plugin de sobrevivência para Paper 26.1+, com autenticação, economia, clãs, ferramentas de staff e núcleo visual modular.

## Requisitos e compilação

- Java 25+
- Maven 3.9+
- Paper 26.1.2 ou superior (a matriz também verifica 26.2, 26.3 e 26.4.1 Beta).

Build limpo:

```bash
mvn --batch-mode clean verify
```

O JAR é gerado em `target/simplesmp-paper-1.2.0-1.jar`. O workflow do GitHub Actions compila contra quatro versões Paper e empacota um ZIP de distribuição usando Paper 26.3 estável.

## Recursos principais

- Registro e login com PBKDF2-HMAC-SHA256, bloqueio de tentativas e autenticação reforçada para staff.
- 2FA da equipe com códigos de recuperação de uso único.
- AutoLogin opcional por HMAC do endereço IP apresentado pelo Paper, com validade de 12 horas.
- HUD, TAB, login e scorebar com renderizadores separados.
- Temas automáticos e temas configuráveis por paleta em `visual.themes`.
- Fontes Unicode estilizadas sem resource pack, com preservação de cores legacy, acentos e caracteres sem equivalente.
- Partículas 3D nativas, de baixa frequência, sem entidades persistentes.
- Economia, ranks, kits, loja, venda e pagamentos.
- Clãs com convites, banco, oficiais, alianças, guerras, base e ranking.
- Eventos, spawn, warps, homes, TPA, chat moderado e ferramentas de staff.
- FastPing TCP assíncrono para diagnóstico do host (não altera a rota das conexões dos jogadores).
- Perfil de desempenho adaptativo e limpeza de estados temporários.
- Menus protegidos contra cliques/arrastes indevidos e transações da loja com verificação de espaço.

## Temas

Os temas incluídos no `config.yml` são `pumpkin`, `scarlet`, `royal`, `cyber` e `fantasy`, além dos temas internos clássicos.

Para adicionar um tema, edite `visual.themes`:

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

Use `/theme pumpkin` para ativar uma paleta configurada. Use `/theme auto` para devolver a seleção ao modo automático. As alterações de configuração entram em vigor após reiniciar o plugin/servidor, quando o snapshot imutável de `ConfigCache` é reconstruído.

## Fontes e resource packs

As famílias `pixel`, `elegant`, `techno`, `mono`, `bold`, `italic`, `bolditalic`, `double` e `smallcaps` são transformações Unicode feitas no Java. Não instalam uma fonte nova no cliente, não geram nem enviam ZIP e não exigem aceitação de pacote. Caracteres acentuados, emojis, símbolos e letras sem equivalente permanecem inalterados.

Uma fonte bitmap genuinamente nova no Minecraft exige um resource pack PNG/JSON compatível com a versão exata do cliente e aceito pelo jogador. Este build mantém o modo source-only como padrão e não inclui um resource pack bitmap funcional. Não configure `required: true` esperando que o plugin crie um pacote automaticamente.

## Recursos gráficos incluídos no JAR

As artes do repositório privado [SimpleSMP-Resources](https://github.com/TakiroTK/SimpleSMP-Resources) foram copiadas para `src/main/resources/simplesmp/assets/` e são empacotadas pelo Maven dentro do JAR:

- Logo, ícone e banner.
- Artes de tema Pumpkin, Scarlet, Cyber e Fantasy.
- Referências visuais de login, TAB e scoreboard.
- `ASSETS-README.md` com detalhes de integração.

Os arquivos SVG são identidade visual e documentação. O cliente Minecraft não renderiza SVG como textura de HUD/TAB; os renderizadores in-game usam componentes nativos do Paper e as paletas do tema. Para transformar essas artes em elementos visuais dentro do cliente, será necessário convertê-las em PNG e montar um resource pack específico para a versão Minecraft alvo.

## Configuração FastPing

Edite `plugins/SimpleSMP/config.yml`:

```yaml
network:
  fastping:
    enabled: true
    timeout-ms: 1000
    interval-seconds: 60
    targets:
      - "Lobby|127.0.0.1|25565"
performance:
  adaptive:
    enabled: true
  hud-refresh-ms: 2000
```

Cada destino usa `Nome|host|porta`. As sondagens são executadas fora da thread principal e medem a conectividade TCP do host do servidor. O plugin não redireciona conexões ativas; isso exige um proxy/balanceador como Velocity.

## Comandos úteis

- `/theme auto|<id>` — tema automático ou tema manual.
- `/font auto|<família>` — fonte automática ou transformação Unicode.
- `/themes` — seletor visual de temas.
- `/login`, `/register`, `/2fa` — autenticação.
- `/autologin status|on|off` — sessão lembrada opcional.
- `/fastping`, `/fastpingstatus` — diagnóstico TCP.
- `/resources` — TPS, memória, jogadores e perfil adaptativo.
- `/anticheat status`, `/seclog` — verificações e auditoria.
- `/vanish` — invisibilidade staff.

## Segurança e proxy

O AutoLogin compara o endereço IP recebido pelo Paper. Em redes com Velocity, configure modern forwarding e o segredo de encaminhamento corretamente no proxy e no Paper. Sem isso, o servidor pode receber somente o IP do proxy. O SimpleSMP não grava IP em texto puro.

Dados persistidos ficam em `plugins/SimpleSMP/data.yml`. Faça backup antes de atualizar. Configurações novas são carregadas no início do plugin.

## Estrutura dos recursos

```text
src/main/resources/
  config.yml
  plugin.yml
  simplesmp/
    ASSETS-README.md
    assets/
      logo.svg
      icon.svg
      banner.svg
      themes/
      ui/
```

## Licença

GPL-3.0-or-later.


## Resource pack bitmap obrigatório (Minecraft 26.1–26.4)

O build gera quatro pacotes independentes antes da compilação e os incorpora ao JAR:

| Cliente | Protocolo | Resource format | Arquivo interno |
|---|---:|---:|---|
| 26.1 / 26.1.2 | 775 | 84 | `pack-26.1.zip` |
| 26.2 | 776 | 88 | `pack-26.2.zip` |
| 26.3 | 777 | 97.1 | `pack-26.3.zip` |
| 26.4 / 26.4.1 | 778 / 779 | 104 | `pack-26.4.zip` |

A fonte bitmap é registrada como `simplesmp:ui`; o plugin deixa de substituir letras por alfabetos Unicode matemáticos, evitando espaçamento falso e perda de acentos. Os componentes visuais usam a fonte bitmap, com fallback do cliente.

### Hospedagem HTTPS obrigatória

O plugin extrai os quatro ZIPs em `plugins/SimpleSMP/resource-packs/` e os serve na porta interna configurada. O cliente Minecraft precisa alcançar uma URL HTTPS pública; o bind privado `127.0.0.1:8765` não é uma URL de download para os jogadores.

Configure um proxy reverso TLS (exemplo Caddy):

```caddy
packs.seudominio.com {
    reverse_proxy /simplesmp/resourcepack/* 127.0.0.1:8765
}
```

Em `config.yml`, configure `visual.fonts.server.public-base-url: "https://packs.seudominio.com"`. O plugin solicita o port correto pelo protocolo do cliente e envia o SHA-1 de cada ZIP. A opção `required: true` usa a confirmação normal do Minecraft e desconecta quem recusar ou falhar no download; não existe download silencioso/forçado sem confirmação.

**Não publique o servidor com URL vazia:** com pacote obrigatório, a conexão é recusada até que a URL HTTPS esteja configurada e acessível. Teste os quatro links externamente antes de abrir o servidor.
