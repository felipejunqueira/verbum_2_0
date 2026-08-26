async function mudarAba(nomeAba) {
    const content = document.getElementById('content');
    
    // A Filosofia do Quebra-Cabeça (Regra #9)
    // O sistema é agnóstico. Ele tenta carregar o arquivo com o nome exato solicitado.
    const url = `views/${nomeAba}.html`;

    try {
        const response = await fetch(url);
        if (!response.ok) {
            // Se o arquivo não existir (foi deletado ou ainda não criado), não quebra o app.
            content.innerHTML = `
                <div style="text-align: center; margin-top: 50px;">
                    <h1>🚧 Em Construção</h1>
                    <p>A peça <b>${nomeAba}.html</b> não foi encontrada.</p>
                    <p>Crie este arquivo na pasta views/ para plugar esta funcionalidade.</p>
                </div>
            `;
            return;
        }
        const html = await response.text();
        content.innerHTML = html;
    } catch (error) {
        content.innerHTML = `<h1>Erro de Conexão</h1><p>Não foi possível carregar a peça.</p>`;
        console.error(error);
    }
}

function abrirJogo(nome) {
    const escolha = prompt(`Você escolheu ${nome}.\nDigite 1 para jogar LOCAL ou 2 para MULTIPLAYER:`);
    if (escolha === '1') {
        alert(`Iniciando ${nome} no modo LOCAL...`);
    } else if (escolha === '2') {
        alert(`Procurando jogadores para ${nome} no modo MULTIPLAYER...`);
    }
}

// Inicia o app automaticamente na aba Trilha
window.onload = function() {
    mudarAba('trilha');
};
