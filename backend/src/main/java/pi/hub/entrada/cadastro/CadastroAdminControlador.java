package pi.hub.entrada.cadastro;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/entrada")
@CrossOrigin(origins = {"http://localhost:5500", "http://127.0.0.1:5500",
    "http://localhost:3000", "http://127.0.0.1:3000"})
public class CadastroAdminControlador {
    private final CadastroAdminServico servico;

    public CadastroAdminControlador(CadastroAdminServico servico) {
        this.servico = servico;
    }

    @PostMapping("/cadastro-admin")
    public ResponseEntity<String> cadastrar(@Valid @RequestBody CadastroAdminRequisicao dados) {
        try {
            servico.cadastrar(dados);
            return ResponseEntity.status(201).body("Administrador cadastrado com sucesso!");
        } catch (ResponseStatusException erro) {
            return ResponseEntity.status(erro.getStatusCode()).body(erro.getReason());
        }
    }
}
