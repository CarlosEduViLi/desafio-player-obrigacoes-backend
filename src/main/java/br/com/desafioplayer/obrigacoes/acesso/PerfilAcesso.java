package br.com.desafioplayer.obrigacoes.acesso;

import br.com.desafioplayer.obrigacoes.erro.DadosInvalidosException;

public enum PerfilAcesso {
    ADMINISTRADOR,
    FUNCIONARIO,
    GESTOR_EMPRESA;

    void validarPerfilDeCadastro() {
        if (this == ADMINISTRADOR) {
            throw new DadosInvalidosException("Selecione Funcionário ou Gestor de empresa.");
        }
    }
}
