package com.example.planejadorfinanceiro.domain.repository

import com.example.planejadorfinanceiro.domain.model.PlanilhaSelecionada

interface GoogleSheetsSelecaoRepository {

    suspend fun selecionarPlanilha(): PlanilhaSelecionada?
}