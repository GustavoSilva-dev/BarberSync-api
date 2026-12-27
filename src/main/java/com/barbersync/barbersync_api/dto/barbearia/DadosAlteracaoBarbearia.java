package com.barbersync.barbersync_api.dto.barbearia;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;

public record DadosAlteracaoBarbearia(
        String nome,

        String cnpj,

        String logoUrl,

        @Valid
        DadosContato contato,

        @Valid
        DadosEndereco endereco,

        String timezone,

        @Min(value = 0, message = "O tempo de antecedência de cancelamento não pode ser negativo.")
        Integer tempoAntecedenciaCancelamento,

        @Min(value = 5, message = "O intervalo mínimo de slot deve ser de pelo menos 5 minutos.")
        Integer intervaloSlotMin
) {
}
