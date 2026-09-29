#!/bin/bash
echo "=== GERANDO KEYSTORE RSA DE PRODUÇÃO ==="
keytool -genkeypair -v -keystore release.keystore -alias verbum-alias -keyalg RSA -keysize 2048 -validity 10000

echo "=== IMPRESSÃO DIGITAL SHA-256 PARA O ASSETLINKS.JSON ==="
keytool -list -v -keystore release.keystore -alias verbum-alias | grep SHA256
echo "Copie a hash acima e cole em .well-known/assetlinks.json"
