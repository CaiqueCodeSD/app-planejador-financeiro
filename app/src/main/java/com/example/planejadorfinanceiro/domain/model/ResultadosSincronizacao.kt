package com.example.planejadorfinanceiro.domain.model

sealed interface ResultadoSincronizacao {

    data class Concluida(
        val totalSincronizado: Int
    ) : ResultadoSincronizacao

    data object AutorizacaoNecessaria : ResultadoSincronizacao

    data class Falha(
        val mensagem: String,
        val tentarNovamente: Boolean
    ) : ResultadoSincronizacao
}
