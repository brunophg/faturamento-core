package com.faturamento.faturamento_core.domain.config;

import com.faturamento.faturamento_core.domain.repository.UsuarioRepository;
import com.faturamento.faturamento_core.domain.service.TokenService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class SecurityFilterTest {

    @Mock
    private TokenService tokenService;

    @Mock
    private UsuarioRepository usuarioRepository;

    private SecurityFilter securityFilter;

    @BeforeEach
    void setUp() {
        securityFilter = new SecurityFilter(tokenService, usuarioRepository);
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Nao deve consultar serviços quando não houver token")
    void naoDeveConsultarServicosQuandoNaoHouverToken() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        securityFilter.doFilter(request, response, chain);

        verifyNoInteractions(tokenService, usuarioRepository);

        assertNull(SecurityContextHolder.getContext().getAuthentication());

        assertSame(request, chain.getRequest());


    }

    @Test
    @DisplayName("Não deve validar token quando o esquema não for Bearer")
    void naoDeveValidarTokenQuandoEsquemaNaoForBearer() throws Exception {

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Basic abc123");

        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        // Act
        securityFilter.doFilter(request, response, chain);

        verifyNoInteractions(tokenService, usuarioRepository);

        assertNull(SecurityContextHolder.getContext().getAuthentication());

        assertSame(request, chain.getRequest());
    }

    @Test
    @DisplayName("Não deve consultar usuário quando o token for inválido")
    void naoDeveConsultarUsuarioQuandoTokenForInvalido() throws Exception {

        String token = "token-invalido";

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);

        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        when(tokenService.validarToken(token)).thenReturn(Optional.empty());

        securityFilter.doFilter(request, response, chain);

        verify(tokenService).validarToken(token);
        verifyNoInteractions(usuarioRepository);

        assertNull(SecurityContextHolder.getContext().getAuthentication());

        assertSame(request, chain.getRequest());
    }

    @Test
    @DisplayName("Deve autenticar usuário quando o token for válido")
    void deveAutenticarUsuarioQuandoTokenForValido() throws Exception {

        String token = "token-valido";
        String login = "admin";

        UserDetails usuario = mock(UserDetails.class);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);

        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        when(tokenService.validarToken(token)).thenReturn(Optional.of(login));
        when(usuarioRepository.findByLogin(login)).thenReturn(usuario);

        securityFilter.doFilter(request, response, chain);

        verify(tokenService).validarToken(token);
        verify(usuarioRepository).findByLogin(login);

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        assertNotNull(authentication);
        assertTrue(authentication.isAuthenticated());
        assertSame(usuario, authentication.getPrincipal());

        assertSame(request, chain.getRequest());
    }

    @Test
    @DisplayName("Não deve autenticar quando o usuário não for encontrado")
    void naoDeveAutenticarQuandoUsuarioNaoForEncontrado() throws Exception {

        String token = "token-valido";
        String login = "usuario-inexistente";

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);

        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        when(tokenService.validarToken(token)).thenReturn(Optional.of(login));
        when(usuarioRepository.findByLogin(login)).thenReturn(null);


        securityFilter.doFilter(request, response, chain);

        verify(tokenService).validarToken(token);
        verify(usuarioRepository).findByLogin(login);

        assertNull(SecurityContextHolder.getContext().getAuthentication());

        assertSame(request, chain.getRequest());
    }
}
