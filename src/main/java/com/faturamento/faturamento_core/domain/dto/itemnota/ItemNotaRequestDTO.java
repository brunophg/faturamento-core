package com.faturamento.faturamento_core.domain.dto.itemnota;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ItemNotaRequestDTO(
        @NotNull(message = "O id do produto é obrigatório.")
        Long produtoId,

        @NotNull(message = "A quantidade do item é obrigatória.")
        @Positive(message = "A quantidade do item deve ser maior que zero.")
        Integer quantidade
) {}
