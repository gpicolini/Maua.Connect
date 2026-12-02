(() => {
    const formulario = document.querySelector('#formRecuperarSenha, #formRedefinirSenha');
    if (!formulario) return;
    const redefinir = formulario.id === 'formRedefinirSenha';
    const botao = formulario.querySelector('.botaoEnviar');
    const mensagem = document.getElementById('mensagemRecuperacao');
    // O fragmento não vai ao servidor HTTP; removemos da barra após ler.
    let token = redefinir ? new URLSearchParams(window.location.hash.slice(1)).get('token') : null;
    if (redefinir && window.location.hash) history.replaceState(null, '', window.location.pathname + window.location.search);

    function informar(texto, estado = '') {
        mensagem.textContent = texto;
        mensagem.dataset.estado = estado;
    }
    if (redefinir && !/^[A-Za-z0-9_-]{43}$/.test(token || '')) {
        botao.disabled = true;
        informar('Link inválido. Solicite uma nova recuperação de senha.', 'erro');
        return;
    }

    formulario.addEventListener('submit', async (evento) => {
        evento.preventDefault();
        if (botao.disabled || !formulario.reportValidity()) return;
        let dados;
        if (redefinir) {
            const senha = formulario.elements.senha.value;
            const confirmarSenha = formulario.elements.confirmarSenha.value;
            if (senha !== confirmarSenha) return informar('As senhas não coincidem.', 'erro');
            if (new TextEncoder().encode(senha).length > 70) return informar('A senha deve ter no máximo 70 bytes. Caracteres acentuados podem ocupar mais de um byte.', 'erro');
            dados = { token, senha, confirmarSenha };
        } else {
            dados = { email: formulario.elements.email.value.trim() };
        }
        botao.disabled = true;
        informar(redefinir ? 'Salvando nova senha...' : 'Solicitando recuperação...');
        let concluido = false;
        try {
            const rota = redefinir ? 'redefinir-senha' : 'recuperar-senha';
            const resposta = await fetch(`http://${window.location.hostname}:8082/api/entrada/${rota}`, {
                method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(dados)
            });
            const corpo = await resposta.json().catch(() => ({}));
            if (!resposta.ok) {
                const texto = corpo.mensagem || (resposta.status === 400
                    ? 'Confira os campos e solicite outro link se ele estiver expirado.'
                    : resposta.status === 503 ? 'O envio de e-mail está indisponível. Tente mais tarde.'
                    : 'Não foi possível concluir. Tente novamente mais tarde.');
                informar(texto, 'erro');
                return;
            }
            informar(corpo.mensagem || 'Solicitação concluída.', 'sucesso');
            formulario.reset();
            if (redefinir) { concluido = true; token = null; botao.textContent = 'Senha alterada'; }
        } catch {
            informar('Não foi possível acessar o servidor. Confira se o backend está ligado.', 'erro');
        } finally { botao.disabled = concluido; }
    });
})();
