package com.example.planejadorfinanceiro.domain.repository

import com.example.planejadorfinanceiro.domain.model.ResultadoValidacaoPlanilha

interface GoogleSheetsRepository {

    suspend fun criarPlanilha(
        accessToken: String,
        titulo: String
    ): String

    suspend fun configurarCabecalhos(
        accessToken: String,
        spreadsheetId: String
    )

    suspend fun obterTituloPlanilha(
        accessToken: String,
        spreadsheetId: String
    ): String

    suspend fun validarEstruturaPlanilha(
        accessToken: String,
        spreadsheetId: String
    ): ResultadoValidacaoPlanilha

    suspend fun obterLinhasContas(
        accessToken: String,
        spreadsheetId: String
    ): List<List<String>>

    suspend fun obterLinhasMovimentacoes(
        accessToken: String,
        spreadsheetId: String
    ): List<List<String>>

}
