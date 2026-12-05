package com.faturamento.faturamento_core.api.controller;

import com.faturamento.faturamento_core.api.exception.ResourceExceptionHandler;
import com.faturamento.faturamento_core.domain.dto.produto.ProdutoResponseDTO;
import com.faturamento.faturamento_core.domain.exception.ProdutoDuplicadoException;
import com.faturamento.faturamento_core.domain.exception.ProdutoNaoEncontradoException;
import com.faturamento.faturamento_core.domain.repository.UsuarioRepository;
import com.faturamento.faturamento_core.domain.service.ProdutoService;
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
import java.util.List;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = ProdutoController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(ResourceExceptionHandler.class)
class ProdutoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProdutoService produtoService;

    @MockitoBean
    private TokenService tokenService;

    @MockitoBean
    private UsuarioRepository usuarioRepository;

    private ProdutoResponseDTO produtoResponse() {
        return new ProdutoResponseDTO(1L, "PROD-001", "Notebook", "Notebook 16GB", new BigDecimal("3500.00"), true);
    }

    @Test
    @DisplayName("GET /produtos: deve retornar 200 com página de produtos ativos")
    void deveListarProdutosComSucesso() throws Exception {
        Page<ProdutoResponseDTO> page = new PageImpl<>(List.of(produtoResponse()), PageRequest.of(0, 20), 1);
        when(produtoService.listarTodos(any(Pageable.class))).thenReturn(page);

        mockMvc.perform(get("/produtos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].codigo").value("PROD-001"))
                .andExpect(jsonPath("$.content[0].preco").value(3500.00));
    }

    @Test
    @DisplayName("GET /produtos/{id}: deve retornar 404 quando produto não existe")
    void deveRetornarNotFoundQuandoProdutoNaoExiste() throws Exception {
        when(produtoService.buscarPorId(99L))
                .thenThrow(new ProdutoNaoEncontradoException("Não existe um produto cadastrado com o Id: 99"));

        mockMvc.perform(get("/produtos/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("ProdutoNaoEncontradoException"));
    }

    @Test
    @DisplayName("GET /produtos/codigo/{codigo}: deve retornar 200 quando código existe")
    void deveBuscarProdutoPorCodigoComSucesso() throws Exception {
        when(produtoService.buscarPorCodigo("PROD-001")).thenReturn(produtoResponse());

        mockMvc.perform(get("/produtos/codigo/PROD-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Notebook"));
    }

    @Test
    @DisplayName("POST /produtos: deve retornar 201 com Location ao cadastrar produto válido")
    void deveCadastrarProdutoComSucesso() throws Exception {
        String json = """
                {
                    "codigo": "PROD-001",
                    "nome": "Notebook",
                    "descricao": "Notebook 16GB",
                    "preco": 3500.00
                }
                """;
        when(produtoService.adicionarProduto(any())).thenReturn(produtoResponse());

        mockMvc.perform(post("/produtos")
                        .contentType("application/json")
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/produtos/1")))
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    @DisplayName("POST /produtos: deve retornar 400 quando preço não for positivo")
    void deveRetornarBadRequestQuandoPrecoInvalido() throws Exception {
        String json = """
                {
                    "codigo": "PROD-001",
                    "nome": "Notebook",
                    "descricao": "Notebook 16GB",
                    "preco": 0
                }
                """;

        mockMvc.perform(post("/produtos")
                        .contentType("application/json")
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("O preço deve ser maior que zero"));

        verify(produtoService, never()).adicionarProduto(any());
    }

    @Test
    @DisplayName("POST /produtos: deve retornar 409 quando código já existir")
    void deveRetornarConflictQuandoCodigoDuplicado() throws Exception {
        String json = """
                {
                    "codigo": "PROD-001",
                    "nome": "Notebook",
                    "descricao": "Notebook 16GB",
                    "preco": 3500.00
                }
                """;
        when(produtoService.adicionarProduto(any()))
                .thenThrow(new ProdutoDuplicadoException("Ja existe um produto cadastrado com esse código: PROD-001"));

        mockMvc.perform(post("/produtos")
                        .contentType("application/json")
                        .content(json))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("ProdutoDuplicadoException"));
    }

    @Test
    @DisplayName("PUT /produtos/{id}: deve retornar 200 ao atualizar produto")
    void deveAtualizarProdutoComSucesso() throws Exception {
        String json = """
                {
                    "nome": "Notebook Pro",
                    "descricao": "Notebook 32GB",
                    "preco": 5000.00
                }
                """;
        ProdutoResponseDTO atualizado = new ProdutoResponseDTO(1L, "PROD-001", "Notebook Pro", "Notebook 32GB", new BigDecimal("5000.00"), true);
        when(produtoService.atualizarProduto(eq(1L), any())).thenReturn(atualizado);

        mockMvc.perform(put("/produtos/1")
                        .contentType("application/json")
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Notebook Pro"));
    }

    @Test
    @DisplayName("DELETE /produtos/{id}: deve retornar 204 ao inativar produto")
    void deveInativarProdutoComSucesso() throws Exception {
        mockMvc.perform(delete("/produtos/1"))
                .andExpect(status().isNoContent());

        verify(produtoService, times(1)).inativarProduto(1L);
    }

    @Test
    @DisplayName("PATCH /produtos/{id}/reativar: deve retornar 200 ao reativar produto")
    void deveReativarProdutoComSucesso() throws Exception {
        when(produtoService.reativarProduto(1L)).thenReturn(produtoResponse());

        mockMvc.perform(patch("/produtos/1/reativar"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(true));
    }
}
