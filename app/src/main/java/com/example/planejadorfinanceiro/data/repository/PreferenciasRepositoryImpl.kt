package com.example.planejadorfinanceiro.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.planejadorfinanceiro.domain.model.Aparencia
import com.example.planejadorfinanceiro.domain.repository.PreferenciasRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class PreferenciasRepositoryImpl(
    private val dataStore: DataStore<Preferences>
) : PreferenciasRepository {

    companion object {
        private val CHAVE_APARENCIA = stringPreferencesKey("aparencia")
    }

    override val aparencia: Flow<Aparencia> =
        dataStore.data.map { preferencias ->
            val valorSalvo = preferencias[CHAVE_APARENCIA]

            runCatching {
                valorSalvo?.let(Aparencia::valueOf)
            }.getOrNull() ?: Aparencia.SISTEMA
        }

    override suspend fun salvarAparencia(aparencia: Aparencia) {
        dataStore.edit { preferencias ->
            preferencias[CHAVE_APARENCIA] = aparencia.name
        }
    }
}
