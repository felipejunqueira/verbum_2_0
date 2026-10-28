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
├── css/                     # Folhas de estilo modularizadas (styles.css)
├── js/                      # Controladores modulares (app, quiz_engine, ai_chat, ai_evaluator)
├── views/                   # Telas desacopladas (trilha, chat, jogos, loja, perfil, etc.)
├── docs/                    # Especificações técnicas e requisitos de hardware
│   └── HARDWARE_REQUIREMENTS.md
├── modelos_duolingo/        # Referências visuais de navegação e gamificação
├── modelos_hub_jogos/       # Referências visuais da interface do hub de jogos
├── prints_ia_localoffline/  # Evidências e testes de IA local offline em dispositivos
├── legacy_verbum_1_0/       # Código histórico e transição da versão 1.0
├── index.html               # Ponto de entrada mobile da aplicação
├── MANUAL.md                # Diretrizes oficiais de engenharia (O Norte)
├── LICENSE                  # Licença MIT
└── .gitignore               # Regras de exclusão de arquivos temporários e de compilação
```

---

## 🚀 Como Executar

A arquitetura do Verbum 2.0 é estática, mobile-first e agnóstica:
1. Abra diretamente o arquivo `index.html` em qualquer navegador web moderno com suporte a ES Modules, ou
2. Utilize um servidor web local (por exemplo, `npx serve .` ou extensão Live Server).
3. Para testar o motor de IA local via Ollama, certifique-se de executar `ollama serve` com os modelos `llama3.2:1b` e `nomic-embed-text`. Em navegadores compatíveis com WebGPU, o fallback via WebLLM é ativado automaticamente.

---

## 👤 Autor

* **Felipe Junqueira Leite**  
  * GitHub: [@felipejunqueira](https://github.com/felipejunqueira)
