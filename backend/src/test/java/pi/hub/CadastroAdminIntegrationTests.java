package pi.hub;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.dao.DataIntegrityViolationException;
import pi.hub.entrada.cadastro.CadastroAdminRequisicao;
import pi.hub.entrada.cadastro.CadastroAdminServico;
import pi.hub.entrada.senha.SenhaHash;

@SpringBootTest
@ActiveProfiles("sql-local")
class CadastroAdminIntegrationTests {
    @Autowired CadastroAdminServico servico;
    @Autowired JdbcTemplate jdbc;
    @Autowired PlatformTransactionManager transactions;
    @Autowired SenhaHash senhas;

    private CadastroAdminRequisicao dados(String nivel) {
        var dados = new CadastroAdminRequisicao();
        dados.setNome("Teste integração administrador");
        dados.setEmail("teste-admin-" + UUID.randomUUID() + "@example.invalid");
        dados.setSenha("Teste-Admin-123!");
        dados.setConfirmarSenha("Teste-Admin-123!");
        dados.setInstituicao("MAUA");
        dados.setTipoUsuario(nivel);
        return dados;
    }

    @Test
    void salvaUsuarioEAdministradorComMesmoId() {
        new TransactionTemplate(transactions).executeWithoutResult(status -> {
            try {
                var dados = dados("SUPER_ADMIN");
                servico.cadastrar(dados);
                var salvo = jdbc.queryForMap("SELECT u.senha_hash, a.nivel_acesso, i.codigo FROM dbo.usuarios u JOIN dbo.administradores a ON a.usuario_id = u.id JOIN dbo.instituicoes i ON i.id = a.instituicao_id WHERE u.email = ?", dados.getEmail());
                assertEquals("SUPER_ADMIN", salvo.get("nivel_acesso"));
                assertEquals("MAUA", salvo.get("codigo"));
                assertTrue(senhas.verificarHash(dados.getSenha(), (String) salvo.get("senha_hash")));
            } finally {
                status.setRollbackOnly();
            }
        });
    }

    @Test
    void desfazUsuarioSeInsercaoDoAdministradorFalhar() {
        var dados = dados("INVALIDO");
        assertThrows(DataIntegrityViolationException.class, () -> servico.cadastrar(dados));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM dbo.usuarios WHERE email = ?", Integer.class, dados.getEmail()));
    }
}
