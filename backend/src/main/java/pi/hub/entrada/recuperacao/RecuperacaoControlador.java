package pi.hub.entrada.recuperacao;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/entrada")
@CrossOrigin(origins = {"http://localhost:5500", "http://127.0.0.1:5500"})
public class RecuperacaoControlador {
    private final RecuperacaoServico servico;
    public RecuperacaoControlador(RecuperacaoServico servico) { this.servico = servico; }
    public record Solicitar(@NotBlank @Email @Size(max = 320) String email) {}
    public record Redefinir(@NotBlank @Size(max = 128) String token,
        @NotBlank @Size(min = 8, max = 70) String senha,
        @NotBlank @Size(max = 70) String confirmarSenha) {}
    public record Mensagem(String mensagem) {}

    @PostMapping("/recuperar-senha")
    public ResponseEntity<Mensagem> solicitar(@Valid @RequestBody Solicitar dados) {
        servico.solicitar(dados.email());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new Mensagem(
            "Se este e-mail estiver cadastrado, você receberá um link de recuperação. Aguarde um minuto antes de solicitar novamente."));
    }

    @PostMapping("/redefinir-senha")
    public ResponseEntity<Mensagem> redefinir(@Valid @RequestBody Redefinir dados) {
        servico.redefinir(dados.token(), dados.senha(), dados.confirmarSenha());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
            .body(new Mensagem("Senha alterada com sucesso. Entre com a nova senha."));
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Mensagem> falha(ResponseStatusException erro) {
        return ResponseEntity.status(erro.getStatusCode()).cacheControl(CacheControl.noStore())
            .body(new Mensagem(erro.getReason()));
    }
}
