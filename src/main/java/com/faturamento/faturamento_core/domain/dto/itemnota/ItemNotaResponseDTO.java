package com.faturamento.faturamento_core.domain.dto.itemnota;

import com.faturamento.faturamento_core.domain.model.ItemNota;
import com.faturamento.faturamento_core.domain.model.Produto;

import java.math.BigDecimal;

public record ItemNotaResponseDTO(
        Long id,
        Long produtoId,
        String codigoProduto,
        String nomeProduto,
        Integer quantidade,
        BigDecimal valorUnitario
) {
    public static ItemNotaResponseDTO fromEntity(ItemNota item) {
        Produto produto = item.getProduto();
        return new ItemNotaResponseDTO(
                item.getId(),
                produto != null ? produto.getId() : null,
                produto != null ? produto.getCodigo() : null,
                produto != null ? produto.getNome() : null,
                item.getQuantidade(),
                item.getValorUnitario()
        );
    }
}
