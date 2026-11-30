package com.example.planejadorfinanceiro.domain.repository

import com.example.planejadorfinanceiro.domain.model.Conta
import com.example.planejadorfinanceiro.domain.model.Movimentacao
import com.example.planejadorfinanceiro.domain.model.ResultadoImportacaoPlanilha

interface ImportacaoPlanilhaRepository {

    suspend fun importar(
        contas: List<Conta>,
        movimentacoes: List<Movimentacao>
    ): ResultadoImportacaoPlanilha
}