const puppeteer = require('puppeteer-core');
const path = require('path');
const fs = require('fs');

async function runTests() {
  const outputDir = '/home/felipe/.gemini/antigravity-ide/brain/974f68f8-f50d-4bb5-ae37-841d103c6ec6/scratch';
  if (!fs.existsSync(outputDir)) {
    fs.mkdirSync(outputDir, { recursive: true });
  }

  console.log('Iniciando Puppeteer-core com Chrome local...');
  const browser = await puppeteer.launch({ 
    executablePath: '/usr/bin/google-chrome',
    headless: "new",
    args: ['--no-sandbox', '--disable-setuid-sandbox', '--disable-dev-shm-usage'] 
  });
  
  const page = await browser.newPage();
  await page.setViewport({ width: 1280, height: 800 });

  console.log('Acessando http://localhost:8080...');
  await page.goto('http://localhost:8080', { waitUntil: 'networkidle0', timeout: 30000 });

  console.log('Tirando print inicial (deve estar na aba de Estudos)...');
  await page.screenshot({ path: path.join(outputDir, 'tela_inicial.png') });

  // Testando navegação - Clicando em "Coleção"
  console.log('Navegando para Coleção...');
  await page.click('button[data-tab="view-collection"]');
  await new Promise(r => setTimeout(r, 1000));
  await page.screenshot({ path: path.join(outputDir, 'tela_colecao.png') });

  // Testando navegação - Clicando em "Jogos"
  console.log('Navegando para Hub de Jogos...');
  await page.click('button[data-tab="view-games"]');
  await new Promise(r => setTimeout(r, 1000));
  await page.screenshot({ path: path.join(outputDir, 'tela_jogos.png') });

  // Testando navegação - Clicando em "Perfil"
  console.log('Navegando para Perfil...');
  await page.click('button[data-tab="view-profile"]');
  await new Promise(r => setTimeout(r, 1000));
  await page.screenshot({ path: path.join(outputDir, 'tela_perfil.png') });

  // Retornando e Interagindo com a IA
  console.log('Voltando para Estudos e interagindo com IA...');
  await page.click('button[data-tab="view-study"]');
  await new Promise(r => setTimeout(r, 1000));
  
  const aiTextarea = await page.$('#ai-user-answer');
  if (aiTextarea) {
    await page.type('#ai-user-answer', 'A graça divina nos salva mediante a fé.');
    await page.click('#btn-submit-ai');
    console.log('Aguardando resposta da IA...');
    // Aguarda o feedback da IA aparecer ou algum carregamento passar
    await new Promise(r => setTimeout(r, 3000));
    await page.screenshot({ path: path.join(outputDir, 'tela_ia_feedback.png') });
  } else {
    console.log('Elemento #ai-user-answer não encontrado (talvez não seja uma questão discursiva).');
  }

  await browser.close();
  console.log('Testes finalizados com sucesso!');
}

runTests().catch(err => {
  console.error('Erro nos testes:', err);
  process.exit(1);
});
