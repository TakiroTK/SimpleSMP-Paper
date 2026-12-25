# Cenários HTTPS para os resource packs do SimpleSMP

O cliente Minecraft precisa receber um ZIP público por HTTPS, com resposta HTTP 200,
Content-Type application/zip, bytes idênticos ao ZIP empacotado e SHA-1 correspondente.
O plugin mantém o servidor interno como origem e tenta os endpoints HTTPS listados em
`visual.fonts.server.https-mirrors`, em ordem, após uma falha de download.

## 1 — Reverse proxy HTTPS na hospedagem
Use quando a MCSh.gg fornecer domínio/porta pública ou proxy HTTPS. Configure
`public-base-url: "https://packs.seudominio.com"` e encaminhe
`/simplesmp/resourcepack/` para `http://127.0.0.1:8765/simplesmp/resourcepack/`.
Use somente hostname e porta exibidos no painel da hospedagem.

## 2 — Cloudflare Tunnel
Execute o cloudflared em um ambiente que alcance a porta interna do plugin.
Crie um hostname HTTPS, por exemplo `packs.seudominio.com`, encaminhando para
`http://127.0.0.1:8765`. Defina o hostname como `public-base-url`.
O túnel deve ficar ativo e entregar ZIPs sem login, captcha ou página intermediária.

## 3 — Cloudflare R2 / CDN estática
Publique os quatro ZIPs em bucket público ou domínio customizado HTTPS com estas rotas:
- `/simplesmp/resourcepack/26.1.zip`
- `/simplesmp/resourcepack/26.2.zip`
- `/simplesmp/resourcepack/26.3.zip`
- `/simplesmp/resourcepack/26.4.zip`
Configure o domínio como primário ou mirror. Os arquivos devem ser cópias byte-a-byte;
recompressão altera o SHA-1.

## 4 — CDN externa / armazenamento de objetos
Qualquer storage/CDN serve se fornecer URLs HTTPS diretas e públicas, sem autenticação,
captcha, expiração, HTML de download ou limite de tamanho incompatível. Preserve as rotas
acima e o conteúdo exato dos ZIPs.

## 5 — Endpoint HTTPS fornecido pela MCSh.gg
Se o painel oferecer proxy HTTPS, domínio de download ou alocação TCP com TLS, use
exatamente o hostname e a porta/proxy indicados. Uma porta TCP adicional sem TLS não
vira HTTPS automaticamente; nesse caso use Tunnel ou CDN.

## Exemplo: endpoint principal e dois fallbacks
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
```

## Validação obrigatória
Para cada versão, teste HEAD e GET e confirme:
- HTTP 200; sem redirecionamento para HTML, 403, 404 ou 429;
- Content-Type application/zip ou application/octet-stream;
- tamanho e SHA-1 iguais ao ZIP original;
- certificado TLS válido, sem autenticação/captcha;
- download concluído por um cliente em rede externa.

O retry só alterna endpoints após FAILED_DOWNLOAD. Ele não abre firewall, contorna CGNAT
nem cria/ativa túneis. O pacote permanece obrigatório; se todos os endpoints falharem,
o jogador recebe mensagem clara e é desconectado para não entrar sem a fonte bitmap.
