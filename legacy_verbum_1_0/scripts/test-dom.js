const fs = require('fs');
const path = require('path');
const { JSDOM } = require('jsdom');

async function runDomTests() {
  const htmlPath = path.resolve(__dirname, '../index.html');
  let html = fs.readFileSync(htmlPath, 'utf8');

  // Ajustar o script para ser lido localmente e não requerer um servidor
  const scriptPath = path.resolve(__dirname, '../js/dist/index.js');
  const scriptContent = fs.readFileSync(scriptPath, 'utf8');

  // Adicionar o script inline para evitar problemas de CORS no JSDOM
  html = html.replace(
    '<script type="module" src="js/dist/index.js"></script>',
    `<script>${scriptContent}</script>`
  );

  console.log('Iniciando JSDOM e renderizando a página...');
  
  const dom = new JSDOM(html, {
    url: "http://localhost",
    runScripts: "dangerously",
    resources: "usable"
  });

  const { window } = dom;
  const document = window.document;

  // Mock localStorage
  let store = {};
  window.localStorage = {
    getItem: (k) => store[k] || null,
    setItem: (k, v) => store[k] = String(v),
    removeItem: (k) => delete store[k],
    clear: () => store = {}
  };

  // Esperar os scripts iniciais rodarem
  await new Promise(resolve => setTimeout(resolve, 500));

  console.log('--- RELATÓRIO DE TESTES AUTOMATIZADOS DE UI ---');

  // TESTE 1: Verificar se a inicialização ocorreu sem crash
  const gameManager = window.game;
  if (gameManager) {
    console.log('✅ TESTE 1: GamificationManager inicializou corretamente sem crash!');
  } else {
    console.log('❌ TESTE 1: Falha! GamificationManager não foi anexado à window.');
  }

  // TESTE 2: Verificar a aba padrão (view-study deve estar ativa)
  const studyTab = document.getElementById('view-study');
  const gamesTab = document.getElementById('view-games');
  
  if (studyTab.classList.contains('active')) {
    console.log('✅ TESTE 2: Aba "Jornada da Sabedoria" (view-study) está ativa por padrão.');
  } else {
    console.log('❌ TESTE 2: Aba padrão não é view-study.');
  }
  
  if (!gamesTab.classList.contains('active') && gamesTab.style.display === 'none') {
    console.log('✅ TESTE 3: Tela mista de 9 jogos (view-games) está oculta por padrão.');
  } else {
    console.log('❌ TESTE 3: Tela de jogos não está oculta.');
  }

  // TESTE 4: Interação de navegação (clicar na Coleção)
  console.log('--> Simulando clique na aba "Coleção"...');
  const btnCollection = document.querySelector('button[data-tab="view-collection"]');
  if (btnCollection) {
    btnCollection.click();
    await new Promise(resolve => setTimeout(resolve, 100)); // Aguarda delegação
    const collectionTab = document.getElementById('view-collection');
    if (collectionTab.classList.contains('active')) {
      console.log('✅ TESTE 4: A aba Coleção ativou com sucesso ao clicar! (Delegação Global Funciona)');
    } else {
      console.log('❌ TESTE 4: Aba coleção não ativou.');
    }
  } else {
    console.log('❌ TESTE 4: Botão da aba Coleção não encontrado.');
  }

  // TESTE 5: Interação da IA
  console.log('--> Simulando clique na aba "Estudo"...');
  const btnStudy = document.querySelector('button[data-tab="view-study"]');
  if (btnStudy) btnStudy.click();
  
  const textarea = document.getElementById('ai-user-answer');
  const btnSubmitAi = document.getElementById('btn-submit-ai');
  
  if (textarea && btnSubmitAi) {
    console.log('✅ TESTE 5: Elementos da IA encontrados na DOM.');
    textarea.value = 'A salvação é pela graça mediante a fé.';
    // Como a lógica da IA também é disparada via AppController e delegação, testamos se os nós estão lá
  } else {
    console.log('❌ TESTE 5: Elementos da IA não encontrados!');
  }
}

runDomTests().catch(err => {
  console.error('Erro nos testes DOM:', err);
});
