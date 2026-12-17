package br.com.desafioplayer.obrigacoes.obrigacao;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import tools.jackson.databind.annotation.JsonDeserialize;

public record ObrigacaoDados(
        @NotBlank(message = "Informe o título da obrigação.")
        @Size(max = 150, message = "O título deve ter até 150 caracteres.")
        String titulo,
        @Size(max = 2000, message = "A descrição deve ter até 2000 caracteres.")
        String descricao,
        @NotNull(message = "Informe a empresa.")
        @Positive(message = "Selecione uma empresa válida.")
        Long empresaId,
        @NotNull(message = "Informe o responsável.")
        @Positive(message = "Selecione um responsável válido.")
        Long responsavelId,
        @JsonDeserialize(using = DataVencimentoDeserializer.class)
        LocalDate dataVencimento) {
}
