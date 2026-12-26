# SimpleSMP Paper 1.2.0-1

Implementação Paper do SimpleSMP com identidade visual, tipografia, autenticação e renderização próprias. Cada sistema possui apresentação nativa integrada ao universo SimpleSMP.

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
- AFK automático após 300 segundos sem atividade, com retorno ao detectar movimento/ação.
- Códigos de recuperação de uso único e AutoLogin opcional por HMAC do IP.
- Economia, ranks, kits, loja, venda, pagamentos e estatísticas.
- Clãs, convites, banco, oficiais, alianças, guerras e bases.
- Eventos, spawn, warps, homes, TPA, back e chat privado.
- Moderação, vanish, freeze, invsee, endersee e ferramentas administrativas.
- Comandos de utilidade e mundo: `/day`, `/night`, `/sun`, `/rain`, `/thunder`, `/fly`, `/speed`, `/ptime`, `/hat`, `/repair` e outros.
- FastPing TCP diagnóstico e monitoramento adaptativo de desempenho.
- Renderizadores independentes para login, TAB, HUD/actionbar e menus.
- Efeitos 3D nativos de baixa frequência, sem entidades persistentes.

## Identidade visual SimpleSMP

A identidade é construída diretamente no Paper, com paletas RGB originais, gradientes próprios, componentes de interface e tipografia Unicode. O mesmo sistema alimenta login, TAB, HUD, mensagens, menus, comandos, eventos e avisos de segurança.

### Temas RGB

- **Obsidian** — rubi profundo, escarlate vivo e ouro antigo.
- **Scarlet** — vermelho de guerra, vinho escuro e cobre luminoso.
- **Gold** — bronze real, ouro claro e sombras quentes.
- **Amethyst** — violeta mineral, lilás elétrico e prata rosada.
- **Ash** — cinza vulcânico, carmesim e bronze envelhecido.

O modo automático adapta a apresentação à dimensão, ao clima e ao ciclo do mundo. Temas personalizados podem ser declarados no arquivo de configuração.

### Tipografia Unicode

- `smallcaps` — títulos compactos.
- `serif` — serifada de destaque.
- `runic` — caracteres rúnicos.
- `clean` — leitura limpa.
- `bold`, `italic`, `double` e `mono` — famílias adicionais.

A fonte ativa também é aplicada ao Gate de autenticação, incluindo cabeçalho, instruções, actionbar e títulos. Não são instaladas fontes no cliente.

### Sistemas visuais próprios

- **SimpleSMP Gate** — tela de login com paleta ativa, tipografia selecionada e estado de autenticação.
- **Skin Atelier** — gerenciamento de aparências oficiais com identidade SimpleSMP.
- **SimpleSMP Frontier** — preparação de chunks com progresso retomável e controle adaptativo.
- **TAB, HUD e menus** — componentes integrados à paleta e aos estilos globais.

## Sem texturas ou resource packs

Esta versão não gera, inclui, hospeda, baixa nem solicita resource packs. Não há servidor HTTP de texturas, mirrors, hashes de pacotes, atlas bitmap, arquivos SVG de interface ou exigência de aceite do cliente. A tipografia é Unicode e toda a interface usa recursos nativos do Minecraft.

## Anti-cheat e proteção contra X-ray

- **Paper Anti-Xray nativo, engine-mode 2**: obfusca minérios no envio de chunks e é a proteção principal contra clientes X-ray.
- **XrayGuard**: analisa padrões de mineração por janela de tempo, proporção de minérios ocultos e minérios de alto valor; envia alertas à equipe e registra evidências.
- **Sem banimento automático**: mineração legítima, cavernas, farms e diferenças de geração podem produzir padrões atípicos. Os alertas exigem revisão humana.
- Configure o Paper usando o modelo em `docs/paper-world-defaults.yml`. O arquivo precisa ser mesclado em `config/paper-world-defaults.yml` no servidor e exige reinicialização completa. O plugin não consegue alterar com segurança a configuração interna do Paper em runtime.
- Consulte `/anticheat`, `/anticheat xray` ou `/anticheat xray <jogador>` (equipe autenticada).

## FastPing

Cada destino usa `Nome|host|porta`. As sondagens são executadas fora da thread principal e medem conectividade TCP do host. Isso é diagnóstico e não redireciona conexões de jogadores; roteamento real exige um proxy/balanceador como Velocity.

## Segurança e dados

- Senhas e PINs são armazenados como hashes PBKDF2-HMAC-SHA256 com salt individual.
- Contas OP e staff exigem senha e 2FA; não podem usar AutoLogin.
- PIN e código de recuperação possuem bloqueio por tentativas; códigos de recuperação são de uso único.
- A troca de senha revoga a sessão lembrada do AutoLogin.
- O AutoLogin compara HMAC do endereço IP recebido pelo Paper; o IP não é salvo em texto puro.
- Em redes com Velocity, configure modern forwarding e o segredo corretamente.

Dados persistidos ficam em `plugins/SimpleSMP/data.yml`. Faça backup antes de atualizar.

## Licença

GPL-3.0-or-later.
