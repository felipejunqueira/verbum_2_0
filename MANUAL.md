# MANUAL DO PROJETO: VERBUM 2.0 (O Norte)

Este é o único e definitivo documento de diretrizes para o desenvolvimento do Verbum 2.0. Tudo o que for construído neste projeto respeitará milimetricamente as leis abaixo.

## 1. Visão do Produto e Público-Alvo
- **Produto:** Aplicativo de aprendizado (inspirado na navegação do Duolingo, porém com funcionalidades inéditas e mecânicas próprias).
- **Público-Alvo:** Infanto-juvenil (10 a 16 anos). Toda a lógica, progressão e linguagem devem ser focadas em engajar exclusivamente esta faixa etária.

## 2. As Leis de Engenharia e Metodologia (Os Mandamentos)

1. **Eficiência de IA e Foco Absoluto (Isolamento de Contexto)**
   Devido às limitações de janela de contexto do modelo de IA, trabalharemos sempre de forma hyper-focada. **Nunca** faremos múltiplas coisas ao mesmo tempo. Cada alteração será isolada em um arquivo, aba ou funcionalidade específica. Textos curtos, eficientes e objetivos.
   
2. **Branch Única (Master - A Regra de Produção Direta)**
   Para evitar confusões com os links de preview da Vercel, todo o desenvolvimento ocorrerá em apenas uma branch (`master`). Alterações devem ser pensadas, testadas e garantidas localmente antes de qualquer commit, pois um push alterará o ambiente de produção instantaneamente.
3. **Garantia de Regressão Zero (A Regra de Ouro)**
   Cada commit deve manter o sistema funcionando. É proibido salvar código que quebre algo que já funcionava antes. O desenvolvimento é uma linha contínua de estabilidade. Não remova nada, não altere o que já funciona sem ordem explícita.

4. **Verificação e Teste Obrigatórios (Anti-Quebra)**
   Antes de considerar uma tarefa concluída ou realizar um commit, o código DEVE ser rigorosamente verificado quanto a erros de sintaxe (como caracteres escapados indevidamente). Qualquer quebra nas funcionalidades anteriores por falta de atenção aos detalhes resultará em violação grave deste documento.

5. **Estética Zero (A Regra do Preto e Branco)**
   Nenhuma cor, sombra, borda arredondada ou estilo visual será implementado na fase de estruturação. "Quadradinhos toscos" e telas puramente lógicas são o padrão ouro agora. A aparência é um problema futuro; hoje, apenas a funcionalidade importa.

5. **Exclusividade Mobile-First**
   O aplicativo é desenhado e arquitetado exclusivamente para celular. O desenvolvimento para computador está suspenso. Toda lógica pensada é pensada para uma tela mobile com uma barra de navegação inferior (Bottom Navigation Bar).

6. **Independência Tecnológica (Agnosticismo Pleno)**
   O projeto é soberano. Não haverá submissão a nenhuma plataforma, serviço, nuvem ou computador. Se amanhã decidirmos trocar de tecnologia de UI ou Banco de Dados, o coração da aplicação permanecerá intacto.

7. **Vanguarda Tecnológica (Zero Gambiarras)**
   Gambiarras, remendos e "jeitinhos" estão terminantemente proibidos. Utilizaremos sempre a solução técnica mais avançada, robusta e open source do mercado, não importando o nível de complexidade ou trabalho que isso exija. O foco é fazer direito na primeira vez.

8. **Teto de Modularização (Máximo de 300 Linhas)**
   Nenhum arquivo pode ultrapassar 300 linhas. O projeto deve ser ultra-modular, o que também auxilia diretamente na regra nº 1 (limite de contexto da IA).

9. **A Filosofia do Quebra-Cabeça (Modularidade e Descartabilidade Absoluta)**
   Todo o código deve ser tratado como peças de Lego. Cada aba, botão ou módulo deve ser construído em arquivos separados. O sistema não deve possuir dependências engessadas; qualquer arquivo deve poder ser deletado ou criado sem quebrar as outras partes do aplicativo. A complexidade de uma funcionalidade vive apenas dentro dela mesma.

## 3. O Mapa de Funcionalidades (Bottom Navigation)

*Aguardando as instruções finais e a foto/print do idealizador para detalhar o funcionamento exato das abas de navegação.*

## 4. Decisões sobre o Aplicativo

### Inteligência Artificial Local (Separação de Contextos)
A aplicação utilizará modelos locais, separados em duas frentes distintas para não sobrecarregar ou misturar as funções:

1. **Chat com IA (Aba de Navegação):**
   - Substitui a antiga aba de "Missões".
   - **Modelo Utilizado:** Llama (exclusivo).
   - **Função:** Conversacional.
   - **Restrição de Domínio:** O chat será treinado/refinado para responder **unicamente** sobre o conteúdo da Bíblia e sempre a partir da perspectiva teológica da **Igreja Adventista do Sétimo Dia**.
   - Não haverá uso do MiniLM nesta aba.

2. **Correção de Perguntas Discursivas (Aba Trilha):**
   - **Modelos Utilizados:** MiniLM e Llama (atuando em conjunto de forma híbrida, seguindo a lógica do BioBlocks).
   - **Função:** Analisar as respostas escritas do usuário, corrigir, dar uma nota e fornecer feedback estruturado no decorrer do estudo.
