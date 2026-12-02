package pi.hub.entrada.recuperacao;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pi.hub.entrada.senha.SenhaHash;

@Service
public class RecuperacaoServico {
    private final RecuperacaoRepositorio tokens;
    private final SenhaHash senhas;
    private final EmailRecuperacao emails;
    private final String pagina;
    private final Clock relogio;
    private final SecureRandom aleatorio = new SecureRandom();

    @Autowired
    public RecuperacaoServico(RecuperacaoRepositorio tokens, SenhaHash senhas, EmailRecuperacao emails,
        @Value("${app.recuperacao.pagina:}") String pagina) {
        this(tokens, senhas, emails, pagina, Clock.systemUTC());
    }

    RecuperacaoServico(RecuperacaoRepositorio tokens, SenhaHash senhas, EmailRecuperacao emails,
        String pagina, Clock relogio) {
        this.tokens = tokens; this.senhas = senhas; this.emails = emails;
        this.pagina = pagina; this.relogio = relogio;
    }

    @Transactional
    public void solicitar(String email) {
        emails.conferirConfiguracao();
        conferirPagina();
        String normalizado = email.trim().toLowerCase(Locale.ROOT);
        if (!tokens.bloquearUsuario(normalizado)) return;
        var agora = relogio.instant();
        // Mesmo retorno para e-mail desconhecido, envio recente e envio realizado.
        if (tokens.solicitadoRecentemente(normalizado, agora.minusSeconds(60))) return;
        byte[] bytes = new byte[32];
        aleatorio.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokens.salvar(normalizado, hashToken(token), agora, agora.plus(Duration.ofMinutes(15)));
        emails.enviar(normalizado, pagina + "#token=" + token);
    }

    @Transactional
    public void redefinir(String token, String senha, String confirmarSenha) {
        if (senha == null || senha.length() < 8 || !senha.equals(confirmarSenha)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "As senhas devem coincidir e ter pelo menos 8 caracteres.");
        }
        if (token == null || !token.matches("[A-Za-z0-9_-]{43}")) throw linkInvalido();
        String hash = hashToken(token);
        var salvo = tokens.buscar(hash).orElseThrow(this::linkInvalido);
        if (salvo.utilizado() || !salvo.expiraEm().isAfter(relogio.instant())) throw linkInvalido();
        String novaSenhaHash;
        try { novaSenhaHash = senhas.gerarHash(senha); }
        catch (IllegalArgumentException erro) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, erro.getMessage());
        }
        if (!tokens.consumir(hash, relogio.instant())) throw linkInvalido();
        if (!tokens.atualizarSenha(salvo.email(), novaSenhaHash)) throw linkInvalido();
    }

    static String hashToken(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException erro) { throw new IllegalStateException(erro); }
    }

    private void conferirPagina() {
        try {
            URI uri = URI.create(pagina);
            if (!("http".equals(uri.getScheme()) || "https".equals(uri.getScheme()))
                || uri.getHost() == null || uri.getRawQuery() != null || uri.getRawFragment() != null
                || uri.getUserInfo() != null) throw new IllegalArgumentException();
        } catch (IllegalArgumentException erro) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "O endereço de recuperação ainda não foi configurado.");
        }
    }

    private ResponseStatusException linkInvalido() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST,
            "Link inválido ou expirado. Solicite uma nova recuperação de senha.");
    }
}
