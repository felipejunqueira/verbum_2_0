# 📱 Verbum 2.0

Plataforma interativa de aprendizagem mobile-first inspirada em mecânicas de gamificação e navegação intuitiva, com foco em engajamento infanto-juvenil, acessibilidade e modularidade extrema.

[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](./LICENSE)

---

## 🎯 Visão do Produto

O **Verbum 2.0** é desenhado exclusivamente para dispositivos móveis com barra de navegação inferior (*Bottom Navigation Bar*), arquitetura desacoplada em blocos e metodologia de regressão zero.

Para diretrizes detalhadas de arquitetura, leis de engenharia e regras de desenvolvimento, consulte os documentos:
* 📖 **[MANUAL DO PROJETO (O Norte)](./MANUAL.md)** — Regras de engenharia, arquitetura e fluxo de trabalho.
* ⚡ **[Requisitos de Hardware para IA Local (WebGPU)](./docs/HARDWARE_REQUIREMENTS.md)** — Limitações físicas e compatibilidade mobile para inferência local offline.
* 🏛️ **[Histórico e Legado (Verbum 1.0)](./legacy_verbum_1_0/README.md)** — Documentação de preservação e histórico da versão 1.0.

---

## 📂 Estrutura do Projeto

```text
verbum_2_0/
├── verbum-native/           # 📱 Aplicativo Nativo Android Compilado (Kotlin + Jetpack Compose)
│   ├── app/src/main/java/com/example/verbum/
│   │   ├── engine/          # 🧠 Motor IA Local: Matriz Híbrida BioBlocks (Avaliador + Micro-Feedback)
│   │   ├── data/            # 📜 Currículo Daniel & Apocalipse e Repositórios Reativos
│   │   ├── model/           # 🧱 Modelos de Domínio, Rubricas Teológicas e Progresso
│   │   ├── ui/              # 🎨 Interface Duolingo (Trilha Serpentina, Quiz 3D, Mentor IA, Loja, Perfil)
│   │   └── MainActivity.kt  # Ponto de entrada nativo Android
│   ├── build.gradle.kts     # Configuração Gradle e dependências AndroidX / Compose
│   └── gradlew              # Gradle Wrapper para build e testes
├── css/                     # [Legado Web] Folhas de estilo modularizadas
├── js/                      # [Legado Web] Controladores modulares (app, quiz_engine, ai_chat, ai_evaluator)
├── views/                   # [Legado Web] Telas desacopladas (trilha, chat, jogos, loja, perfil, etc.)
├── docs/                    # Especificações técnicas e requisitos de hardware
│   └── HARDWARE_REQUIREMENTS.md
├── modelos_duolingo/        # Referências visuais de navegação e gamificação
├── modelos_hub_jogos/       # Referências visuais da interface do hub de jogos
├── prints_ia_localoffline/  # Evidências e testes de IA local offline em dispositivos
├── legacy_verbum_1_0/       # Código histórico e transição da versão 1.0 (.NET 9)
├── index.html               # Ponto de entrada web da aplicação
├── MANUAL.md                # Diretrizes oficiais de engenharia (O Norte)
├── LICENSE                  # Licença MIT
└── .gitignore               # Regras de exclusão de arquivos temporários e de compilação
```

---

## 🚀 Como Executar

### 📱 1. Aplicativo Nativo Android (Kotlin + Jetpack Compose) — Recomendado
O Verbum agora possui aplicativo compilado nativo com motor de IA local offline (Matriz Híbrida do BioBlocks):

```bash
cd verbum-native

# Executar testes unitários da Matriz Híbrida e Currículo
./gradlew test

# Compilar o APK de desenvolvimento (Debug)
./gradlew assembleDebug

# O APK gerado estará disponível em:
# app/build/outputs/apk/debug/app-debug.apk
```

Para instalar e rodar diretamente no celular via cabo USB / Wi-Fi (`adb`):
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

---

### 🌐 2. Versão Web Clássica (Legado)
1. Abra diretamente o arquivo `index.html` em qualquer navegador web moderno com suporte a ES Modules, ou
2. Utilize um servidor web local (por exemplo, `npx serve .` ou extensão Live Server).
3. Para testar o motor de IA local via Ollama, certifique-se de executar `ollama serve` com os modelos `llama3.2:1b` e `nomic-embed-text`. Em navegadores compatíveis com WebGPU, o fallback via WebLLM é ativado automaticamente.

---

## 👤 Autor

* **Felipe Junqueira Leite**  
  * GitHub: [@felipejunqueira](https://github.com/felipejunqueira)
