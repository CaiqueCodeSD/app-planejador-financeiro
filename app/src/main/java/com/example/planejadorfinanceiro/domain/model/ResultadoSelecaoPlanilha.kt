package com.example.planejadorfinanceiro.domain.model

sealed interface ResultadoSelecaoPlanilha {

    data class RequerInteracao(
        val pendingIntent: android.app.PendingIntent
    ) : ResultadoSelecaoPlanilha

    data class SelecaoConcluida(
        val accessToken: String,
        val spreadsheetIds: List<String>
    ) : ResultadoSelecaoPlanilha

    data object Cancelada : ResultadoSelecaoPlanilha
}
