package pi.hub.maquinas;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ImpressoraControladorTest {
    private Impressora dados() {
        var d = new Impressora();
        d.setNome("Ender Lab"); d.setFabricante("Creality"); d.setModelo("Ender");
        d.setTecnologia("FDM");
        var volume = new Impressora.Volume();
        volume.setX(200.0); volume.setY(210.0); volume.setZ(220.0);
        d.setVolume(volume); d.setMateriais(List.of("PLA"));
        d.setInstituicao("Maua"); d.setLaboratorio("Lab 2");
        d.setCidade("Sao Paulo"); d.setBairro("Vila Mariana"); d.setUf("SP");
        d.setHorasSemana(20); d.setStatus("DISPONIVEL");
        d.setDiametroBicoVertical(0.4); d.setDiametroBicoHorizontal(0.6);
        d.setResolucaoCamadaVertical(0.1); d.setResolucaoCamadaHorizontal(0.2);
        return d;
    }

    private void conferir(Impressora d) {
        assertEquals(0.4, d.getDiametroBicoVertical());
        assertEquals(0.6, d.getDiametroBicoHorizontal());
        assertEquals(0.1, d.getResolucaoCamadaVertical());
        assertEquals(0.2, d.getResolucaoCamadaHorizontal());
        assertEquals("Maua", d.getInstituicao()); assertEquals("Lab 2", d.getLaboratorio());
        assertEquals("Sao Paulo", d.getCidade()); assertEquals("Vila Mariana", d.getBairro());
    }

    @Test void cadastroPreservaCamposSeparados() {
        var repo = mock(ImpressoraRepositorio.class);
        when(repo.save(any(Impressora.class))).thenAnswer(inv -> {
            Impressora salva = inv.getArgument(0);
            conferir(salva); salva.setId("nova"); return salva;
        });
        var resposta = new ImpressoraControlador(repo).cadastrar(dados());
        assertEquals(201, resposta.getStatusCode().value());
        verify(repo).save(any(Impressora.class));
    }

    @Test void atualizacaoPreservaCamposSeparadosEMedidasLegadas() {
        var repo = mock(ImpressoraRepositorio.class);
        var antiga = new Impressora();
        antiga.setId("antiga"); antiga.setDiametroBico(0.8); antiga.setResolucaoCamada(0.3);
        when(repo.findById("antiga")).thenReturn(Optional.of(antiga));
        when(repo.save(any(Impressora.class))).thenAnswer(inv -> inv.getArgument(0));
        var resposta = new ImpressoraControlador(repo).atualizar("antiga", dados());
        assertEquals(200, resposta.getStatusCode().value());
        conferir(antiga);
        assertEquals(0.8, antiga.getDiametroBico());
        assertEquals(0.3, antiga.getResolucaoCamada());
    }
}
