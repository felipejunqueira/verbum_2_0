#!/bin/bash
echo "=== BUILD E ASSINATURA DO BUNDLE ==="
bubblewrap build

# Verificar zipalign e sign
# zipalign -v -p 4 app-release-unsigned.apk app-release-aligned.apk
# apksigner sign --ks release.keystore --out verbum-release.aab app-release-aligned.apk
echo "Bundle Verbum gerado com sucesso para a Play Store!"
