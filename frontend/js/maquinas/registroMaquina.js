const URL_API = `http://${window.location.hostname}:8082/subindoTeste/maquinas`;

const formulario = document.getElementById('formRegistroMaquina');
const mensagem = document.getElementById('mensagemRegistroMaquina');
const botaoEnviar = formulario.querySelector('.botaoCadastrar');
const grupoMateriais = formulario.querySelector('.opcoesMateriais');

function mostrarMensagem(texto, tipo) {
    mensagem.textContent = texto;
    mensagem.className = 'mensagem' + (tipo ? ' ' + tipo : '');
    if (texto) mensagem.scrollIntoView({ block: 'nearest', behavior: 'smooth' });
}

function numero(valor) {
    return valor === '' ? null : Number(valor);
}

function lerDados() {
    const campos = formulario.elements;
    const materiais = [...formulario.querySelectorAll('input[name="materiais"]:checked')].map((c) => c.value);

    return {
        nome: campos.nome.value.trim(),
        fabricante: campos.fabricante.value.trim(),
        modelo: campos.modelo.value.trim(),
        tecnologia: campos.tecnologia.value,
        numeroSerie: campos.numeroSerie.value.trim() || null,
        volume: {
            x: numero(campos.volumeX.value),
            y: numero(campos.volumeY.value),
            z: numero(campos.volumeZ.value),
        },
        diametroBicoVertical: numero(campos.diametroBicoVertical.value),
        diametroBicoHorizontal: numero(campos.diametroBicoHorizontal.value),
        resolucaoCamadaVertical: numero(campos.resolucaoCamadaVertical.value),
        resolucaoCamadaHorizontal: numero(campos.resolucaoCamadaHorizontal.value),
        materiais,
        instituicao: campos.instituicao.value.trim(),
        laboratorio: campos.laboratorio.value.trim(),
        cidade: campos.cidade.value.trim(),
        bairro: campos.bairro.value.trim(),
        uf: campos.uf.value,
        horasSemana: numero(campos.horasSemana.value),
        status: campos.status.value,
        homologacao: campos.homologacao.value,
        observacoes: campos.observacoes.value.trim() || null,
    };
}

function validar(dados) {
    let primeiroErro = '';

    formulario.querySelectorAll('.campoLogin').forEach((campo) => {
        const ok = campo.checkValidity();
        campo.classList.toggle('invalido', !ok);
        if (!ok && !primeiroErro) {
            const rotulo = campo.getAttribute('aria-label') || campo.closest('.campo')?.querySelector('span')?.textContent || campo.name;
            primeiroErro = `${rotulo}: ${campo.validationMessage}`;
            campo.focus();
        }
    });

    const temMaterial = dados.materiais.length > 0;
    grupoMateriais.classList.toggle('invalido', !temMaterial);
    if (!temMaterial && !primeiroErro) primeiroErro = 'Selecione pelo menos um material suportado.';

    return primeiroErro;
}


formulario.addEventListener('input', (evento) => {
    if (evento.target.classList.contains('campoLogin') && evento.target.checkValidity()) {
        evento.target.classList.remove('invalido');
    }
    if (evento.target.name === 'materiais') {
        grupoMateriais.classList.remove('invalido');
    }
});

formulario.addEventListener('reset', () => {
    formulario.querySelectorAll('.invalido').forEach((el) => el.classList.remove('invalido'));
    mostrarMensagem('', '');
});

formulario.addEventListener('submit', async (evento) => {
    evento.preventDefault();

    let dados;
    try {
        dados = lerDados();
    } catch (falha) {
        console.error('Falha ao ler os campos do cadastro de maquina.', falha);
        mostrarMensagem('Nao foi possivel ler os campos. Recarregue a pagina com Ctrl+F5.', 'erro');
        return;
    }
    const erro = validar(dados);

    if (erro) {
        mostrarMensagem(erro, 'erro');
        return;
    }

    botaoEnviar.disabled = true;
    mostrarMensagem('Enviando...', 'sucesso');

    try {
        const resposta = await fetch(URL_API, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            credentials: 'include',
            body: JSON.stringify(dados),
            signal: AbortSignal.timeout(35000),
        });

        if (!resposta.ok) {
            const texto = await resposta.text();
            mostrarMensagem(texto || 'Não foi possível registrar a máquina.', 'erro');
            return;
        }

        formulario.reset();
        mostrarMensagem('Máquina registrada com sucesso!', 'sucesso');
    } catch (falha) {
        console.error('Falha ao enviar cadastro de maquina.', falha);
        const texto = falha.name === 'TimeoutError'
            ? 'O servidor demorou para responder. Confira a lista antes de tentar cadastrar novamente.'
            : 'Nao foi possivel conectar ao servidor. Confira se o backend esta rodando na porta 8082.';
        mostrarMensagem(texto, 'erro');
    } finally {
        botaoEnviar.disabled = false;
    }
});
