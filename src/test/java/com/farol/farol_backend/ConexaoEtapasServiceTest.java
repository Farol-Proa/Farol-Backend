package com.farol.farol_backend;

import com.farol.farol_backend.dto.ConexaoRequestDTO;
import com.farol.farol_backend.model.*;
import com.farol.farol_backend.repository.*;
import com.farol.farol_backend.service.ConexaoEtapasService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ConexaoEtapasServiceTest {
    private ConexaoEtapasRepository conexoes;
    private EtapaRepository etapas;
    private ObjetivoRepository objetivos;
    private ConexaoEtapasService service;

    @BeforeEach void setup(){
        conexoes=mock(ConexaoEtapasRepository.class); etapas=mock(EtapaRepository.class); objetivos=mock(ObjetivoRepository.class);
        service=new ConexaoEtapasService(conexoes,etapas,objetivos);
    }

    @Test void rejeitaAutoConexao(){
        assertThrows(IllegalArgumentException.class,()->service.criar(7L,new ConexaoRequestDTO(2L,2L),"u@farol.test"));
        verifyNoInteractions(objetivos,etapas,conexoes);
    }

    @Test void rejeitaIlhasDeMapasDiferentes(){
        Objetivo map=mock(Objetivo.class), another=mock(Objetivo.class); when(map.getId()).thenReturn(7L); when(another.getId()).thenReturn(8L);
        Etapa a=mock(Etapa.class), b=mock(Etapa.class); when(a.getObjetivo()).thenReturn(map); when(b.getObjetivo()).thenReturn(another);
        when(objetivos.findByIdAndUsuarioEmail(7L,"u@farol.test")).thenReturn(Optional.of(map));
        when(etapas.findByIdAndObjetivoUsuarioEmail(2L,"u@farol.test")).thenReturn(Optional.of(a));
        when(etapas.findByIdAndObjetivoUsuarioEmail(3L,"u@farol.test")).thenReturn(Optional.of(b));
        assertThrows(IllegalArgumentException.class,()->service.criar(7L,new ConexaoRequestDTO(2L,3L),"u@farol.test"));
        verify(conexoes,never()).save(any());
    }

    @Test void rejeitaDuplicataIndependenteDaDirecao(){
        Objetivo map=mock(Objetivo.class); when(map.getId()).thenReturn(7L);
        Etapa a=mock(Etapa.class),b=mock(Etapa.class); when(a.getId()).thenReturn(2L);when(b.getId()).thenReturn(3L);when(a.getObjetivo()).thenReturn(map);when(b.getObjetivo()).thenReturn(map);
        when(objetivos.findByIdAndUsuarioEmail(7L,"u@farol.test")).thenReturn(Optional.of(map));
        when(etapas.findByIdAndObjetivoUsuarioEmail(3L,"u@farol.test")).thenReturn(Optional.of(b));
        when(etapas.findByIdAndObjetivoUsuarioEmail(2L,"u@farol.test")).thenReturn(Optional.of(a));
        when(conexoes.existsByObjetivoIdAndOrigemIdAndDestinoId(7L,2L,3L)).thenReturn(true);
        assertThrows(IllegalArgumentException.class,()->service.criar(7L,new ConexaoRequestDTO(3L,2L),"u@farol.test"));
        verify(conexoes,never()).save(any());
    }

    @Test void normalizaParAntesDePersistir(){
        Objetivo map=mock(Objetivo.class);when(map.getId()).thenReturn(7L);
        Etapa low=mock(Etapa.class),high=mock(Etapa.class);when(low.getId()).thenReturn(2L);when(high.getId()).thenReturn(9L);when(low.getObjetivo()).thenReturn(map);when(high.getObjetivo()).thenReturn(map);
        when(objetivos.findByIdAndUsuarioEmail(7L,"u@farol.test")).thenReturn(Optional.of(map));
        when(etapas.findByIdAndObjetivoUsuarioEmail(9L,"u@farol.test")).thenReturn(Optional.of(high));
        when(etapas.findByIdAndObjetivoUsuarioEmail(2L,"u@farol.test")).thenReturn(Optional.of(low));
        when(conexoes.existsByObjetivoIdAndOrigemIdAndDestinoId(7L,2L,9L)).thenReturn(false);
        when(etapas.getReferenceById(2L)).thenReturn(low);when(etapas.getReferenceById(9L)).thenReturn(high);
        when(conexoes.save(any())).thenAnswer(call->call.getArgument(0));
        var response=service.criar(7L,new ConexaoRequestDTO(9L,2L),"u@farol.test");
        assertEquals(2L,response.origemEtapaId());assertEquals(9L,response.destinoEtapaId());
    }
}
