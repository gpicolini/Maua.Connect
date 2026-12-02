package pi.hub.entrada.recuperacao;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.web.server.ResponseStatusException;

class EmailRecuperacaoTest {
    @Test void semSmtpRetornaIndisponivel() {
        @SuppressWarnings("unchecked") ObjectProvider<JavaMailSender> provider = mock(ObjectProvider.class);
        var servico = new EmailRecuperacao(provider, "");
        var erro = assertThrows(ResponseStatusException.class, servico::conferirConfiguracao);
        assertEquals(503, erro.getStatusCode().value());
    }

    @Test void montaMensagemSemSenhaEComLink() {
        @SuppressWarnings("unchecked") ObjectProvider<JavaMailSender> provider = mock(ObjectProvider.class);
        var sender = mock(JavaMailSender.class);
        when(provider.getIfAvailable()).thenReturn(sender);
        when(provider.getObject()).thenReturn(sender);
        var servico = new EmailRecuperacao(provider, "aacd@example.com");
        servico.enviar("pessoa@example.com", "https://exemplo.com/redefinir#token=exemplo");
        var mensagem = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(sender).send(mensagem.capture());
        assertArrayEquals(new String[]{"pessoa@example.com"}, mensagem.getValue().getTo());
        assertTrue(mensagem.getValue().getText().contains("15 minutos"));
        assertTrue(mensagem.getValue().getText().contains("#token=exemplo"));
    }

    @Test void falhaSmtpNaoExpoeDetalheInterno() {
        @SuppressWarnings("unchecked") ObjectProvider<JavaMailSender> provider = mock(ObjectProvider.class);
        var sender = mock(JavaMailSender.class);
        when(provider.getIfAvailable()).thenReturn(sender);
        when(provider.getObject()).thenReturn(sender);
        doThrow(new MailSendException("credencial confidencial")).when(sender).send(any(SimpleMailMessage.class));
        var servico = new EmailRecuperacao(provider, "aacd@example.com");
        var erro = assertThrows(ResponseStatusException.class, () -> servico.enviar("pessoa@example.com", "https://exemplo.com"));
        assertEquals(503, erro.getStatusCode().value());
        assertFalse(erro.getReason().contains("credencial confidencial"));
    }
}
