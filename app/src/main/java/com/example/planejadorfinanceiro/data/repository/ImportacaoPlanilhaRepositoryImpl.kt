package com.example.planejadorfinanceiro.data.repository

import androidx.room.withTransaction
import com.example.planejadorfinanceiro.data.local.FinanceiroDatabase
import com.example.planejadorfinanceiro.data.local.ContaEntity
import com.example.planejadorfinanceiro.data.local.MovimentacaoEntity
import com.example.planejadorfinanceiro.domain.model.*
import com.example.planejadorfinanceiro.domain.repository.ImportacaoPlanilhaRepository

class ImportacaoPlanilhaRepositoryImpl(
    private val database: FinanceiroDatabase
) : ImportacaoPlanilhaRepository {

    override suspend fun importar(
        contas: List<Conta>,
        movimentacoes: List<Movimentacao>
    ): ResultadoImportacaoPlanilha {

        return database.withTransaction {

            var contasImportadas = 0
            var movimentacoesImportadas = 0
            var registrosIgnorados = 0

            contas.forEach { conta ->

                val existente = database.contaDao()
                    .buscarPorUuid(conta.uuid)

                if (existente == null) {

                    database.contaDao().inserir(
                        ContaEntity(
                            uuid = conta.uuid,
                            descricao = conta.descricao,
                            valorCentavos = conta.valorCentavos,
                            vencimentoMillis = conta.vencimentoMillis,
                            situacao = conta.situacao.name,
                            criadaEmMillis = conta.criadaEmMillis,
                            atualizadaEmMillis = conta.atualizadaEmMillis,
                            statusSincronizacao = StatusSincronizacao.SINCRONIZADA.name,
                            versao = conta.versao
                        )
                    )

                    contasImportadas++
                } else {
                    registrosIgnorados++
                }
            }

            movimentacoes.forEach { movimentacao ->

                val existente = database.movimentacaoDao()
                    .buscarPorUuid(movimentacao.uuid)

                if (existente == null) {

                    database.movimentacaoDao().inserir(
                        MovimentacaoEntity(
                            uuid = movimentacao.uuid,
                            descricao = movimentacao.descricao,
                            valorCentavos = movimentacao.valorCentavos,
                            tipo = movimentacao.tipo.name,
                            dataMillis = movimentacao.dataMillis,
                            categoria = movimentacao.categoria,
                            criadaEmMillis = movimentacao.criadaEmMillis,
                            atualizadaEmMillis = movimentacao.atualizadaEmMillis,
                            statusSincronizacao = StatusSincronizacao.SINCRONIZADA.name,
                            versao = movimentacao.versao
                        )
                    )

                    movimentacoesImportadas++
                } else {
                    registrosIgnorados++
                }
            }

            ResultadoImportacaoPlanilha(
                contasImportadas = contasImportadas,
                movimentacoesImportadas = movimentacoesImportadas,
                registrosIgnorados = registrosIgnorados
            )
        }
    }
}