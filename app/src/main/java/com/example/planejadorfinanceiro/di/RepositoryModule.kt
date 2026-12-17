package com.example.planejadorfinanceiro.di

import com.example.planejadorfinanceiro.data.remote.GoogleSheetsHttpClient
import com.example.planejadorfinanceiro.data.remote.GoogleSheetsSincronizacaoDataSource
import com.example.planejadorfinanceiro.data.repository.ContaRepositoryImpl
import com.example.planejadorfinanceiro.data.repository.ExclusaoPendenteRepositoryImpl
import com.example.planejadorfinanceiro.domain.repository.GoogleAuthorizationRepositoryImpl
import com.example.planejadorfinanceiro.data.repository.GoogleSheetsConfigRepositoryImpl
import com.example.planejadorfinanceiro.data.repository.GoogleSheetsRepositoryImpl
import com.example.planejadorfinanceiro.data.repository.ModoAcessoRepositoryImpl
import com.example.planejadorfinanceiro.data.repository.MovimentacaoRepositoryImpl
import com.example.planejadorfinanceiro.domain.repository.ContaRepository
import com.example.planejadorfinanceiro.domain.repository.ExclusaoPendenteRepository
import com.example.planejadorfinanceiro.domain.repository.GoogleAuthorizationRepository
import com.example.planejadorfinanceiro.domain.repository.GoogleSheetsConfigRepository
import com.example.planejadorfinanceiro.domain.repository.GoogleSheetsRepository
import com.example.planejadorfinanceiro.domain.repository.ModoAcessoRepository
import com.example.planejadorfinanceiro.domain.repository.MovimentacaoRepository
import com.example.planejadorfinanceiro.domain.repository.SincronizacaoDataSource
import okhttp3.OkHttpClient
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import com.example.planejadorfinanceiro.data.repository.SincronizacaoRepositoryImpl
import com.example.planejadorfinanceiro.domain.repository.SincronizacaoRepository
import com.example.planejadorfinanceiro.data.repository.PinRepositoryImpl
import com.example.planejadorfinanceiro.data.security.AndroidPinMaterialProtector
import com.example.planejadorfinanceiro.data.security.PinCriptografia
import com.example.planejadorfinanceiro.domain.repository.PinRepository
import com.example.planejadorfinanceiro.data.security.GerenciadorBloqueioPin
import com.example.planejadorfinanceiro.data.security.PinMaterialProtector
import com.example.planejadorfinanceiro.data.security.PinClock
import com.example.planejadorfinanceiro.data.security.AndroidPinClock
import com.example.planejadorfinanceiro.data.repository.ImportacaoPlanilhaRepositoryImpl
import com.example.planejadorfinanceiro.domain.repository.ImportacaoPlanilhaRepository
import com.example.planejadorfinanceiro.data.sync.SincronizacaoWorker
import com.example.planejadorfinanceiro.data.sync.WorkManagerSolicitadorSincronizacao
import com.example.planejadorfinanceiro.domain.repository.SolicitadorSincronizacao
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.dsl.worker
import com.example.planejadorfinanceiro.data.repository.PreferenciasRepositoryImpl
import com.example.planejadorfinanceiro.domain.repository.PreferenciasRepository

val repositoryModule = module {

    single<ContaRepository> {
        ContaRepositoryImpl(get())
    }

    single<MovimentacaoRepository> {
        MovimentacaoRepositoryImpl(get())
    }

    single<ExclusaoPendenteRepository> {
        ExclusaoPendenteRepositoryImpl(get())
    }

    single<ModoAcessoRepository> {
        ModoAcessoRepositoryImpl(get())
    }

    single<GoogleAuthorizationRepository> {
        GoogleAuthorizationRepositoryImpl(androidContext())
    }

    single<GoogleSheetsRepository> {
        GoogleSheetsRepositoryImpl(get())
    }

    single<GoogleSheetsConfigRepository> {
        GoogleSheetsConfigRepositoryImpl(get())
    }

    single {
        OkHttpClient.Builder().build()
    }

    single {
        GoogleSheetsHttpClient(get())
    }

    single<SincronizacaoDataSource> {
        GoogleSheetsSincronizacaoDataSource(
            authorizationRepository = get(),
            configRepository = get(),
            httpClient = get()
        )
    }

    single<SincronizacaoRepository> {
        SincronizacaoRepositoryImpl(
            contaRepository = get(),
            movimentacaoRepository = get(),
            exclusaoPendenteRepository = get(),
            sincronizacaoDataSource = get()
        )
    }

    single {
        PinCriptografia()
    }

    single<PinRepository> {
        PinRepositoryImpl(
            dataStore = get(),
            criptografia = get(),
            materialProtector = get(),
            pinClock = get()
        )
    }

    single<PinMaterialProtector> {
        AndroidPinMaterialProtector()
    }

    single {
        GerenciadorBloqueioPin(
            pinRepository = get()
        )
    }

    single<PinClock> {
        AndroidPinClock(androidContext())
    }

    single<ImportacaoPlanilhaRepository> {
        ImportacaoPlanilhaRepositoryImpl(
            database = get()
        )
    }

    single<SolicitadorSincronizacao> {
        WorkManagerSolicitadorSincronizacao(androidContext())
    }

    worker { params ->
        SincronizacaoWorker(
            appContext = androidContext(),
            workerParams = params.get(),
            sincronizacaoRepository = get()
        )
    }

    single<PreferenciasRepository> {
        PreferenciasRepositoryImpl(get())
    }

}
