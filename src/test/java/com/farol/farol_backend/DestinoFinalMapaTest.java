package com.farol.farol_backend;

import com.farol.farol_backend.dto.PosicaoIlhaDTO;
import com.farol.farol_backend.model.Objetivo;
import com.farol.farol_backend.repository.EtapaRepository;
import com.farol.farol_backend.repository.ObjetivoRepository;
import com.farol.farol_backend.service.MapaArvoreService;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DestinoFinalMapaTest {
    private static final String EMAIL = "aluno@farol.local";
    private final ObjetivoRepository mapas = mock(ObjetivoRepository.class);
    private final EtapaRepository ilhas = mock(EtapaRepository.class);
    private final MapaArvoreService service = new MapaArvoreService(mapas, ilhas, null, null, null, null);

    @Test
    void posicaoEConexaoSaoIndependentes() {
        Objetivo mapa = new Objetivo();
        when(mapas.findByIdAndUsuarioEmail(1L, EMAIL)).thenReturn(Optional.of(mapa));
        when(ilhas.existsByIdAndObjetivoId(8L, 1L)).thenReturn(true);

        assertNull(mapa.getDestinoFinalEtapaId());
        service.conectarDestinoFinal(1L, 8L, EMAIL);
        service.posicionarDestinoFinal(1L, new PosicaoIlhaDTO(450.0, -23.0), EMAIL);
        assertEquals(8L, mapa.getDestinoFinalEtapaId());

        service.conectarDestinoFinal(1L, null, EMAIL);
        assertNull(mapa.getDestinoFinalEtapaId());
        assertEquals(450.0, mapa.getDestinoFinalX());
        assertEquals(-23.0, mapa.getDestinoFinalY());
    }

    @Test
    void exigePropriedadeDoMapaEDaIlha() {
        Objetivo mapa = new Objetivo();
        when(mapas.findByIdAndUsuarioEmail(1L, EMAIL)).thenReturn(Optional.of(mapa));

        assertThrows(IllegalArgumentException.class, () -> service.conectarDestinoFinal(1L, 9L, EMAIL));
        assertThrows(IllegalArgumentException.class,
                () -> service.posicionarDestinoFinal(1L, new PosicaoIlhaDTO(0.0, 0.0), "outra@farol.local"));
        assertNull(mapa.getDestinoFinalEtapaId());
    }
}
