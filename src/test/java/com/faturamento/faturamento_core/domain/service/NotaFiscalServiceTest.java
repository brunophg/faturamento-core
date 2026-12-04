package com.faturamento.faturamento_core.domain.service;

import com.faturamento.faturamento_core.domain.dto.itemnota.ItemNotaRequestDTO;
import com.faturamento.faturamento_core.domain.dto.notafiscal.NotaFiscalRequestDTO;
import com.faturamento.faturamento_core.domain.dto.notafiscal.NotaFiscalResponseDTO;
import com.faturamento.faturamento_core.domain.enums.StatusNota;
import com.faturamento.faturamento_core.domain.exception.*;
import com.faturamento.faturamento_core.domain.model.Empresa;
import com.faturamento.faturamento_core.domain.model.NotaFiscal;
import com.faturamento.faturamento_core.domain.model.Produto;
import com.faturamento.faturamento_core.domain.repository.EmpresaRepository;
import com.faturamento.faturamento_core.domain.repository.NotaFiscalRepository;
import com.faturamento.faturamento_core.domain.repository.ProdutoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotaFiscalServiceTest {

    @Mock
    private NotaFiscalRepository notaFiscalRepository;
    @Mock
    private EmpresaRepository empresaRepository;
    @Mock
    private ProdutoRepository produtoRepository;

    @InjectMocks
    private NotaFiscalService notaFiscalService;

    private Empresa empresaAtiva() {
        Empresa empresa = new Empresa();
        empresa.setId(1L);
        empresa.setCnpj("12345678000199");
        empresa.setAtivo(true);
        return empresa;
    }

    private Produto produtoAtivo(Long id, String preco) {
        Produto produto = new Produto();
        produto.setId(id);
        produto.setCodigo("PROD-" + id);
        produto.setNome("Produto " + id);
        produto.setPreco(new BigDecimal(preco));
        produto.setAtivo(true);
        return produto;
    }

    //  emitirNota: caminho feliz

    @Test
    @DisplayName("Deve emitir nota com sucesso usando o preço oficial do banco e calcular 23% de impostos")
    void deveEmitirNotaComSucessoECalcularImpostos() {
        Empresa empresaMock = empresaAtiva();
        Produto produtoMock = produtoAtivo(10L, "100.00");

        ItemNotaRequestDTO itemRequest = new ItemNotaRequestDTO(10L, 2);
        NotaFiscalRequestDTO request = new NotaFiscalRequestDTO(12345L, LocalDateTime.now(), 1L, List.of(itemRequest));

        when(empresaRepository.findByIdAndAtivoTrue(1L)).thenReturn(Optional.of(empresaMock));
        when(notaFiscalRepository.existsByNumeroNotaAndEmpresaEmissoraId(12345L, 1L)).thenReturn(false);
        when(produtoRepository.findByIdAndAtivoTrue(10L)).thenReturn(Optional.of(produtoMock));
        when(notaFiscalRepository.save(any(NotaFiscal.class))).thenAnswer(invocation -> invocation.getArgument(0));

        NotaFiscalResponseDTO response = notaFiscalService.emitirNota(request);

        assertNotNull(response);
        assertEquals(StatusNota.PROCESSANDO.name(), response.status());
        assertEquals(1, response.itens().size());
        // 100.00 (preço real) * 2 = 200.00 bruto; -23% de imposto = 154.00 líquido
        assertEquals(new BigDecimal("154.00"), response.valorTotal());
        assertEquals(new BigDecimal("100.00"), response.itens().get(0).valorUnitario());
        assertEquals(10L, response.itens().get(0).produtoId());
        assertEquals("PROD-10", response.itens().get(0).codigoProduto());
        assertEquals("Produto 10", response.itens().get(0).nomeProduto());
        verify(notaFiscalRepository, times(1)).save(any(NotaFiscal.class));
    }

    @Test
    @DisplayName("Deve somar corretamente o valor líquido de múltiplos itens de produtos diferentes")
    void deveCalcularValorTotalComMultiplosItens() {
        Empresa empresaMock = empresaAtiva();
        Produto produtoA = produtoAtivo(10L, "100.00"); // 3x => bruto 300.00 -> líquido 231.00
        Produto produtoB = produtoAtivo(20L, "50.00");  // 1x => bruto 50.00  -> líquido 38.50

        ItemNotaRequestDTO itemA = new ItemNotaRequestDTO(10L, 3);
        ItemNotaRequestDTO itemB = new ItemNotaRequestDTO(20L, 1);
        NotaFiscalRequestDTO request = new NotaFiscalRequestDTO(12346L, LocalDateTime.now(), 1L, List.of(itemA, itemB));

        when(empresaRepository.findByIdAndAtivoTrue(1L)).thenReturn(Optional.of(empresaMock));
        when(notaFiscalRepository.existsByNumeroNotaAndEmpresaEmissoraId(12346L, 1L)).thenReturn(false);
        when(produtoRepository.findByIdAndAtivoTrue(10L)).thenReturn(Optional.of(produtoA));
        when(produtoRepository.findByIdAndAtivoTrue(20L)).thenReturn(Optional.of(produtoB));
        when(notaFiscalRepository.save(any(NotaFiscal.class))).thenAnswer(invocation -> invocation.getArgument(0));

        NotaFiscalResponseDTO response = notaFiscalService.emitirNota(request);

        assertEquals(2, response.itens().size());
        assertEquals(new BigDecimal("269.50"), response.valorTotal()); // 231.00 + 38.50
    }

    // ---------- emitirNota: empresa ----------

    @Test
    @DisplayName("Deve lançar EmpresaNaoEncontradaException quando a empresa não existe ou está inativa")
    void deveLancarExcecaoQuandoEmpresaNaoEncontrada() {
        NotaFiscalRequestDTO request = new NotaFiscalRequestDTO(12345L, LocalDateTime.now(), 999L, List.of());

        when(empresaRepository.findByIdAndAtivoTrue(999L)).thenReturn(Optional.empty());

        assertThrows(EmpresaNaoEncontradaException.class, () -> notaFiscalService.emitirNota(request));

        // Nada além da busca da empresa deveria ter sido chamado
        verify(notaFiscalRepository, never()).existsByNumeroNotaAndEmpresaEmissoraId(anyLong(), anyLong());
        verify(notaFiscalRepository, never()).save(any());
    }

    //  emitirNota: RN CNPJ

    @Test
    @DisplayName("RN1: deve lançar CnpjInvalidoException quando o CNPJ da empresa é nulo")
    void deveLancarExcecaoQuandoCnpjNulo() {
        Empresa empresaMock = empresaAtiva();
        empresaMock.setCnpj(null);

        NotaFiscalRequestDTO request = new NotaFiscalRequestDTO(12345L, LocalDateTime.now(), 1L, List.of());
        when(empresaRepository.findByIdAndAtivoTrue(1L)).thenReturn(Optional.of(empresaMock));

        assertThrows(CnpjInvalidoException.class, () -> notaFiscalService.emitirNota(request));
        verify(notaFiscalRepository, never()).save(any());
    }

    @Test
    @DisplayName("RN1: deve lançar CnpjInvalidoException quando o CNPJ está formatado com máscara em vez de só dígitos")
    void deveLancarExcecaoQuandoCnpjComMascara() {
        Empresa empresaMock = empresaAtiva();
        empresaMock.setCnpj("12.345.678/0001-99"); // formato inválido para a regra ^\d{14}$

        NotaFiscalRequestDTO request = new NotaFiscalRequestDTO(12345L, LocalDateTime.now(), 1L, List.of());
        when(empresaRepository.findByIdAndAtivoTrue(1L)).thenReturn(Optional.of(empresaMock));

        assertThrows(CnpjInvalidoException.class, () -> notaFiscalService.emitirNota(request));
    }

    // emitirNota: RN2 duplicidade

    @Test
    @DisplayName("RN2: deve lançar NotaFiscalDuplicadaException quando já existe nota com esse número para a empresa")
    void deveLancarExcecaoQuandoNotaDuplicada() {
        Empresa empresaMock = empresaAtiva();
        NotaFiscalRequestDTO request = new NotaFiscalRequestDTO(12345L, LocalDateTime.now(), 1L, List.of());

        when(empresaRepository.findByIdAndAtivoTrue(1L)).thenReturn(Optional.of(empresaMock));
        when(notaFiscalRepository.existsByNumeroNotaAndEmpresaEmissoraId(12345L, 1L)).thenReturn(true);

        assertThrows(NotaFiscalDuplicadaException.class, () -> notaFiscalService.emitirNota(request));

        // A validação de duplicidade acontece ANTES do loop de itens: produtoRepository nunca deve ser chamado
        verify(produtoRepository, never()).findByIdAndAtivoTrue(any());
        verify(notaFiscalRepository, never()).save(any());
    }

    //  emitirNota: produto

    @Test
    @DisplayName("Deve lançar ProdutoNaoEncontradoException quando um item referencia produto inexistente ou inativo")
    void deveLancarExcecaoQuandoProdutoNaoEncontrado() {
        Empresa empresaMock = empresaAtiva();
        ItemNotaRequestDTO itemRequest = new ItemNotaRequestDTO(999L, 1);
        NotaFiscalRequestDTO request = new NotaFiscalRequestDTO(12345L, LocalDateTime.now(), 1L, List.of(itemRequest));

        when(empresaRepository.findByIdAndAtivoTrue(1L)).thenReturn(Optional.of(empresaMock));
        when(notaFiscalRepository.existsByNumeroNotaAndEmpresaEmissoraId(12345L, 1L)).thenReturn(false);
        when(produtoRepository.findByIdAndAtivoTrue(999L)).thenReturn(Optional.empty());

        assertThrows(ProdutoNaoEncontradoException.class, () -> notaFiscalService.emitirNota(request));
        verify(notaFiscalRepository, never()).save(any());
    }


    @Test
    @DisplayName("concluirEmissao: deve mudar o status de PROCESSANDO para EMITIDA")
    void deveConcluirEmissaoQuandoStatusForProcessando() {
        NotaFiscal nota = new NotaFiscal();
        nota.setId(1L);
        nota.setStatus(StatusNota.PROCESSANDO);
        nota.setEmpresaEmissora(empresaAtiva());
        nota.setValorTotal(new BigDecimal("100.00"));

        when(notaFiscalRepository.findById(1L)).thenReturn(Optional.of(nota));

        NotaFiscalResponseDTO response = notaFiscalService.concluirEmissao(1L);

        assertEquals(StatusNota.EMITIDA.name(), response.status());
    }

    @Test
    @DisplayName("concluirEmissao: deve lançar StatusNotaInvalidoException se a nota não estiver PROCESSANDO")
    void deveLancarExcecaoAoConcluirNotaQueNaoEstaProcessando() {
        NotaFiscal nota = new NotaFiscal();
        nota.setId(1L);
        nota.setStatus(StatusNota.EMITIDA); // já foi emitida antes

        when(notaFiscalRepository.findById(1L)).thenReturn(Optional.of(nota));

        assertThrows(StatusNotaInvalidoException.class, () -> notaFiscalService.concluirEmissao(1L));
    }

    @Test
    @DisplayName("concluirEmissao: deve lançar NotaFiscalNaoEncontradaException se o id não existir")
    void deveLancarExcecaoAoConcluirNotaInexistente() {
        when(notaFiscalRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(NotaFiscalNaoEncontradaException.class, () -> notaFiscalService.concluirEmissao(999L));
    }


    @Test
    @DisplayName("cancelar: deve mudar o status para CANCELADA quando a nota não estiver cancelada ainda")
    void deveCancelarNotaComSucesso() {
        NotaFiscal nota = new NotaFiscal();
        nota.setId(1L);
        nota.setStatus(StatusNota.PROCESSANDO);
        nota.setEmpresaEmissora(empresaAtiva());
        nota.setValorTotal(new BigDecimal("100.00"));

        when(notaFiscalRepository.findById(1L)).thenReturn(Optional.of(nota));

        NotaFiscalResponseDTO response = notaFiscalService.cancelar(1L);

        assertEquals(StatusNota.CANCELADA.name(), response.status());
    }

    @Test
    @DisplayName("cancelar: deve lançar exceção ao tentar cancelar uma nota já cancelada")
    void deveLancarExcecaoAoCancelarNotaJaCancelada() {
        NotaFiscal nota = new NotaFiscal();
        nota.setId(1L);
        nota.setStatus(StatusNota.CANCELADA);

        when(notaFiscalRepository.findById(1L)).thenReturn(Optional.of(nota));

        assertThrows(StatusNotaInvalidoException.class, () -> notaFiscalService.cancelar(1L));
    }

    @Test
    void deveLancarExcecaoAoBuscarPorEmpresaInexistente() {
        Pageable pageable = PageRequest.of(0,10);
        long empresaId = 999;

        assertThrows(EmpresaNaoEncontradaException.class, () -> notaFiscalService.buscarPorEmpresa(pageable, empresaId));
        verify(notaFiscalRepository, never()).findByEmpresaEmissoraId(any(), anyLong());
    }

    @Test
    @DisplayName("buscarPorEmpresa: deve retornar a página de notas mapeadas quando a empresa existe")
    void deveRetornarNotasPorEmpresaComSucesso() {
        Pageable pageable = PageRequest.of(0, 10);
        long empresaId = 1L;
        long numeroNota = 2321L;
        BigDecimal valorTotal = new BigDecimal("2000.00");

        NotaFiscal nota = new NotaFiscal();
        nota.setId(1L);
        nota.setNumeroNota(numeroNota);
        nota.setStatus(StatusNota.PROCESSANDO);
        nota.setValorTotal(valorTotal);
        nota.setEmpresaEmissora(empresaAtiva());

        Page<NotaFiscal> paginaMock = new PageImpl<>(List.of(nota), pageable, 1);

        when(empresaRepository.existsById(empresaId)).thenReturn(true);
        when(notaFiscalRepository.findByEmpresaEmissoraId(pageable, empresaId)).thenReturn(paginaMock);

        Page<NotaFiscalResponseDTO> resultado = notaFiscalService.buscarPorEmpresa(pageable, empresaId);

        assertEquals(1, resultado.getContent().size());
        assertEquals(numeroNota, resultado.getContent().get(0).numeroNota());
        assertEquals(valorTotal, resultado.getContent().get(0).valorTotal());
        verify(notaFiscalRepository, times(1)).findByEmpresaEmissoraId(pageable, empresaId);
    }

    @Test
    @DisplayName("buscarPorId: deve retornar a nota fiscal quando o id existe")
    void deveBuscarNotaPorIdComSucesso() {
        NotaFiscal nota = new NotaFiscal();
        nota.setId(1L);
        nota.setNumeroNota(500L);
        nota.setStatus(StatusNota.EMITIDA);
        nota.setValorTotal(new BigDecimal("770.00"));
        nota.setEmpresaEmissora(empresaAtiva());

        when(notaFiscalRepository.findById(1L)).thenReturn(Optional.of(nota));

        NotaFiscalResponseDTO response = notaFiscalService.buscarPorId(1L);

        assertEquals(1L, response.id());
        assertEquals(500L, response.numeroNota());
        assertEquals(StatusNota.EMITIDA.name(), response.status());
    }

    @Test
    @DisplayName("buscarPorId: deve lançar NotaFiscalNaoEncontradaException quando o id não existe")
    void deveLancarExcecaoAoBuscarNotaPorIdInexistente() {
        when(notaFiscalRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(NotaFiscalNaoEncontradaException.class, () -> notaFiscalService.buscarPorId(999L));
    }

    @Test
    @DisplayName("listarTodas: deve listar todas as notas paginadas quando status não for informado")
    void deveListarTodasAsNotasSemFiltroDeStatus() {
        Pageable pageable = PageRequest.of(0, 10);
        NotaFiscal nota = new NotaFiscal();
        nota.setId(1L);
        nota.setNumeroNota(1001L);
        nota.setStatus(StatusNota.PROCESSANDO);
        nota.setValorTotal(new BigDecimal("154.00"));
        nota.setEmpresaEmissora(empresaAtiva());

        Page<NotaFiscal> paginaMock = new PageImpl<>(List.of(nota), pageable, 1);
        when(notaFiscalRepository.findAll(pageable)).thenReturn(paginaMock);

        Page<NotaFiscalResponseDTO> resultado = notaFiscalService.listarTodas(pageable, null);

        assertEquals(1, resultado.getContent().size());
        assertEquals(1001L, resultado.getContent().get(0).numeroNota());
        verify(notaFiscalRepository, times(1)).findAll(pageable);
        verify(notaFiscalRepository, never()).findByStatus(any(), any());
    }

    @Test
    @DisplayName("listarTodas: deve filtrar notas por status quando o parâmetro status for informado")
    void deveListarNotasFiltradasPorStatus() {
        Pageable pageable = PageRequest.of(0, 10);
        NotaFiscal nota = new NotaFiscal();
        nota.setId(2L);
        nota.setNumeroNota(1002L);
        nota.setStatus(StatusNota.EMITIDA);
        nota.setValorTotal(new BigDecimal("308.00"));
        nota.setEmpresaEmissora(empresaAtiva());

        Page<NotaFiscal> paginaMock = new PageImpl<>(List.of(nota), pageable, 1);
        when(notaFiscalRepository.findByStatus(StatusNota.EMITIDA, pageable)).thenReturn(paginaMock);

        Page<NotaFiscalResponseDTO> resultado = notaFiscalService.listarTodas(pageable, StatusNota.EMITIDA);

        assertEquals(1, resultado.getContent().size());
        assertEquals(StatusNota.EMITIDA.name(), resultado.getContent().get(0).status());
        verify(notaFiscalRepository, times(1)).findByStatus(StatusNota.EMITIDA, pageable);
        verify(notaFiscalRepository, never()).findAll(any(Pageable.class));
    }
}