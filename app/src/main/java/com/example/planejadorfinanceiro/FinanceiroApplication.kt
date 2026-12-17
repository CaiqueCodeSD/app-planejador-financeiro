package com.example.planejadorfinanceiro

import android.app.Application
import com.example.planejadorfinanceiro.di.databaseModule
import com.example.planejadorfinanceiro.di.repositoryModule
import com.example.planejadorfinanceiro.di.viewModelModule
import org.koin.android.ext.koin.androidContext
import org.koin.android.ext.koin.androidLogger
import org.koin.core.context.startKoin
import com.example.planejadorfinanceiro.di.dataStoreModule
import com.example.planejadorfinanceiro.di.useCaseModule
import com.example.planejadorfinanceiro.data.security.GerenciadorBloqueioPin
import org.koin.androidx.workmanager.koin.workManagerFactory
import androidx.appcompat.app.AppCompatDelegate
import com.example.planejadorfinanceiro.domain.model.Aparencia
import com.example.planejadorfinanceiro.domain.repository.PreferenciasRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onEach

class FinanceiroApplication : Application() {

    val aparenciaInicializada = CompletableDeferred<Unit>()

    private val applicationScope = CoroutineScope(
        SupervisorJob() + Dispatchers.Main.immediate
    )

    override fun onCreate() {
        super.onCreate()

        val koinApp = startKoin {
            androidLogger()
            androidContext(this@FinanceiroApplication)

            workManagerFactory()

            modules(
                databaseModule,
                dataStoreModule,
                repositoryModule,
                viewModelModule,
                useCaseModule
            )
        }

        applicationScope.launch {
            koinApp.koin
                .get<PreferenciasRepository>()
                .aparencia
                .distinctUntilChanged()
                .onEach { aparencia ->

                    val modoNoturno = when (aparencia) {
                        Aparencia.CLARO ->
                            AppCompatDelegate.MODE_NIGHT_NO

                        Aparencia.ESCURO ->
                            AppCompatDelegate.MODE_NIGHT_YES

                        Aparencia.SISTEMA ->
                            AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                    }

                    AppCompatDelegate.setDefaultNightMode(modoNoturno)

                    // Sinaliza que a primeira configuração foi aplicada.
                    aparenciaInicializada.complete(Unit)
                }
                .catch {
                    // Em caso de falha, utiliza a configuração do sistema.
                    AppCompatDelegate.setDefaultNightMode(
                        AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                    )

                    aparenciaInicializada.complete(Unit)
                }
                .collect { }
        }

        koinApp.koin
            .get<GerenciadorBloqueioPin>()
            .iniciar()

    }

}
