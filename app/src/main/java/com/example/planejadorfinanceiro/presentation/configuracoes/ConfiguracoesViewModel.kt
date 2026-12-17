
package com.example.planejadorfinanceiro.presentation.configuracoes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.planejadorfinanceiro.domain.model.Aparencia
import com.example.planejadorfinanceiro.domain.repository.PreferenciasRepository
import com.example.planejadorfinanceiro.domain.repository.ResultadoValidacaoPin
import com.example.planejadorfinanceiro.domain.usecase.pin.GerenciarPinUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ConfiguracoesViewModel(
    private val gerenciarPinUseCase: GerenciarPinUseCase,
    private val preferenciasRepository: PreferenciasRepository
) : ViewModel() {

    val pinAtivado: StateFlow<Boolean> =
        gerenciarPinUseCase.observarPinAtivado()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = false
            )

    val aparencia: StateFlow<Aparencia> =
        preferenciasRepository.aparencia
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = Aparencia.SISTEMA
            )

    fun alterarAparencia(aparencia: Aparencia) {
        viewModelScope.launch {
            preferenciasRepository.salvarAparencia(aparencia)
        }
    }

    suspend fun desativarPin(
        pinAtual: String
    ): ResultadoValidacaoPin {
        return gerenciarPinUseCase.desativarPin(pinAtual)
    }
}
