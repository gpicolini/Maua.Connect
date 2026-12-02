package pi.hub.entrada.recuperacao;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import java.time.*;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.web.server.ResponseStatusException;
import pi.hub.entrada.senha.SenhaHash;

class RecuperacaoServicoTest {
    RecuperacaoRepositorio repo;
    EmailRecuperacao emails;
    RecuperacaoServico servico;
    Instant agora = Instant.parse("2026-12-02T18:00:00Z");
    String token = "a".repeat(43);

    @BeforeEach void preparar() {
        repo = mock(RecuperacaoRepositorio.class);
        emails = mock(EmailRecuperacao.class);
        servico = new RecuperacaoServico(repo, new SenhaHash(), emails,
            "http://127.0.0.1:5500/html/inicio/redefinirSenha.html", Clock.fixed(agora, ZoneOffset.UTC));
    }

    @Test void enviaLinkAleatorioMasGuardaSomenteHash() {
        when(repo.bloquearUsuario("pessoa@example.com")).thenReturn(true);
        servico.solicitar(" Pessoa@Example.com ");
        var link = ArgumentCaptor.forClass(String.class);
        verify(emails).enviar(eq("pessoa@example.com"), link.capture());
        String enviado = link.getValue().split("#token=")[1];
        assertTrue(enviado.matches("[A-Za-z0-9_-]{43}"));
        verify(repo).salvar("pessoa@example.com", RecuperacaoServico.hashToken(enviado), agora, agora.plusSeconds(900));
    }

    @Test void emailDesconhecidoNaoEnviaNemAlteraConta() {
        servico.solicitar("desconhecido@example.com");
        verify(emails, never()).enviar(anyString(), anyString());
        verify(repo, never()).salvar(anyString(), anyString(), any(), any());
    }

    @Test void intervaloEvitaReenviosConsecutivos() {
        when(repo.bloquearUsuario(anyString())).thenReturn(true);
        when(repo.solicitadoRecentemente(anyString(), any())).thenReturn(true);
        servico.solicitar("pessoa@example.com");
        verify(emails, never()).enviar(anyString(), anyString());
    }

    @Test void tokenValidoAtualizaSenhaComoBcrypt() {
        when(repo.buscar(anyString())).thenReturn(Optional.of(new RecuperacaoRepositorio.TokenSalvo("pessoa@example.com", agora.plusSeconds(30), false)));
        when(repo.consumir(anyString(), any())).thenReturn(true);
        when(repo.atualizarSenha(anyString(), anyString())).thenReturn(true);
        servico.redefinir(token, "NovaSenha123!", "NovaSenha123!");
        var hash = ArgumentCaptor.forClass(String.class);
        verify(repo).atualizarSenha(eq("pessoa@example.com"), hash.capture());
        assertNotEquals("NovaSenha123!", hash.getValue());
        assertTrue(new SenhaHash().verificarHash("NovaSenha123!", hash.getValue()));
    }

    @Test void tokenExpiradoNaoAlteraSenha() {
        when(repo.buscar(anyString())).thenReturn(Optional.of(new RecuperacaoRepositorio.TokenSalvo("pessoa@example.com", agora, false)));
        assertThrows(ResponseStatusException.class, () -> servico.redefinir(token, "NovaSenha123!", "NovaSenha123!"));
        verify(repo, never()).consumir(anyString(), any());
        verify(repo, never()).atualizarSenha(anyString(), anyString());
    }

    @Test void tokenUsadoNaoPodeSerReutilizado() {
        when(repo.buscar(anyString())).thenReturn(Optional.of(new RecuperacaoRepositorio.TokenSalvo("pessoa@example.com", agora.plusSeconds(30), true)));
        assertThrows(ResponseStatusException.class, () -> servico.redefinir(token, "NovaSenha123!", "NovaSenha123!"));
        verify(repo, never()).atualizarSenha(anyString(), anyString());
    }

    @Test void disputaPeloMesmoTokenNaoAtualizaDuasVezes() {
        when(repo.buscar(anyString())).thenReturn(Optional.of(new RecuperacaoRepositorio.TokenSalvo("pessoa@example.com", agora.plusSeconds(30), false)));
        when(repo.consumir(anyString(), any())).thenReturn(false);
        assertThrows(ResponseStatusException.class, () -> servico.redefinir(token, "NovaSenha123!", "NovaSenha123!"));
        verify(repo, never()).atualizarSenha(anyString(), anyString());
    }

    @Test void tokenInexistenteNaoAlteraSenha() {
        when(repo.buscar(anyString())).thenReturn(Optional.empty());
        assertThrows(ResponseStatusException.class, () -> servico.redefinir(token, "NovaSenha123!", "NovaSenha123!"));
        verify(repo, never()).atualizarSenha(anyString(), anyString());
    }

    @Test void senhasDiferentesNaoConsomemToken() {
        assertThrows(ResponseStatusException.class, () -> servico.redefinir(token, "NovaSenha123!", "OutraSenha123!"));
        verifyNoInteractions(repo);
    }

    @Test void limiteConsideraBytesUtf8() {
        when(repo.buscar(anyString())).thenReturn(Optional.of(new RecuperacaoRepositorio.TokenSalvo("pessoa@example.com", agora.plusSeconds(30), false)));
        String senha = "á".repeat(36);
        assertThrows(ResponseStatusException.class, () -> servico.redefinir(token, senha, senha));
        verify(repo, never()).consumir(anyString(), any());
    }
}
