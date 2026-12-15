package com.example.planejadorfinanceiro.data.remote

import java.io.IOException

class GoogleSheetsHttpException(
    val codigoHttp: Int,
    val resposta: String
) : IOException("Erro na API Google: HTTP $codigoHttp") {

    val permiteNovaTentativa: Boolean
        get() = codigoHttp == 408 ||
                codigoHttp == 429 ||
                codigoHttp in 500..599
}