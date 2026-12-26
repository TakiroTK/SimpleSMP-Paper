# SimpleSMP XrayGuard

## Proteção automática

O SimpleSMP integra duas camadas:

- **Paper Anti-Xray nativo:** mescla automaticamente a configuração recomendada em `config/paper-world-defaults.yml` e em arquivos `paper-world.yml` específicos que já existam para os mundos carregados. As demais chaves são preservadas e cada arquivo alterado recebe um backup `.simplesmp-backup`.
- **XrayGuard:** telemetria de mineração por jogador, com janela e limites configuráveis, alertas para equipe e consulta por `/anticheat xray` ou `/anticheat xray <jogador>`.

O Paper carrega as configurações de mundo antes dos plugins. Portanto, uma instalação ou atualização automática feita pelo SimpleSMP entra em vigor após o próximo reinício completo do servidor. O plugin não tenta reiniciar o servidor por conta própria.

## Padrão de detecção

Os valores padrão são conservadores: 64 blocos de rocha, 10 minérios, pelo menos 85% de minérios encontrados com cinco ou mais faces sólidas adjacentes, janela de 10 minutos e cooldown de 10 minutos. Alertas são indicadores para revisão humana: não há banimento ou kick automático.

## Configuração

Em `plugins/SimpleSMP/config.yml`:

```yaml
anticheat:
  xray:
    enabled: true
    minimum-stone-blocks: 64
    minimum-ores: 10
    concealed-ratio: 0.85
    alert-cooldown-seconds: 600
    window-seconds: 600
```

A configuração Paper segue a referência oficial: https://docs.papermc.io/paper/anti-xray/
