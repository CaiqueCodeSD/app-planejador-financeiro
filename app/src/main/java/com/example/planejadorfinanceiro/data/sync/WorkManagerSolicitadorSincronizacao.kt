package com.example.planejadorfinanceiro.data.sync

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.planejadorfinanceiro.domain.repository.SolicitadorSincronizacao

class WorkManagerSolicitadorSincronizacao(
    context: Context
) : SolicitadorSincronizacao {

    private val workManager = WorkManager.getInstance(context)

    override fun solicitarSincronizacao() {
        val restricoes = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val requisicao = OneTimeWorkRequestBuilder<SincronizacaoWorker>()
            .setConstraints(restricoes)
            .build()

        workManager.enqueueUniqueWork(
            NOME_TRABALHO,
            ExistingWorkPolicy.APPEND_OR_REPLACE,
            requisicao
        )
    }

    companion object {
        private const val NOME_TRABALHO = "sincronizacao_google_sheets"
    }
}
