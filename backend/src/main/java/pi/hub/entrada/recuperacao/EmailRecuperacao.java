package pi.hub.entrada.recuperacao;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EmailRecuperacao
{
    private final ObjectProvider<JavaMailSender> remetente;
    private final String endereco;

    public EmailRecuperacao(ObjectProvider<JavaMailSender> remetente,
        @Value("${app.recuperacao.remetente:}") String endereco) {
        this.remetente = remetente;
        this.endereco = endereco;
    }

    public void conferirConfiguracao() {
        if (remetente.getIfAvailable() == null || endereco.isBlank()) 
        {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "O envio de e-mail ainda não foi configurado. Entre em contato com a equipe.");
        }
    }

    public void enviar(String email, String link) {
        conferirConfiguracao();
        SimpleMailMessage mensagem = new SimpleMailMessage();
        mensagem.setFrom(endereco);
        mensagem.setTo(email);
        mensagem.setSubject("Mauá.Connect — recuperação de senha");
        mensagem.setText("Recebemos um pedido para redefinir sua senha.\n"
            + "Abra o link abaixo para escolher uma nova senha:\n" + link
            + "\n\nEste link vale por 15 minutos e funciona uma única vez."
            + "\nSe você não fez esse pedido, ignore esta mensagem. Sua senha continua igual.");
        try
        {
            remetente.getObject().send(mensagem);
        }
        catch (MailException erro)
        {

            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "Não foi possível enviar o e-mail agora. Tente novamente mais tarde.");
        }
    }
}
