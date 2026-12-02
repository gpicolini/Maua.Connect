package pi.hub.entrada.cadastro;

import java.util.Locale;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pi.hub.entrada.senha.SenhaHash;

@Service
public class CadastroAdminServico {
    private final JdbcTemplate jdbc;
    private final SenhaHash senhas;

    public CadastroAdminServico(JdbcTemplate jdbc, SenhaHash senhas) {
        this.jdbc = jdbc;
        this.senhas = senhas;
    }

    @Transactional
    public void cadastrar(CadastroAdminRequisicao dados) {
        if (!dados.getSenha().equals(dados.getConfirmarSenha())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "As senhas não coincidem.");
        }

        var instituicoes = jdbc.queryForList(
            "SELECT id FROM dbo.instituicoes WHERE codigo = ?", Integer.class, dados.getInstituicao());
        if (instituicoes.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Instituição inválida.");
        }

        String email = dados.getEmail().trim().toLowerCase(Locale.ROOT);
        Integer existentes = jdbc.queryForObject(
            "SELECT COUNT(*) FROM dbo.usuarios WHERE email = ?", Integer.class, email);
        if (existentes != null && existentes > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Este e-mail já está cadastrado.");
        }

        String hash;
        try {
            hash = senhas.gerarHash(dados.getSenha());
        } catch (IllegalArgumentException erro) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, erro.getMessage());
        }

        try {
            Integer usuarioId = jdbc.queryForObject(
                "INSERT INTO dbo.usuarios (nome, email, senha_hash) OUTPUT INSERTED.id VALUES (?, ?, ?)",
                Integer.class, dados.getNome().trim(), email, hash);
            jdbc.update(
                "INSERT INTO dbo.administradores (usuario_id, instituicao_id, nivel_acesso) VALUES (?, ?, ?)",
                usuarioId, instituicoes.getFirst(), dados.getTipoUsuario());
        } catch (DuplicateKeyException erro) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Este cadastro já existe.");
        }
    }
}
