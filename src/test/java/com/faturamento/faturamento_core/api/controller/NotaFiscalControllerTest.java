package com.faturamento.faturamento_core.api.controller;

import com.faturamento.faturamento_core.api.exception.ResourceExceptionHandler;
import com.faturamento.faturamento_core.domain.dto.itemnota.ItemNotaResponseDTO;
import com.faturamento.faturamento_core.domain.dto.notafiscal.NotaFiscalResponseDTO;
import com.faturamento.faturamento_core.domain.enums.StatusNota;
import com.faturamento.faturamento_core.domain.exception.NotaFiscalDuplicadaException;
import com.faturamento.faturamento_core.domain.exception.NotaFiscalNaoEncontradaException;
import com.faturamento.faturamento_core.domain.exception.StatusNotaInvalidoException;
import com.faturamento.faturamento_core.domain.repository.UsuarioRepository;
import com.faturamento.faturamento_core.domain.service.NotaFiscalService;
import com.faturamento.faturamento_core.domain.service.TokenService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = NotaFiscalController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(ResourceExceptionHandler.class)
class NotaFiscalControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private NotaFiscalService notaFiscalService;

    @MockitoBean
    private TokenService tokenService;

    @MockitoBean
    private UsuarioRepository usuarioRepository;

    private NotaFiscalResponseDTO notaResponse(StatusNota status) {
        ItemNotaResponseDTO item = new ItemNotaResponseDTO(10L, 1L, "PROD-001", "Notebook", 2, new BigDecimal("100.00"));
        return new NotaFiscalResponseDTO(
                1L,
                12345L,
                LocalDateTime.of(2026, 12, 4, 15, 0),
                new BigDecimal("154.00"),
                status.name(),
                1L,
                List.of(item)
        );
    }

    @Test
    @DisplayName("GET /notas: deve listar todas as notas sem filtro de status")
    void deveListarTodasNotasSemFiltro() throws Exception {
        Page<NotaFiscalResponseDTO> page = new PageImpl<>(List.of(notaResponse(StatusNota.PROCESSANDO)), PageRequest.of(0, 20), 1);
        when(notaFiscalService.listarTodas(any(Pageable.class), isNull())).thenReturn(page);

        mockMvc.perform(get("/notas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].numeroNota").value(12345))
                .andExpect(jsonPath("$.content[0].itens[0].codigoProduto").value("PROD-001"));
    }

    @Test
    @DisplayName("GET /notas?status=EMITIDA: deve repassar filtro de status ao service")
    void deveListarNotasFiltradasPorStatus() throws Exception {
        Page<NotaFiscalResponseDTO> page = new PageImpl<>(List.of(notaResponse(StatusNota.EMITIDA)), PageRequest.of(0, 20), 1);
        when(notaFiscalService.listarTodas(any(Pageable.class), eq(StatusNota.EMITIDA))).thenReturn(page);

        mockMvc.perform(get("/notas").param("status", "EMITIDA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].status").value("EMITIDA"));
    }

    @Test
    @DisplayName("GET /notas/{id}: deve retornar 200 quando nota existe")
    void deveBuscarNotaPorIdComSucesso() throws Exception {
        when(notaFiscalService.buscarPorId(1L)).thenReturn(notaResponse(StatusNota.PROCESSANDO));

        mockMvc.perform(get("/notas/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.valorTotal").value(154.00));
    }

    @Test
    @DisplayName("GET /notas/{id}: deve retornar 404 quando nota não existe")
    void deveRetornarNotFoundQuandoNotaNaoExiste() throws Exception {
        when(notaFiscalService.buscarPorId(99L))
                .thenThrow(new NotaFiscalNaoEncontradaException("Nota Fiscal não encontrada com este Id: 99"));

        mockMvc.perform(get("/notas/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("NotaFiscalNaoEncontradaException"));
    }

    @Test
    @DisplayName("GET /notas/empresa/{empresaId}: deve retornar 200 com notas da empresa")
    void deveListarNotasPorEmpresaComSucesso() throws Exception {
        Page<NotaFiscalResponseDTO> page = new PageImpl<>(List.of(notaResponse(StatusNota.EMITIDA)), PageRequest.of(0, 20), 1);
        when(notaFiscalService.buscarPorEmpresa(any(Pageable.class), eq(1L))).thenReturn(page);

        mockMvc.perform(get("/notas/empresa/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].empresaId").value(1));
    }

    @Test
    @DisplayName("POST /notas: deve retornar 201 com Location ao emitir nota válida")
    void deveEmitirNotaComSucesso() throws Exception {
        String json = """
                {
                    "numeroNota": 12345,
                    "dataEmissao": "2026-12-04T15:00:00",
                    "empresaId": 1,
                    "itens": [
                        { "produtoId": 1, "quantidade": 2 }
                    ]
                }
                """;
        when(notaFiscalService.emitirNota(any())).thenReturn(notaResponse(StatusNota.PROCESSANDO));

        mockMvc.perform(post("/notas")
                        .contentType("application/json")
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/notas/1")))
                .andExpect(jsonPath("$.status").value("PROCESSANDO"));
    }

    @Test
    @DisplayName("POST /notas: deve retornar 400 quando item tiver quantidade inválida (<= 0)")
    void deveRetornarBadRequestQuandoQuantidadeItemInvalida() throws Exception {
        String json = """
                {
                    "numeroNota": 12345,
                    "dataEmissao": "2026-12-04T15:00:00",
                    "empresaId": 1,
                    "itens": [
                        { "produtoId": 1, "quantidade": 0 }
                    ]
                }
                """;

        mockMvc.perform(post("/notas")
                        .contentType("application/json")
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("A quantidade do item deve ser maior que zero."));

        verify(notaFiscalService, never()).emitirNota(any());
    }

    @Test
    @DisplayName("POST /notas: deve retornar 409 quando nota já foi emitida para a empresa")
    void deveRetornarConflictQuandoNotaDuplicada() throws Exception {
        String json = """
                {
                    "numeroNota": 12345,
                    "dataEmissao": "2026-12-04T15:00:00",
                    "empresaId": 1,
                    "itens": [
                        { "produtoId": 1, "quantidade": 2 }
                    ]
                }
                """;
        when(notaFiscalService.emitirNota(any()))
                .thenThrow(new NotaFiscalDuplicadaException("A nota fiscal número 12345 já foi emitida para esta empresa."));

        mockMvc.perform(post("/notas")
                        .contentType("application/json")
                        .content(json))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("NotaFiscalDuplicadaException"));
    }

    @Test
    @DisplayName("PATCH /notas/{id}/emitir: deve retornar 200 ao concluir emissão")
    void deveConcluirEmissaoComSucesso() throws Exception {
        when(notaFiscalService.concluirEmissao(1L)).thenReturn(notaResponse(StatusNota.EMITIDA));

        mockMvc.perform(patch("/notas/1/emitir"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EMITIDA"));
    }

    @Test
    @DisplayName("PATCH /notas/{id}/emitir: deve retornar 409 quando transição de status for inválida")
    void deveRetornarConflictQuandoStatusInvalido() throws Exception {
        when(notaFiscalService.concluirEmissao(1L))
                .thenThrow(new StatusNotaInvalidoException("Apenas notas com status PROCESSANDO podem ser emitidas."));

        mockMvc.perform(patch("/notas/1/emitir"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("StatusNotaInvalidoException"));
    }

    @Test
    @DisplayName("PATCH /notas/{id}/cancelar: deve retornar 200 ao cancelar nota")
    void deveCancelarNotaComSucesso() throws Exception {
        when(notaFiscalService.cancelar(1L)).thenReturn(notaResponse(StatusNota.CANCELADA));

        mockMvc.perform(patch("/notas/1/cancelar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELADA"));
    }
}
