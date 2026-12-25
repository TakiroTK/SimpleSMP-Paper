# Matriz de hosts e integridade dos resource packs

## Hashes SHA-1 e SHA-256

- **SHA-1**: é o digest que o protocolo de resource pack do Minecraft/Paper utiliza no pedido do pacote. O plugin continua enviando esse hash no método `setResourcePack`.
- **SHA-256**: é calculado localmente para cada ZIP no startup e registrado no console. Pode ser fixado em `visual.fonts.server.expected-sha256`; se o arquivo mudar ou estiver corrompido, a inicialização do servidor de resource packs falha em vez de servir um pacote divergente.
- Os dois hashes são calculados sobre os bytes exatos do ZIP extraído do JAR. Não recomprima, edite nem reempacote o ZIP ao enviá-lo para um CDN/mirror.
- SHA-256 é uma verificação administrativa do plugin; não substitui o SHA-1 exigido pelo protocolo Minecraft.

Exemplo:
```yaml
visual:
  fonts:
    server:
      enabled: true
      bind-address: "0.0.0.0"
      port: 8765
      public-base-url: "https://packs.seudominio.com"
      https-mirrors:
        - "https://cdn.seudominio.com"
        - "https://backup.seudominio.com"
      expected-sha256:
        "26.1": ""
        "26.2": ""
        "26.3": ""
        "26.4": ""
```

Após iniciar, copie os SHA-256 exibidos no console para os campos correspondentes. Faça isso depois de validar que os ZIPs do build são os definitivos.

## Modelo comum de endpoint

Todos os hosts abaixo podem usar a mesma convenção de rotas, desde que ofereçam um endereço HTTPS público e download binário direto:
- `/simplesmp/resourcepack/26.1.zip`
- `/simplesmp/resourcepack/26.2.zip`
- `/simplesmp/resourcepack/26.3.zip`
- `/simplesmp/resourcepack/26.4.zip`

O hostname e a porta pública são fornecidos pelo painel/conta do usuário; não existe porta universal para esses provedores. A lista é uma matriz de adaptação, não uma afirmação de integração oficial ou de disponibilidade automática.

## 30 perfis de hospedagem

| # | Host / plataforma | Estratégia de configuração |
|---:|---|---|
| 1 | MCSh.gg | Proxy HTTPS/domínio de download do painel; caso ausente, Tunnel ou CDN |
| 2 | Pterodactyl | Alocação + proxy HTTPS do host; ou Tunnel no container |
| 3 | PufferPanel | Reverse proxy TLS do administrador |
| 4 | AMP (CubeCoders) | Proxy HTTPS / hostname atribuído |
| 5 | PebbleHost | Endereço HTTPS adicional do provedor ou CDN |
| 6 | Apex Hosting | URL de download externa ou proxy suportado |
| 7 | BisectHosting | URL HTTPS do host, se fornecida, ou CDN |
| 8 | Shockbyte | Proxy HTTPS do provedor ou Tunnel |
| 9 | Sparked Host | Domínio/porta de download do painel ou CDN |
| 10 | Bloom.host | Proxy reverso HTTPS ou CDN |
| 11 | EnviroMC | Endpoint HTTPS do host ou Tunnel |
| 12 | ScalaCube | URL HTTPS pública ou CDN |
| 13 | GGServers | Proxy/URL pública suportada pelo plano |
| 14 | Nodecraft | CDN/objeto estático ou proxy HTTPS |
| 15 | HostHavoc | Endpoint HTTPS do host ou CDN |
| 16 | WinterNode | Proxy TLS fornecido ou Tunnel |
| 17 | Foxomy | URL pública HTTPS ou CDN |
| 18 | Birdflop | Proxy HTTPS ou armazenamento externo |
| 19 | DedicatedMC | Reverse proxy HTTPS administrado |
| 20 | Hostinger VPS | Nginx/Caddy com TLS ou Cloudflare Tunnel |
| 21 | OVHcloud VPS | Nginx/Caddy, firewall e DNS |
| 22 | Hetzner Cloud | Caddy/Nginx com TLS e firewall |
| 23 | DigitalOcean | App/Spaces/CDN ou reverse proxy |
| 24 | Vultr | Caddy/Nginx com TLS e firewall |
| 25 | Linode / Akamai | Object Storage/CDN ou reverse proxy |
| 26 | AWS Lightsail | Reverse proxy TLS ou S3/CloudFront |
| 27 | Oracle Cloud | Reverse proxy TLS e regras de ingress |
| 28 | Microsoft Azure | Blob Storage/CDN ou proxy HTTPS |
| 29 | Google Cloud | Cloud Storage/CDN ou Load Balancer |
| 30 | Contabo / IONOS | Caddy/Nginx, DNS e firewall |

## Checklist de validação por host

1. O domínio resolve publicamente e o certificado TLS é válido.
2. O caminho responde HTTP 200 para GET e HEAD.
3. A resposta contém ZIP, não HTML de login, captcha ou página de download.
4. O tamanho dos arquivos é igual ao ZIP gerado pelo build.
5. O SHA-1 do ZIP publicado é idêntico ao registrado pelo plugin.
6. O SHA-256 do ZIP publicado é idêntico ao log do servidor.
7. O cliente Minecraft consegue baixar o arquivo em uma rede externa.
8. Se o primário falhar, cada mirror HTTPS é testado separadamente.

## Limites importantes

O plugin calcula e confere hashes localmente, mas não consegue provisionar DNS, certificado TLS, alocação de porta, firewall, CDN ou Cloudflare Tunnel no painel do provedor. Configure apenas endpoints reais que você controla. Os mirrors devem ser públicos e não podem exigir cookies, login, token temporário ou captcha.
