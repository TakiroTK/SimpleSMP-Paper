# SimpleSMP Paper 1.2.0-1

Port Paper do SimpleSMP, alinhado visualmente ao **SimpleSMP-PumpkinMC** e mantendo os sistemas nativos desta implementação.

## Requisitos e compilação

- Java 25+
- Maven 3.9+
- Paper 26.1.2 ou superior.
- CI verifica Paper 26.1.2, 26.2, 26.3 e 26.4.1 Beta.

```bash
mvn --batch-mode clean verify
```

O JAR é gerado em `target/simplesmp-paper-1.2.0-1.jar`.

## Sistemas preservados

- Registro, login, PBKDF2-HMAC-SHA256, bloqueio de tentativas e 2FA staff.
- Códigos de recuperação de uso único e AutoLogin opcional por HMAC do IP.
- Economia, ranks, kits, loja, venda, pagamentos e estatísticas.
- Clãs, convites, banco, oficiais, alianças, guerras e bases.
- Eventos, spawn, warps, homes, TPA, back e chat privado.
- Moderação, vanish, freeze, invsee, endersee e ferramentas administrativas.
- Comandos de utilidade e mundo: `/day`, `/night`, `/sun`, `/rain`, `/thunder`, `/fly`, `/speed`, `/ptime`, `/hat`, `/repair` e outros.
- FastPing TCP diagnóstico e monitoramento adaptativo de desempenho.
- Renderizadores independentes para login, TAB, HUD/actionbar e menus.
- Efeitos 3D nativos de baixa frequência, sem entidades persistentes.

## Identidade visual PumpkinMC

O Paper usa o mesmo conjunto visual do repositório PumpkinMC, implementado com componentes nativos do Minecraft/Paper:

### Temas RGB

- **Obsidian Royal** — escarlate, roxo arcano, ouro real e moldura escura.
- **Scarlet Eclipse** — escarlate intenso, vinho profundo e ouro luminoso.
- **Gilded Shadow** — ouro real, escarlate e sombra bronze.
- **Amethyst Blood** — ametista, rubi e ouro pálido.
- **Crimson Ash** — carmesim, violeta vulcânico e ouro quente.

Os gradientes usam as mesmas cores RGB e o mesmo movimento de destaque do PumpkinMC. O tema automático reage à dimensão, clima e ciclo dia/noite; também é possível selecionar um tema manualmente.

### Tipografia Unicode

As quatro famílias do PumpkinMC estão disponíveis sem arquivos externos:

- `smallcaps` — SmallCaps (padrão).
- `serif` — SerifBold.
- `runic` — Runic.
- `clean` — Clean.

Comandos: `/font auto`, `/font smallcaps`, `/font serif`, `/font runic` e `/font clean`. Os nomes antigos do Paper continuam aceitos como aliases compatíveis.

### Configuração

Edite `plugins/SimpleSMP/config.yml`:

```yaml
visual:
  custom:
    primary: "&4"
    accent: "&c"
    highlight: "&6"
    text: "&f"
    muted: "&8"
  themes: {}
  icons:
    enabled: true
```

Os cinco temas oficiais são internos. Paletas adicionais podem ser declaradas em `visual.themes`; use `/theme <id>` para selecioná-las ou `/theme auto` para voltar ao modo automático.

## Sem texturas ou resource packs

Esta versão não gera, inclui, hospeda, baixa nem solicita resource packs. Não há servidor HTTP de texturas, mirrors, hashes de pacotes, atlas bitmap, arquivos SVG de interface ou exigência de aceite do cliente. A tipografia é Unicode e toda a interface usa recursos nativos do Minecraft.

## FastPing

Cada destino usa `Nome|host|porta`. As sondagens são executadas fora da thread principal e medem conectividade TCP do host. Isso é diagnóstico e não redireciona conexões de jogadores; roteamento real exige um proxy/balanceador como Velocity.

## Segurança e dados

O AutoLogin compara o endereço IP recebido pelo Paper. Em redes com Velocity, configure modern forwarding e o segredo corretamente. O SimpleSMP não grava IP em texto puro.

Dados persistidos ficam em `plugins/SimpleSMP/data.yml`. Faça backup antes de atualizar.

## Licença

GPL-3.0-or-later.
