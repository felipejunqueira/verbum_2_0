// Mapeamento das abas para seus respectivos arquivos HTML
const mapAbas = {
    'Trilha': 'views/trilha.html',
    'Chat com IA': 'views/chat.html',
    'Hub de Jogos': 'views/jogos.html',
    'Perfil': 'views/perfil.html',
    'Loja': 'views/loja.html',
    'Mais': 'views/mais.html',
    'Sub_Missoes': 'views/sub_missoes.html',
    'Sub_Ligas': 'views/sub_ligas.html',
    'Sub_Social': 'views/sub_social.html',
    'Sub_Config': 'views/sub_config.html'
};

async function mudarAba(nomeAba) {
    const content = document.getElementById('content');
    const url = mapAbas[nomeAba];

    if (!url) {
        content.innerHTML = `<h1>${nomeAba}</h1><p>Erro: arquivo da aba não encontrado no mapeamento.</p>`;
        return;
    }

    try {
        const response = await fetch(url);
        if (!response.ok) throw new Error('Erro ao carregar a página');
        const html = await response.text();
        content.innerHTML = html;
    } catch (error) {
        content.innerHTML = `<h1>Erro</h1><p>Não foi possível carregar a aba "${nomeAba}".</p>`;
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
    mudarAba('Trilha');
};
