package com.example.planejadorfinanceiro.domain.model

data class ResultadoImportacaoPlanilha(
    val contasImportadas: Int,
    val movimentacoesImportadas: Int,
    val registrosIgnorados: Int
)