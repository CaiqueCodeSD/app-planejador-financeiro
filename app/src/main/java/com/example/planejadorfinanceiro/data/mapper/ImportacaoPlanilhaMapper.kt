package com.example.planejadorfinanceiro.data.mapper

import com.example.planejadorfinanceiro.domain.model.Conta
import com.example.planejadorfinanceiro.domain.model.SituacaoConta
import com.example.planejadorfinanceiro.domain.model.StatusSincronizacao
import com.example.planejadorfinanceiro.domain.model.Movimentacao
import com.example.planejadorfinanceiro.domain.model.TipoMovimentacao

object ImportacaoPlanilhaMapper {
    fun mapearContas(
        linhas: List<List<String>>
    ): List<Conta> {

        return linhas.mapIndexedNotNull { indice, colunas ->

            if (colunas.all { it.isBlank() }) {
                return@mapIndexedNotNull null
            }

            require(colunas.size == 8) {
                "Quantidade de colunas inválida na linha ${indice + 2} da aba Contas."
            }

            Conta(
                uuid = colunas[0],
                descricao = colunas[1],
                valorCentavos = colunas[2].toLong(),
                vencimentoMillis = colunas[3].toLong(),
                situacao = SituacaoConta.valueOf(colunas[4]),
                criadaEmMillis = colunas[5].toLong(),
                atualizadaEmMillis = colunas[6].toLong(),
                versao = colunas[7].toLong(),
                statusSincronizacao = StatusSincronizacao.SINCRONIZADA
            )
        }
    }

    fun mapearMovimentacoes(
        linhas: List<List<String>>
    ): List<Movimentacao> {

        return linhas.mapIndexedNotNull { indice, colunas ->

            if (colunas.all { it.isBlank() }) {
                return@mapIndexedNotNull null
            }

            require(colunas.size == 9) {
                "Quantidade de colunas inválida na linha ${indice + 2} da aba Movimentações."
            }

            Movimentacao(
                uuid = colunas[0],
                descricao = colunas[1],
                valorCentavos = colunas[2].toLong(),
                tipo = TipoMovimentacao.valueOf(colunas[3]),
                dataMillis = colunas[4].toLong(),
                categoria = colunas[5],
                criadaEmMillis = colunas[6].toLong(),
                atualizadaEmMillis = colunas[7].toLong(),
                versao = colunas[8].toLong(),
                statusSincronizacao = StatusSincronizacao.SINCRONIZADA
            )
        }
    }
}
