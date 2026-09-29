#!/bin/bash
echo "=== Inicializando Configuração Bubblewrap para TWA ==="
echo "Certifique-se de ter o bubblewrap cli instalado: npm i -g @GoogleChromeLabs/bubblewrap"

bubblewrap init --manifest="https://verbum.app/manifest.json" \
  --appMetaName="VERBUM — O Reino da Palavra" \
  --appMetaShortName="VERBUM" \
  --backgroundColor="#080C16" \
  --themeColor="#F59E0B" \
  --orientation="portrait" \
  --displayMode="fullscreen" \
  --packageId="br.com.verbum.reino"

echo "=== Construindo o Android App Bundle (.aab) ==="
bubblewrap build

echo "AAB gerado com sucesso! Envie para o Google Play Console."
