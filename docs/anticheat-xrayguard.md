# SimpleSMP XrayGuard

## Proteção automática

O SimpleSMP integra duas camadas:

- **Paper Anti-Xray nativo:** o plugin mescla automaticamente uma configuração recomendada em `config/paper-world-defaults.yml`, preserva as demais chaves, cria um backup `paper-world-defaults.yml.simplesmp-backup` antes da primeira alteração e ativa `engine-mode: 2`.
- **XrayGuard:** telemetria de mineração por jogador, com janela e limites configuráveis, alertas para equipe e consulta por `/anticheat xray` ou `/anticheat xray <jogador>`.

O Paper carrega a configuração de mundo antes dos plugins. Por isso, quando o SimpleSMP instala ou atualiza os valores, eles entram em vigor após o próximo reinício completo do servidor. Configurações específicas em arquivos `paper-world.yml` de um mundo podem sobrescrever os valores padrão.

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
