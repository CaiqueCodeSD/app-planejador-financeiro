package com.example.planejadorfinanceiro.data.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.planejadorfinanceiro.domain.model.ResultadoSincronizacao
import com.example.planejadorfinanceiro.domain.repository.SincronizacaoRepository

class SincronizacaoWorker(
    appContext: Context,
    workerParams: WorkerParameters,
    private val sincronizacaoRepository: SincronizacaoRepository
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return when (val resultado = sincronizacaoRepository.sincronizar()) {

            is ResultadoSincronizacao.Concluida -> {
                Result.success()
            }

            ResultadoSincronizacao.AutorizacaoNecessaria -> {
                Result.failure()
            }

            is ResultadoSincronizacao.Falha -> {
                if (resultado.tentarNovamente) {
                    Result.retry()
                } else {
                    Result.failure()
                }
            }
        }
    }
}
