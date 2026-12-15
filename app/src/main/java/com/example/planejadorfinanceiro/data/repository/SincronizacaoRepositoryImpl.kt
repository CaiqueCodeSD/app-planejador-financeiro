package com.example.planejadorfinanceiro.data.repository

import com.example.planejadorfinanceiro.data.remote.GoogleSheetsHttpException
import com.example.planejadorfinanceiro.domain.exception.AutorizacaoGoogleNecessariaException
import com.example.planejadorfinanceiro.domain.model.EstadoSincronizacao
import com.example.planejadorfinanceiro.domain.model.ResultadoSincronizacao
import com.example.planejadorfinanceiro.domain.repository.ContaRepository
import com.example.planejadorfinanceiro.domain.repository.ExclusaoPendenteRepository
import com.example.planejadorfinanceiro.domain.repository.MovimentacaoRepository
import com.example.planejadorfinanceiro.domain.repository.SincronizacaoDataSource
import com.example.planejadorfinanceiro.domain.repository.SincronizacaoRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException

class SincronizacaoRepositoryImpl(
    private val contaRepository: ContaRepository,
    private val movimentacaoRepository: MovimentacaoRepository,
    private val exclusaoPendenteRepository: ExclusaoPendenteRepository,
    private val sincronizacaoDataSource: SincronizacaoDataSource
) : SincronizacaoRepository {

    private val _estado =
        MutableStateFlow<EstadoSincronizacao>(EstadoSincronizacao.Ociosa)

    private val mutex = Mutex()

    override val estado: StateFlow<EstadoSincronizacao> =
        _estado.asStateFlow()

    override suspend fun sincronizar(): ResultadoSincronizacao {
        return mutex.withLock {
            try {
                _estado.value = EstadoSincronizacao.EmAndamento

                var totalSincronizado = 0

                val exclusoes = exclusaoPendenteRepository.buscarTodas()

                for (exclusao in exclusoes) {
                    sincronizacaoDataSource.sincronizarExclusao(exclusao)

                    val confirmada =
                        exclusaoPendenteRepository.confirmarSincronizacao(
                            uuid = exclusao.uuid,
                            excluidaEmMillis = exclusao.excluidaEmMillis
                        )

                    if (confirmada) totalSincronizado++
                }

                val contas = contaRepository.buscarPendentesSincronizacao()

                for (conta in contas) {
                    sincronizacaoDataSource.sincronizarConta(conta)

                    val confirmada = contaRepository.marcarComoSincronizada(
                        uuid = conta.uuid,
                        versao = conta.versao
                    )

                    if (confirmada) totalSincronizado++
                }

                val movimentacoes =
                    movimentacaoRepository.buscarPendentesSincronizacao()

                for (movimentacao in movimentacoes) {
                    sincronizacaoDataSource.sincronizarMovimentacao(movimentacao)

                    val confirmada =
                        movimentacaoRepository.marcarComoSincronizada(
                            uuid = movimentacao.uuid,
                            versao = movimentacao.versao
                        )

                    if (confirmada) totalSincronizado++
                }

                _estado.value =
                    EstadoSincronizacao.Concluida(totalSincronizado)

                ResultadoSincronizacao.Concluida(totalSincronizado)

            } catch (e: CancellationException) {
                _estado.value = EstadoSincronizacao.Ociosa
                throw e

            } catch (e: AutorizacaoGoogleNecessariaException) {
                _estado.value = EstadoSincronizacao.AutorizacaoNecessaria
                ResultadoSincronizacao.AutorizacaoNecessaria

            } catch (e: GoogleSheetsHttpException) {
                val mensagem =
                    e.message ?: "Erro na comunicação com o Google Sheets."

                _estado.value = EstadoSincronizacao.Erro(mensagem)

                ResultadoSincronizacao.Falha(
                    mensagem = mensagem,
                    tentarNovamente = e.permiteNovaTentativa
                )

            } catch (e: IOException) {
                val mensagem =
                    e.message ?: "Falha de comunicação com o Google Sheets."

                _estado.value = EstadoSincronizacao.Erro(mensagem)

                ResultadoSincronizacao.Falha(
                    mensagem = mensagem,
                    tentarNovamente = true
                )

            } catch (e: Exception) {
                val mensagem =
                    e.message ?: "Não foi possível concluir a sincronização."

                _estado.value = EstadoSincronizacao.Erro(mensagem)

                ResultadoSincronizacao.Falha(
                    mensagem = mensagem,
                    tentarNovamente = false
                )
            }
        }
    }
}
