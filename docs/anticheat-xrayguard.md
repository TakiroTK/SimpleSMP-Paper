# SimpleSMP XrayGuard

A proteção principal é o Anti-Xray nativo do Paper com `engine-mode: 2`, configurado pelo administrador em `config/paper-world-defaults.yml`.

O listener XrayGuard acompanha blocos de pedra/minérios em janelas de dez minutos e alerta a equipe quando há uma proporção elevada de minérios encontrados ainda cercados por blocos sólidos. O comando `/anticheat xray` mostra os indicadores da sessão; `/anticheat xray <jogador>` consulta um jogador online.

A análise é heurística. Ela não aplica punições automáticas e não substitui a obfuscação nativa do Paper. Ajuste os limites em `plugins/SimpleSMP/config.yml` conforme o estilo de mineração e a geração do seu mundo.
