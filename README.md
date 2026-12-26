# SimpleSMP Paper 1.2.0_CR — CR Beta Experimental

> **PRE-RELEASE / BETA ATIVA.** Canal paralelo de testes; não substitui a versão estável 1.2.0.

## Escopo reduzido — aproximadamente 5–10% das melhorias acumuladas

A CR Beta parte da base pública 1.2.0 e mantém os sistemas centrais existentes: autenticação, economia, clãs, ranks, AFK básico, vanish, HUD, loja, eventos e ferramentas administrativas.

### Novidades selecionadas
- **TotemLimiter reconstruído:** limite global e individual, inventário/off-hand/cursor, modo remover ou soltar, bypass de OP separado, permissão de bypass, verificação automática, efeitos e comandos administrativos.
- **Identidade visual CR Beta:** paleta Polar em ciano/teal com destaque dourado, assinatura CR BETA na HUD/TAB e autenticação.
- Correções de configuração, inicialização e encerramento do limitador.

Os pacotes de progressão avançada, bounty GUI, SkinManager, auditoria expandida, ponte universal de comandos, AutoChunkEngine e demais experimentos continuam fora desta versão reduzida.

## Comandos TotemLimiter
- `/tl status` — painel.
- `/tl 1` — define limite padrão.
- `/tl player <nick> <quantidade|clear>` — exceção individual.
- `/tl check [nick]` — inspeciona e aplica o limite.
- `/tl mode <remove|drop>` — tratamento do excesso.
- `/tl creative <on|off>` — bypass Criativo/Espectador.
- `/tl fx <on|off>` — efeitos.
- `/tl interval <2..200>` — intervalo em ticks.
- `/tl toggle` — liga/desliga.
- `/tl bypass <on|off|status>` — bypass exclusivo de OP.

Aliases: `/totemlimit`, `/totems`, `/tl`.

## Instalação
1. Faça backup de `plugins/SimpleSMP/` e do mundo.
2. Instale o JAR CR Beta primeiro em ambiente de testes.
3. Não misture configurações entre versões experimentais.
4. Reporte problemas antes de uma versão estável.

Requer Java 25+ e Paper 26.1.2+. O CI compila contra Paper 26.1.2, 26.2, 26.3 e 26.4.1 Beta. Não requer resource pack nem downloads de textura.
