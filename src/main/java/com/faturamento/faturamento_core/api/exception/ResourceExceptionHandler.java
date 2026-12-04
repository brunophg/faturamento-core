package com.faturamento.faturamento_core.api.exception;

import com.faturamento.faturamento_core.domain.exception.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;

@ControllerAdvice
public class ResourceExceptionHandler {

    //CnpjInvalido
    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<StandardError> handleRegrasDeNegocio(RegraNegocioException e, HttpServletRequest request) {

        HttpStatus status = HttpStatus.BAD_REQUEST;

        StandardError err = new StandardError(
                Instant.now(),
                status.value(),
                e.getClass().getSimpleName(), // preenche com "CnpjInvalidoException" por exemplo
                e.getMessage(),
                request.getRequestURI()
        );

        return ResponseEntity.status(status).body(err);
    }

    @ExceptionHandler({CnpjDuplicadoException.class, NotaFiscalDuplicadaException.class, LoginDuplicadoException.class})
    public ResponseEntity<StandardError> handleDuplicidade(RegraNegocioException e, HttpServletRequest request) {
        HttpStatus status = HttpStatus.CONFLICT;

        StandardError err = new StandardError(
                Instant.now(),
                status.value(),
                e.getClass().getSimpleName(),
                e.getMessage(),
                request.getRequestURI()
        );

        return ResponseEntity.status(status).body(err);
    }

    // Captura especificamente o erro de ID não encontrado e devolve 404
    @ExceptionHandler(EmpresaNaoEncontradaException.class)
    public ResponseEntity<StandardError> handleEmpresaNaoEncontrada(EmpresaNaoEncontradaException e, HttpServletRequest request) {

        HttpStatus status = HttpStatus.NOT_FOUND;

        StandardError err = new StandardError(
                Instant.now(),
                status.value(),
                e.getClass().getSimpleName(),
                e.getMessage(),
                request.getRequestURI()
        );

        return ResponseEntity.status(status).body(err);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<StandardError> handleDataIntegrityViolation(
            DataIntegrityViolationException e,
            HttpServletRequest request) {

        HttpStatus status = HttpStatus.CONFLICT;
        String constraint = extractConstraintName(e);

        String titulo;
        String mensagem;

        if ("uk_usuario_login".equalsIgnoreCase(constraint)) {
            titulo = "Login duplicado";
            mensagem = "Já existe um usuário cadastrado com esse login.";
        } else if ("uk_empresa_cnpj".equalsIgnoreCase(constraint)) {
            titulo = "CNPJ duplicado";
            mensagem = "Já existe uma empresa cadastrada com este CNPJ.";
        } else if ("uk_produto_codigo".equalsIgnoreCase(constraint)) {
            titulo = "Código de produto duplicado";
            mensagem = "Já existe um produto cadastrado com esse código.";
        } else if ("uk_nota_fiscal_numero_empresa".equalsIgnoreCase(constraint)) {
            titulo = "Nota fiscal duplicada";
            mensagem = "Já existe uma nota fiscal com esse número para esta empresa.";
        } else {
            titulo = "Violação de Integridade de Dados";
            mensagem = "Não foi possível concluir a operação devido a uma "
                    + "violação de integridade dos dados.";
        }

        StandardError err = new StandardError(
                Instant.now(),
                status.value(),
                titulo,
                mensagem,
                request.getRequestURI()
        );

        return ResponseEntity.status(status).body(err);
    }

    private String extractConstraintName(Throwable exception) {
        Throwable causa = exception;

        while (causa != null) {
            if (causa instanceof
                    org.hibernate.exception.ConstraintViolationException violacao) {
                return violacao.getConstraintName();
            }

            causa = causa.getCause();
        }

        return null;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<StandardError> handleMethodArgumentNotValid(MethodArgumentNotValidException e, HttpServletRequest request) {
        HttpStatus status = HttpStatus.BAD_REQUEST;

        String mensagemErro = e.getBindingResult().getFieldErrors().stream()
                .map(err -> err.getDefaultMessage())
                .findFirst()
                .or(() -> e.getBindingResult().getGlobalErrors().stream()
                        .map(err -> err.getDefaultMessage())
                        .findFirst())
                .orElse("Erro de validação nos dados enviados.");

        StandardError err = new StandardError(
                Instant.now(),
                status.value(),
                "Erro de Validação de Dados",
                mensagemErro,
                request.getRequestURI()
        );

        return ResponseEntity.status(status).body(err);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<StandardError> handleHttpMessageNotReadable(HttpMessageNotReadableException e, HttpServletRequest request) {
        HttpStatus status = HttpStatus.BAD_REQUEST;

        StandardError err = new StandardError(
                Instant.now(),
                status.value(),
                "Corpo da requisição inválido",
                "Não foi possível ler o corpo da requisição. Verifique o formato JSON e os tipos dos campos.",
                request.getRequestURI()
        );

        return ResponseEntity.status(status).body(err);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<StandardError> handleMethodArgumentTypeMismatch(MethodArgumentTypeMismatchException e, HttpServletRequest request) {
        HttpStatus status = HttpStatus.BAD_REQUEST;

        StandardError err = new StandardError(
                Instant.now(),
                status.value(),
                "Parâmetro inválido",
                "O parâmetro '" + e.getName() + "' recebeu um valor inválido.",
                request.getRequestURI()
        );

        return ResponseEntity.status(status).body(err);
    }

    @ExceptionHandler(NotaFiscalNaoEncontradaException.class)
    public ResponseEntity<StandardError> handleNotaNaoEncontrada(NotaFiscalNaoEncontradaException e, HttpServletRequest request) {
        HttpStatus status = HttpStatus.NOT_FOUND;
        StandardError err = new StandardError(Instant.now(), status.value(), e.getClass().getSimpleName(), e.getMessage(), request.getRequestURI());
        return ResponseEntity.status(status).body(err);
    }

    @ExceptionHandler(ProdutoNaoEncontradoException.class)
    public ResponseEntity<StandardError> handleProdutoNaoEncontrado(ProdutoNaoEncontradoException e, HttpServletRequest request) {
        HttpStatus status = HttpStatus.NOT_FOUND;
        StandardError err = new StandardError(Instant.now(), status.value(), e.getClass().getSimpleName(), e.getMessage(), request.getRequestURI());
        return ResponseEntity.status(status).body(err);
    }

    @ExceptionHandler(ProdutoDuplicadoException.class)
    public ResponseEntity<StandardError> handleProdutoDuplicado(ProdutoDuplicadoException e, HttpServletRequest request) {
        HttpStatus status = HttpStatus.CONFLICT;
        StandardError err = new StandardError(Instant.now(), status.value(), e.getClass().getSimpleName(), e.getMessage(), request.getRequestURI());
        return ResponseEntity.status(status).body(err);
    }

    @ExceptionHandler(StatusNotaInvalidoException.class)
    public ResponseEntity<StandardError> handleStatusNotaInvalido(StatusNotaInvalidoException e, HttpServletRequest request) {
        HttpStatus status = HttpStatus.CONFLICT;
        StandardError err = new StandardError(Instant.now(), status.value(), e.getClass().getSimpleName(), e.getMessage(), request.getRequestURI());
        return ResponseEntity.status(status).body(err);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<StandardError> handleBadCredentials(
            BadCredentialsException e,
            HttpServletRequest request) {

        HttpStatus status = HttpStatus.UNAUTHORIZED;

        StandardError err = new StandardError(
                Instant.now(),
                status.value(),
                "Credenciais inválidas",
                "Usuário ou senha inválidos.",
                request.getRequestURI()
        );

        return ResponseEntity.status(status).body(err);
    }
}