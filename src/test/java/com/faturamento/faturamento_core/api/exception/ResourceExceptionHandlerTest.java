
package com.faturamento.faturamento_core.api.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ResourceExceptionHandlerTest {

    private ResourceExceptionHandler exceptionHandler;
    private HttpServletRequest request;

    @BeforeEach
    void setUp() {
        exceptionHandler = new ResourceExceptionHandler();
        request = mock(HttpServletRequest.class);

        when(request.getRequestURI()).thenReturn("/auth/register");
    }

    @Test
    @DisplayName("Deve retornar 409 específico quando o login for duplicado")
    void deveRetornarConflitoQuandoLoginForDuplicado() {
        ConstraintViolationException violacao =
                new ConstraintViolationException(
                        "Unique constraint violation",
                        new SQLException("Duplicate key"),
                        "uk_usuario_login"
                );

        DataIntegrityViolationException excecao =
                new DataIntegrityViolationException(
                        "Erro de integridade",
                        violacao
                );

        ResponseEntity<StandardError> response =
                exceptionHandler.handleDataIntegrityViolation(
                        excecao,
                        request
                );

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(409, response.getBody().getStatus());
        assertEquals("Login duplicado", response.getBody().getError());
        assertEquals(
                "Já existe um usuário cadastrado com esse login.",
                response.getBody().getMessage()
        );
        assertEquals("/auth/register", response.getBody().getPath());
    }

    @Test
    @DisplayName("Deve retornar mensagem genérica para outras violações")
    void deveRetornarMensagemGenericaParaOutraViolacao() {
        DataIntegrityViolationException excecao =
                new DataIntegrityViolationException(
                        "Outra violação de integridade"
                );

        ResponseEntity<StandardError> response =
                exceptionHandler.handleDataIntegrityViolation(
                        excecao,
                        request
                );

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(409, response.getBody().getStatus());
        assertEquals(
                "Violação de Integridade de Dados",
                response.getBody().getError()
        );
        assertEquals(
                "Não foi possível concluir a operação devido a uma "
                        + "violação de integridade dos dados.",
                response.getBody().getMessage()
        );
        assertEquals("/auth/register", response.getBody().getPath());
    }

    @Test
    @DisplayName("Deve retornar 400 com mensagem do primeiro erro de campo quando houver falha de validação")
    void deveRetornarBadRequestQuandoHouverFieldError() {
        MethodArgumentNotValidException excecao = mock(MethodArgumentNotValidException.class);
        BindingResult bindingResult = mock(BindingResult.class);
        FieldError fieldError = new FieldError("produto", "preco", "O preço deve ser maior que zero");

        when(excecao.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getFieldErrors()).thenReturn(List.of(fieldError));

        ResponseEntity<StandardError> response =
                exceptionHandler.handleMethodArgumentNotValid(excecao, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(400, response.getBody().getStatus());
        assertEquals("O preço deve ser maior que zero", response.getBody().getMessage());
    }

    @Test
    @DisplayName("Deve retornar 400 com mensagem padrão quando não houver field errors nem global errors")
    void deveRetornarBadRequestComFallbackQuandoSemErrosDetalhados() {
        MethodArgumentNotValidException excecao = mock(MethodArgumentNotValidException.class);
        BindingResult bindingResult = mock(BindingResult.class);

        when(excecao.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getFieldErrors()).thenReturn(List.of());
        when(bindingResult.getGlobalErrors()).thenReturn(List.of());

        ResponseEntity<StandardError> response =
                exceptionHandler.handleMethodArgumentNotValid(excecao, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Erro de validação nos dados enviados.", response.getBody().getMessage());
    }

    @Test
    @DisplayName("Deve retornar 400 quando o corpo JSON da requisição não puder ser lido")
    void deveRetornarBadRequestQuandoCorpoInvalido() {
        HttpMessageNotReadableException excecao =
                new HttpMessageNotReadableException("JSON inválido", mock(HttpInputMessage.class));

        ResponseEntity<StandardError> response =
                exceptionHandler.handleHttpMessageNotReadable(excecao, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(400, response.getBody().getStatus());
        assertEquals("Corpo da requisição inválido", response.getBody().getError());
    }

    @Test
    @DisplayName("Deve retornar 400 quando um parâmetro da URL tiver tipo inválido")
    void deveRetornarBadRequestQuandoTipoDeParametroInvalido() {
        MethodArgumentTypeMismatchException excecao = mock(MethodArgumentTypeMismatchException.class);
        when(excecao.getName()).thenReturn("id");

        ResponseEntity<StandardError> response =
                exceptionHandler.handleMethodArgumentTypeMismatch(excecao, request);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(400, response.getBody().getStatus());
        assertEquals("Parâmetro inválido", response.getBody().getError());
        assertEquals("O parâmetro 'id' recebeu um valor inválido.", response.getBody().getMessage());
    }

    @Test
    @DisplayName("Deve retornar 409 específico quando o CNPJ da empresa violar constraint UNIQUE")
    void deveRetornarConflitoQuandoCnpjForDuplicadoNoBanco() {
        ConstraintViolationException violacao = new ConstraintViolationException(
                "Unique constraint violation",
                new SQLException("Duplicate key"),
                "uk_empresa_cnpj"
        );
        DataIntegrityViolationException excecao = new DataIntegrityViolationException("Erro de integridade", violacao);

        ResponseEntity<StandardError> response = exceptionHandler.handleDataIntegrityViolation(excecao, request);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("CNPJ duplicado", response.getBody().getError());
        assertEquals("Já existe uma empresa cadastrada com este CNPJ.", response.getBody().getMessage());
    }

    @Test
    @DisplayName("Deve retornar 409 específico quando o código do produto violar constraint UNIQUE")
    void deveRetornarConflitoQuandoCodigoProdutoForDuplicadoNoBanco() {
        ConstraintViolationException violacao = new ConstraintViolationException(
                "Unique constraint violation",
                new SQLException("Duplicate key"),
                "uk_produto_codigo"
        );
        DataIntegrityViolationException excecao = new DataIntegrityViolationException("Erro de integridade", violacao);

        ResponseEntity<StandardError> response = exceptionHandler.handleDataIntegrityViolation(excecao, request);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Código de produto duplicado", response.getBody().getError());
        assertEquals("Já existe um produto cadastrado com esse código.", response.getBody().getMessage());
    }

    @Test
    @DisplayName("Deve retornar 409 específico quando número da nota e empresa violarem constraint UNIQUE")
    void deveRetornarConflitoQuandoNotaFiscalForDuplicadaNoBanco() {
        ConstraintViolationException violacao = new ConstraintViolationException(
                "Unique constraint violation",
                new SQLException("Duplicate key"),
                "uk_nota_fiscal_numero_empresa"
        );
        DataIntegrityViolationException excecao = new DataIntegrityViolationException("Erro de integridade", violacao);

        ResponseEntity<StandardError> response = exceptionHandler.handleDataIntegrityViolation(excecao, request);

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Nota fiscal duplicada", response.getBody().getError());
        assertEquals("Já existe uma nota fiscal com esse número para esta empresa.", response.getBody().getMessage());
    }
}
