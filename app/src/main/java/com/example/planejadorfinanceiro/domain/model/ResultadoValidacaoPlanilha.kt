package com.example.planejadorfinanceiro.domain.model

sealed interface ResultadoValidacaoPlanilha {

    data object Valida : ResultadoValidacaoPlanilha

    data class Invalida(
        val motivo: String
    ) : ResultadoValidacaoPlanilha
}