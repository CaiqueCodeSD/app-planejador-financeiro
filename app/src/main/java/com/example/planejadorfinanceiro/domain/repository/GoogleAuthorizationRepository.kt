package com.example.planejadorfinanceiro.domain.repository

import com.example.planejadorfinanceiro.domain.model.ResultadoSelecaoPlanilha
interface GoogleAuthorizationRepository {

    suspend fun obterAccessToken(): ResultadoAutorizacao

    suspend fun solicitarSelecaoPlanilha(): ResultadoSelecaoPlanilha

    suspend fun revogarAcesso()

}


sealed interface ResultadoAutorizacao {

    data class TokenDisponivel(
        val token: String
    ) : ResultadoAutorizacao

        data object RequerInteracao : ResultadoAutorizacao
}

