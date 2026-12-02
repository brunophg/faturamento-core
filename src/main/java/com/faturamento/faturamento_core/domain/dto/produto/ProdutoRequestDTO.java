package com.faturamento.faturamento_core.domain.dto.produto;

import com.faturamento.faturamento_core.domain.model.Produto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record ProdutoRequestDTO(

        @NotBlank(message = "O código do produto é obrigatório")
        String codigo,

        @NotBlank(message = "O nome do produto é obrigatório")
        String nome,

        String descricao,

        @NotNull(message = "O preço é obrigatório")
        @Positive(message = "O preço deve ser maior que zero")
        BigDecimal preco
) {
    public Produto toEntity() {
        Produto produto = new Produto();
        produto.setCodigo(this.codigo);
        produto.setNome(this.nome);
        produto.setDescricao(this.descricao);
        produto.setPreco(this.preco);
        return produto;
    }
}
