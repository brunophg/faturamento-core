package com.faturamento.faturamento_core.api.controller;

import com.faturamento.faturamento_core.api.exception.ResourceExceptionHandler;
import com.faturamento.faturamento_core.domain.dto.empresa.EmpresaResponseDTO;
import com.faturamento.faturamento_core.domain.exception.CnpjDuplicadoException;
import com.faturamento.faturamento_core.domain.exception.EmpresaNaoEncontradaException;
import com.faturamento.faturamento_core.domain.repository.UsuarioRepository;
import com.faturamento.faturamento_core.domain.service.EmpresaService;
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

import java.util.List;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = EmpresaController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(ResourceExceptionHandler.class)
class EmpresaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EmpresaService empresaService;

    @MockitoBean
    private TokenService tokenService;

    @MockitoBean
    private UsuarioRepository usuarioRepository;

    private EmpresaResponseDTO empresaResponse() {
        return new EmpresaResponseDTO(1L, "Empresa Teste LTDA", "12345678000199", "123456789", true);
    }

    @Test
    @DisplayName("GET /empresas: deve retornar 200 com página de empresas ativas")
    void deveListarEmpresasComSucesso() throws Exception {
        Page<EmpresaResponseDTO> page = new PageImpl<>(List.of(empresaResponse()), PageRequest.of(0, 20), 1);
        when(empresaService.listarTodos(any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/empresas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].cnpj").value("12345678000199"))
                .andExpect(jsonPath("$.content[0].inscricaoEstadual").value("123456789"))
                .andExpect(jsonPath("$.content[0].ativo").value(true));
    }

    @Test
    @DisplayName("GET /empresas/{id}: deve retornar 200 quando empresa existe")
    void deveBuscarEmpresaPorIdComSucesso() throws Exception {
        when(empresaService.buscarPorId(1L)).thenReturn(empresaResponse());

        mockMvc.perform(get("/empresas/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.razaoSocial").value("Empresa Teste LTDA"));
    }

    @Test
    @DisplayName("GET /empresas/{id}: deve retornar 404 quando empresa não existe")
    void deveRetornarNotFoundQuandoEmpresaNaoExiste() throws Exception {
        when(empresaService.buscarPorId(99L))
                .thenThrow(new EmpresaNaoEncontradaException("Não existe uma empresa cadastrada com o Id: 99"));

        mockMvc.perform(get("/empresas/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("EmpresaNaoEncontradaException"));
    }

    @Test
    @DisplayName("POST /empresas: deve retornar 201 com Location ao cadastrar empresa válida")
    void deveCadastrarEmpresaComSucesso() throws Exception {
        String json = """
                {
                    "razaoSocial": "Empresa Teste LTDA",
                    "cnpj": "12345678000199",
                    "inscricaoEstadual": "123456789"
                }
                """;
        when(empresaService.salvarEmpresa(any())).thenReturn(empresaResponse());

        mockMvc.perform(post("/empresas")
                        .contentType("application/json")
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/empresas/1")))
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @DisplayName("POST /empresas: deve retornar 400 quando CNPJ estiver fora do padrão de 14 dígitos")
    void deveRetornarBadRequestQuandoCnpjInvalido() throws Exception {
        String json = """
                {
                    "razaoSocial": "Empresa Teste LTDA",
                    "cnpj": "12.345.678/0001-99",
                    "inscricaoEstadual": "123456789"
                }
                """;

        mockMvc.perform(post("/empresas")
                        .contentType("application/json")
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Erro de Validação de Dados"));

        verify(empresaService, never()).salvarEmpresa(any());
    }

    @Test
    @DisplayName("POST /empresas: deve retornar 409 quando CNPJ já estiver cadastrado")
    void deveRetornarConflictQuandoCnpjDuplicado() throws Exception {
        String json = """
                {
                    "razaoSocial": "Empresa Teste LTDA",
                    "cnpj": "12345678000199",
                    "inscricaoEstadual": "123456789"
                }
                """;
        when(empresaService.salvarEmpresa(any()))
                .thenThrow(new CnpjDuplicadoException("Já existe uma empresa cadastrada com este CNPJ."));

        mockMvc.perform(post("/empresas")
                        .contentType("application/json")
                        .content(json))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("CnpjDuplicadoException"));
    }

    @Test
    @DisplayName("PUT /empresas/{id}: deve retornar 200 ao atualizar empresa")
    void deveAtualizarEmpresaComSucesso() throws Exception {
        String json = """
                {
                    "razaoSocial": "Empresa Atualizada LTDA",
                    "cnpj": "12345678000199",
                    "inscricaoEstadual": "987654321"
                }
                """;
        EmpresaResponseDTO atualizada = new EmpresaResponseDTO(1L, "Empresa Atualizada LTDA", "12345678000199", "987654321", true);
        when(empresaService.atualizarEmpresa(eq(1L), any())).thenReturn(atualizada);

        mockMvc.perform(put("/empresas/1")
                        .contentType("application/json")
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.razaoSocial").value("Empresa Atualizada LTDA"));
    }

    @Test
    @DisplayName("DELETE /empresas/{id}: deve retornar 204 ao inativar empresa")
    void deveInativarEmpresaComSucesso() throws Exception {
        mockMvc.perform(delete("/empresas/1"))
                .andExpect(status().isNoContent());

        verify(empresaService, times(1)).inativarEmpresa(1L);
    }

    @Test
    @DisplayName("PATCH /empresas/{id}/reativar: deve retornar 200 ao reativar empresa")
    void deveReativarEmpresaComSucesso() throws Exception {
        when(empresaService.reativarEmpresa(1L)).thenReturn(empresaResponse());

        mockMvc.perform(patch("/empresas/1/reativar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(true));
    }
}
