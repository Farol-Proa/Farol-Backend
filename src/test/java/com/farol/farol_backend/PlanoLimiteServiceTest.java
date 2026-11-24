package com.farol.farol_backend;

import com.farol.farol_backend.model.Usuario;
import com.farol.farol_backend.repository.UsuarioRepository;
import com.farol.farol_backend.service.ai.PlanoLimiteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PlanoLimiteServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    private PlanoLimiteService planoLimiteService;

    @BeforeEach
    void setUp() {
        planoLimiteService = new PlanoLimiteService(usuarioRepository);
    }

    @Test
    @DisplayName("Deve identificar usuário como Freemium e retornar limite de 4 mapas ativos")
    void deveIdentificarFreemium() {
        Usuario usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 1L);

        when(usuarioRepository.countAssinaturasPremiumAtivas(1L)).thenReturn(0L);

        assertFalse(planoLimiteService.isPremium(usuario));
        assertEquals(4, planoLimiteService.obterLimiteMapasAtivos(usuario));
    }

    @Test
    @DisplayName("Deve identificar usuário com assinatura ativa como Premium e retornar limite de 8 mapas ativos")
    void deveIdentificarPremium() {
        Usuario usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 2L);

        when(usuarioRepository.countAssinaturasPremiumAtivas(2L)).thenReturn(1L);

        assertTrue(planoLimiteService.isPremium(usuario));
        assertEquals(8, planoLimiteService.obterLimiteMapasAtivos(usuario));
    }

    @Test
    @DisplayName("Deve retornar Freemium como fallback caso ocorra falha na consulta de assinaturas")
    void deveRetornarFreemiumComoFallback() {
        Usuario usuario = new Usuario();
        ReflectionTestUtils.setField(usuario, "id", 3L);

        when(usuarioRepository.countAssinaturasPremiumAtivas(3L)).thenThrow(new RuntimeException("Tabela inexistente"));

        assertFalse(planoLimiteService.isPremium(usuario));
        assertEquals(4, planoLimiteService.obterLimiteMapasAtivos(usuario));
    }

    @Test
    @DisplayName("Deve retornar Freemium para usuário nulo ou sem ID persistido")
    void deveRetornarFreemiumParaUsuarioSemId() {
        assertFalse(planoLimiteService.isPremium(null));
        assertEquals(4, planoLimiteService.obterLimiteMapasAtivos(null));

        Usuario semId = new Usuario();
        assertFalse(planoLimiteService.isPremium(semId));
        assertEquals(4, planoLimiteService.obterLimiteMapasAtivos(semId));
    }
}
