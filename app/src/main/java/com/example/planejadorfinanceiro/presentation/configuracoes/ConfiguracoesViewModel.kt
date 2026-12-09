package com.example.planejadorfinanceiro.presentation.configuracoes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.planejadorfinanceiro.domain.repository.ResultadoValidacaoPin
import com.example.planejadorfinanceiro.domain.usecase.pin.GerenciarPinUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class ConfiguracoesViewModel(
    private val gerenciarPinUseCase: GerenciarPinUseCase
) : ViewModel() {

    val pinAtivado: StateFlow<Boolean> =
        gerenciarPinUseCase.observarPinAtivado()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = false
            )

    suspend fun desativarPin(
        pinAtual: String
    ): ResultadoValidacaoPin {
        return gerenciarPinUseCase.desativarPin(pinAtual)
    }

}

