package com.example.planejadorfinanceiro.data.repository

import android.net.Uri
import com.example.planejadorfinanceiro.data.remote.GoogleSheetsHttpClient
import com.example.planejadorfinanceiro.data.remote.GoogleSheetsSchema
import com.example.planejadorfinanceiro.domain.model.ResultadoValidacaoPlanilha
import com.example.planejadorfinanceiro.domain.repository.GoogleSheetsRepository
import org.json.JSONArray
import org.json.JSONObject

class GoogleSheetsRepositoryImpl(
    private val httpClient: GoogleSheetsHttpClient
) : GoogleSheetsRepository {

    override suspend fun obterTituloPlanilha(
        accessToken: String,
        spreadsheetId: String
    ): String {

        val resposta = httpClient.executar(
            url = "https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId?fields=properties.title",
            accessToken = accessToken
        )

        return JSONObject(resposta)
            .getJSONObject("properties")
            .getString("title")
    }

    override suspend fun validarEstruturaPlanilha(
        accessToken: String,
        spreadsheetId: String
    ): ResultadoValidacaoPlanilha {

        // 1. Consultar as abas existentes.
        val resposta = httpClient.executar(
            url = "https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId?fields=sheets(properties(title))",
            accessToken = accessToken
        )

        val abasJson = JSONObject(resposta)
            .optJSONArray("sheets")
            ?: return ResultadoValidacaoPlanilha.Invalida(
                "Não foi possível identificar as abas da planilha."
            )

        val nomesAbas = (0 until abasJson.length()).mapNotNull { indice ->
            abasJson.optJSONObject(indice)
                ?.optJSONObject("properties")
                ?.optString("title")
        }

        if (GoogleSheetsSchema.ABA_CONTAS !in nomesAbas) {
            return ResultadoValidacaoPlanilha.Invalida(
                "A aba Contas não foi encontrada."
            )
        }

        if (GoogleSheetsSchema.ABA_MOVIMENTACOES !in nomesAbas) {
            return ResultadoValidacaoPlanilha.Invalida(
                "A aba Movimentações não foi encontrada."
            )
        }

        // 2. Validar cabeçalhos de Contas.
        val cabecalhosContas = obterCabecalhos(
            accessToken = accessToken,
            spreadsheetId = spreadsheetId,
            range = "'Contas'!A1:H1"
        )

        if (cabecalhosContas != GoogleSheetsSchema.CABECALHO_CONTAS) {
            return ResultadoValidacaoPlanilha.Invalida(
                "Os cabeçalhos da aba Contas são incompatíveis."
            )
        }

        // 3. Validar cabeçalhos de Movimentações.
        val cabecalhosMovimentacoes = obterCabecalhos(
            accessToken = accessToken,
            spreadsheetId = spreadsheetId,
            range = "'Movimentações'!A1:I1"
        )

        if (
            cabecalhosMovimentacoes !=
            GoogleSheetsSchema.CABECALHO_MOVIMENTACOES
        ) {
            return ResultadoValidacaoPlanilha.Invalida(
                "Os cabeçalhos da aba Movimentações são incompatíveis."
            )
        }

        return ResultadoValidacaoPlanilha.Valida
    }

    override suspend fun obterLinhasContas(
        accessToken: String,
        spreadsheetId: String
    ): List<List<String>> {
        return obterLinhas(
            accessToken = accessToken,
            spreadsheetId = spreadsheetId,
            range = "'Contas'!A2:H",
            quantidadeColunas = 8
        )
    }

    override suspend fun obterLinhasMovimentacoes(
        accessToken: String,
        spreadsheetId: String
    ): List<List<String>> {
        return obterLinhas(
            accessToken = accessToken,
            spreadsheetId = spreadsheetId,
            range = "'Movimentações'!A2:I",
            quantidadeColunas = 9
        )
    }

    private suspend fun obterLinhas(
        accessToken: String,
        spreadsheetId: String,
        range: String,
        quantidadeColunas: Int
    ): List<List<String>> {

        val resposta = httpClient.executar(
            url = "https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId/values/${Uri.encode(range)}?valueRenderOption=UNFORMATTED_VALUE",
            accessToken = accessToken
        )

        val linhasJson = JSONObject(resposta)
            .optJSONArray("values")
            ?: return emptyList()

        return (0 until linhasJson.length()).map { indiceLinha ->

            val linhaJson = linhasJson.optJSONArray(indiceLinha)
                ?: throw IllegalStateException(
                    "Uma linha da planilha possui formato inválido."
                )

            (0 until quantidadeColunas).map { indiceColuna ->

                if (indiceColuna >= linhaJson.length()) {
                    ""
                } else {
                    when (val valor = linhaJson.get(indiceColuna)) {
                        JSONObject.NULL -> ""
                        is String -> valor
                        is Number -> valor.toString()
                        is Boolean -> valor.toString()
                        else -> throw IllegalStateException(
                            "Valor inesperado na planilha."
                        )
                    }
                }
            }
        }
    }

    private suspend fun obterCabecalhos(
        accessToken: String,
        spreadsheetId: String,
        range: String
    ): List<String> {

        val resposta = httpClient.executar(
            url = "https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId/values/${Uri.encode(range)}",
            accessToken = accessToken
        )

        val primeiraLinha = JSONObject(resposta)
            .optJSONArray("values")
            ?.optJSONArray(0)
            ?: return emptyList()

        return (0 until primeiraLinha.length()).map { indice ->
            primeiraLinha.optString(indice, "")
        }
    }

    override suspend fun configurarCabecalhos(
        accessToken: String,
        spreadsheetId: String
    ) {

        val dados = JSONArray().apply {
            put(
                criarEntradaCabecalho(
                    GoogleSheetsSchema.ABA_CONTAS,
                    GoogleSheetsSchema.CABECALHO_CONTAS
                )
            )

            put(
                criarEntradaCabecalho(
                    GoogleSheetsSchema.ABA_MOVIMENTACOES,
                    GoogleSheetsSchema.CABECALHO_MOVIMENTACOES
                )
            )
        }

        val corpo = JSONObject().apply {
            put("valueInputOption", "RAW")
            put("data", dados)
        }

        httpClient.executar(
            url = "https://sheets.googleapis.com/v4/spreadsheets/$spreadsheetId/values:batchUpdate",
            accessToken = accessToken,
            metodo = "POST",
            json = corpo.toString()
        )
    }

    private fun criarEntradaCabecalho(
        aba: String,
        cabecalhos: List<String>
    ): JSONObject {

        return JSONObject().apply {
            put("range", "'$aba'!A1")
            put("majorDimension", "ROWS")
            put(
                "values",
                JSONArray().put(JSONArray(cabecalhos))
            )
        }
    }

    override suspend fun criarPlanilha(
        accessToken: String,
        titulo: String
    ): String {

        val abas = JSONArray().apply {
            put(criarAba("Contas"))
            put(criarAba("Movimentações"))
        }

        val corpo = JSONObject().apply {
            put(
                "properties",
                JSONObject().apply {
                    put("title", titulo)
                }
            )

            put("sheets", abas)
        }

        val resposta = httpClient.executar(
            url = "https://sheets.googleapis.com/v4/spreadsheets",
            accessToken = accessToken,
            metodo = "POST",
            json = corpo.toString()
        )

        return JSONObject(resposta)
            .getString("spreadsheetId")
    }

    private fun criarAba(titulo: String): JSONObject {
        return JSONObject().apply {
            put(
                "properties",
                JSONObject().apply {
                    put("title", titulo)
                }
            )
        }
    }
}
