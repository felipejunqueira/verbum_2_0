# Requisitos de Hardware para IA Local (WebGPU)

Este documento estabelece as diretrizes técnicas e limitações físicas descobertas durante a prototipação de inferência de LLMs (Large Language Models) utilizando a engine WebGPU em dispositivos móveis (Android e iOS).

Para diretrizes de arquitetura e metodologia do projeto, consulte o [MANUAL DO PROJETO (O Norte)](../MANUAL.md) e o [README](../README.md).

---

## 1. O Gargalo Técnico: `maxComputeWorkgroupStorageSize`
A capacidade de executar inteligência artificial local não depende exclusivamente de Memória RAM ou capacidade de armazenamento do dispositivo. O limitador arquitetural primário reside na capacidade da Unidade de Processamento Gráfico (GPU) de processar matrizes matemáticas simultâneas através de Compute Shaders.

Modelos de linguagem, quando compilados (por exemplo, via Apache TVM para uso no WebLLM), exigem frequentemente uma alocação de memória compartilhada em nível de grupo de trabalho (*workgroup*) de **32.768 bytes (32 KB)**.
Se a GPU do dispositivo hospedeiro reportar um limite máximo (`maxComputeWorkgroupStorageSize`) de apenas **16.384 bytes (16 KB)**, a inicialização da engine WebGPU será inviabilizada por segurança estrutural, resultando na impossibilidade técnica de rodar a inferência local na placa gráfica do celular.

## 2. Dispositivos Incompatíveis (Limite Físico ou Artificial de 16 KB)
Os aparelhos e arquiteturas listados abaixo estão **incapacitados** de rodar a IA 100% offline devido às limitações supracitadas. Nesses dispositivos, a aplicação fará o "failover" (fallback) com segurança, sem corromper o restante da aplicação.

*   **Ecossistema iOS Antigo:** iPhone 12 e inferiores (Processadores A14 Bionic e anteriores). Adicionalmente, o navegador Safari frequentemente restringe este limite a 16KB propositalmente em modo padrão para evitar *Fingerprinting* (rastreamento de identidade por hardware).
*   **Androids Intermediários/Básicos (Low e Mid-End):** Celulares embarcados com SOCs (System on Chip) Snapdragon séries 400, 600 e 700, que utilizam GPUs Adreno série 600 ou inferiores. Exemplo prático: Linhas populares como Galaxy A, Moto G (antigos) e versões antigas da linha Redmi Note.
*   **Androids Topos de Linha (Antigos):** Aparelhos lançados antes de 2021 (ex: Snapdragon 855/865), incluindo dispositivos premium da época como o Galaxy S10 ou S20.

## 3. Dispositivos Compatíveis (Limite de 32 KB ou superior)
Os seguintes aparelhos possuem hardware robusto o suficiente para comportar e processar a inferência matemática do LLM de forma totalmente nativa e offline:

*   **Androids Flagships (Topos de Linha - 2022+):** Aparelhos equipados com processadores Snapdragon 8 Gen 1, Gen 2 e Gen 3 (GPUs Adreno da série 700). Exemplo prático: Linhas Samsung Galaxy S22, S23, S24 e flagships da Xiaomi (13, 14).
*   **Androids Premium MediaTek:** Dispositivos com processadores MediaTek Dimensity da série 9000 e superiores.
*   **Ecossistema iOS Recente:** iPhones 13, 14, 15 e 16 (Processadores A15 Bionic ou superiores). **Nota Importante:** Atualmente, a execução exige a ativação explícita de flags de suporte a WebGPU nas configurações avançadas do Safari.
*   **Computadores Pessoais/Laptops:** A esmagadora maioria dos notebooks e desktops modernos (desde GPUs integradas Intel Iris/AMD Radeon RDNA até os chips Apple M1/M2/M3) comportam a engine sem gargalos via Chrome ou Edge atualizados.

---

## 4. Arquitetura de Resiliência da Aplicação
Baseando-se na **Filosofia de Design Orientada a Quebra-Cabeça (Alta Modularidade)** deste projeto, o sistema de Inteligência Artificial foi concebido como um "módulo desacoplado". 

A consequência de uma falha de compatibilidade de WebGPU em um dispositivo de 16KB é mitigada da seguinte maneira:
1. O fluxo de inicialização da IA captura a exceção (`try/catch`).
2. O subsistema de chat exibe um aviso localizado na interface gráfica ("Erro Crítico - WebGPU não suportada").
3. **Nenhum outro escopo da aplicação é afetado.** O usuário continua capaz de acessar a Trilha de Aprendizado, a Loja, o Perfil e as Configurações com fluidez, mantendo a estabilidade global do software, mesmo sem os recursos de IA.
