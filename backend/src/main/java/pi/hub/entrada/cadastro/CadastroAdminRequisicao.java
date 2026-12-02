package pi.hub.entrada.cadastro;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class CadastroAdminRequisicao extends CadastroRequisicao {
    @NotBlank
    private String instituicao;

    @NotBlank
    @Pattern(regexp = "ADMIN|SUPER_ADMIN")
    private String tipoUsuario;

    public String getInstituicao() { return instituicao; }
    public void setInstituicao(String instituicao) { this.instituicao = instituicao; }
    public String getTipoUsuario() { return tipoUsuario; }
    public void setTipoUsuario(String tipoUsuario) { this.tipoUsuario = tipoUsuario; }
}
