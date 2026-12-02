package pi.hub.entrada.recuperacao;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class RecuperacaoRepositorio {
    private final JdbcTemplate jdbc;
    public RecuperacaoRepositorio(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public record TokenSalvo(String email, Instant expiraEm, boolean utilizado) {}

    public boolean bloquearUsuario(String email) {
        return !jdbc.query("SELECT email FROM usuarios WITH (UPDLOCK, HOLDLOCK) WHERE email = ?",
            (rs, linha) -> rs.getString("email"), email).isEmpty();
    }

    public boolean solicitadoRecentemente(String email, Instant limite) {
        Integer total = jdbc.queryForObject("SELECT COUNT(*) FROM recuperacao_senha WHERE email = ? AND criado_em > ?",
            Integer.class, email, Timestamp.from(limite));
        return total != null && total > 0;
    }

    public void salvar(String email, String hash, Instant agora, Instant expiraEm) {
        jdbc.update("DELETE FROM recuperacao_senha WHERE email = ?", email);
        jdbc.update("INSERT INTO recuperacao_senha (email, token_hash, criado_em, expira_em, utilizado) VALUES (?, ?, ?, ?, 0)",
            email, hash, Timestamp.from(agora), Timestamp.from(expiraEm));
    }

    public Optional<TokenSalvo> buscar(String hash) {
        return jdbc.query("SELECT email, expira_em, utilizado FROM recuperacao_senha WHERE token_hash = ?",
            (rs, linha) -> new TokenSalvo(rs.getString("email"), rs.getTimestamp("expira_em").toInstant(), rs.getBoolean("utilizado")),
            hash).stream().findFirst();
    }

    // A condição garante que dois pedidos concorrentes não consumam o mesmo link.
    public boolean consumir(String hash, Instant agora) {
        return jdbc.update("UPDATE recuperacao_senha SET utilizado = 1 WHERE token_hash = ? AND utilizado = 0 AND expira_em > ?",
            hash, Timestamp.from(agora)) == 1;
    }

    public boolean atualizarSenha(String email, String hash) {
        return jdbc.update("UPDATE usuarios SET senha_hash = ? WHERE email = ?", hash, email) == 1;
    }
}
