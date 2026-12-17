package com.example.planejadorfinanceiro.domain.repository

import com.example.planejadorfinanceiro.domain.model.Aparencia
import kotlinx.coroutines.flow.Flow

interface PreferenciasRepository {

    val aparencia: Flow<Aparencia>

    suspend fun salvarAparencia(aparencia: Aparencia)
}
