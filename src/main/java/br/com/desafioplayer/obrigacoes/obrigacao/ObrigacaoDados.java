package br.com.desafioplayer.obrigacoes.obrigacao;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ObrigacaoDados(
        @NotBlank(message = "Informe o título da obrigação.")
        @Size(max = 150, message = "O título deve ter até 150 caracteres.")
        String titulo,
        @Size(max = 2000, message = "A descrição deve ter até 2000 caracteres.")
        String descricao,
        @NotNull(message = "Informe a empresa.")
        @Positive(message = "Informe um ID de empresa válido.")
        Long empresaId,
        @NotNull(message = "Informe o responsável.")
        @Positive(message = "Informe um ID de responsável válido.")
        Long responsavelId) {
}
