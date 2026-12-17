package com.example.planejadorfinanceiro.presentation.acesso

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.planejadorfinanceiro.FinanceiroApplication
import com.example.planejadorfinanceiro.MainActivity
import com.example.planejadorfinanceiro.R
import com.example.planejadorfinanceiro.data.mapper.ImportacaoPlanilhaMapper
import com.example.planejadorfinanceiro.domain.model.ModoAcesso
import com.example.planejadorfinanceiro.domain.model.ResultadoSelecaoPlanilha
import com.example.planejadorfinanceiro.domain.model.ResultadoValidacaoPlanilha
import com.example.planejadorfinanceiro.domain.repository.GoogleAuthorizationRepository
import com.example.planejadorfinanceiro.domain.repository.GoogleSheetsConfigRepository
import com.example.planejadorfinanceiro.domain.repository.GoogleSheetsRepository
import com.example.planejadorfinanceiro.domain.repository.ImportacaoPlanilhaRepository
import com.example.planejadorfinanceiro.domain.repository.PinRepository
import com.example.planejadorfinanceiro.domain.repository.ResultadoAutorizacao
import com.example.planejadorfinanceiro.domain.usecase.ConectarGoogleUseCase
import com.example.planejadorfinanceiro.presentation.seguranca.CadastroPinActivity
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.androidx.viewmodel.ext.android.viewModel

class AcessoActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_MODO_CONEXAO = "extra_modo_conexao"

        private const val CHAVE_FLUXO_CADASTRO_INICIADO =
            "fluxo_cadastro_iniciado"

        private const val CHAVE_NAVEGACAO_REALIZADA =
            "navegacao_realizada"
    }

    private val importacaoPlanilhaRepository: ImportacaoPlanilhaRepository by inject()

    private val googleSheetsConfigRepository: GoogleSheetsConfigRepository by inject()

    private val googleSheetsRepository: GoogleSheetsRepository by inject()

    private val pinRepository: PinRepository by inject()

    private val conectarGoogleUseCase: ConectarGoogleUseCase by inject()

    private val viewModel: ModoAcessoViewModel by viewModel()

    private val googleAuthorizationRepository:
            GoogleAuthorizationRepository by inject()

    private var fluxoCadastroIniciado = false

    private var navegacaoRealizada = false

    private val modoConexao: Boolean
        get() = intent.getBooleanExtra(EXTRA_MODO_CONEXAO, false)

    private val autorizacaoGoogleLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartIntentSenderForResult()
        ) { resultado ->

            println("DEBUG -> CALLBACK AUTORIZACAO CONVENCIONAL EXECUTADO")

            if (resultado.resultCode == RESULT_OK) {
                try {
                    val autorizacao = Identity
                        .getAuthorizationClient(this)
                        .getAuthorizationResultFromIntent(resultado.data)

                    processarTokenGoogle(autorizacao.accessToken)

                } catch (erro: Exception) {
                    exibirMensagem("Falha ao concluir autorização Google.")
                }
            } else {
                exibirMensagem("Autorização Google cancelada.")
            }
        }

    private val pickerAuthorizationLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartIntentSenderForResult()
        ) { resultado ->

            println("DEBUG -> CALLBACK PICKER EXECUTADO")

            if (resultado.resultCode == RESULT_OK) {
                try {
                    val autorizacao = Identity
                        .getAuthorizationClient(this)
                        .getAuthorizationResultFromIntent(resultado.data)

                    val parametros = autorizacao.tokenResponseParams

                    val idsSelecionados = parametros
                        ?.getString("picked_file_ids")

                    val spreadsheetId = idsSelecionados
                        ?.split(",")
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()

                    val accessToken = autorizacao.accessToken

                    if (spreadsheetId.isBlank()) {
                        exibirMensagem("Nenhuma planilha foi selecionada.")
                        return@registerForActivityResult
                    }

                    if (accessToken.isNullOrBlank()) {
                        exibirMensagem("O Google não forneceu um token de acesso.")
                        return@registerForActivityResult
                    }

                    lifecycleScope.launch {
                        mostrarCarregamento("Identificando a planilha...")

                        try {
                            val titulo = googleSheetsRepository.obterTituloPlanilha(
                                accessToken = accessToken,
                                spreadsheetId = spreadsheetId
                            )

                            println("PLANILHA SELECIONADA: $titulo")
                            println("ID DA PLANILHA: $spreadsheetId")

                            atualizarMensagemCarregamento(
                                "Validando estrutura da planilha..."
                            )

                            when (
                                val validacao =
                                    googleSheetsRepository.validarEstruturaPlanilha(
                                        accessToken = accessToken,
                                        spreadsheetId = spreadsheetId
                                    )
                            ) {
                                ResultadoValidacaoPlanilha.Valida -> {
                                    println("VALIDAÇÃO: PLANILHA COMPATÍVEL")

                                    atualizarMensagemCarregamento(
                                        "Buscando suas contas..."
                                    )

                                    val linhasContas =
                                        googleSheetsRepository.obterLinhasContas(
                                            accessToken = accessToken,
                                            spreadsheetId = spreadsheetId
                                        )

                                    atualizarMensagemCarregamento(
                                        "Buscando suas movimentações..."
                                    )

                                    val linhasMovimentacoes =
                                        googleSheetsRepository.obterLinhasMovimentacoes(
                                            accessToken = accessToken,
                                            spreadsheetId = spreadsheetId
                                        )

                                    atualizarMensagemCarregamento(
                                        "Preparando os dados..."
                                    )

                                    val contas =
                                        ImportacaoPlanilhaMapper.mapearContas(
                                            linhasContas
                                        )

                                    val movimentacoes =
                                        ImportacaoPlanilhaMapper.mapearMovimentacoes(
                                            linhasMovimentacoes
                                        )

                                    atualizarMensagemCarregamento(
                                        "Importando dados para o dispositivo..."
                                    )

                                    val resultado =
                                        importacaoPlanilhaRepository.importar(
                                            contas = contas,
                                            movimentacoes = movimentacoes
                                        )

                                    atualizarMensagemCarregamento(
                                        "Finalizando conexão..."
                                    )

                                    googleSheetsConfigRepository.salvarSpreadsheetId(
                                        spreadsheetId
                                    )

                                    viewModel.salvarModoAcesso(
                                        ModoAcesso.CONECTADO_GOOGLE
                                    )

                                    println(
                                        "CONTAS IMPORTADAS: ${resultado.contasImportadas}"
                                    )

                                    println(
                                        "MOVIMENTAÇÕES IMPORTADAS: ${resultado.movimentacoesImportadas}"
                                    )

                                    println(
                                        "REGISTROS IGNORADOS: ${resultado.registrosIgnorados}"
                                    )

                                    exibirMensagem(
                                        "Importação concluída! " +
                                                "${resultado.contasImportadas} contas e " +
                                                "${resultado.movimentacoesImportadas} movimentações importadas."
                                    )

                                    if (modoConexao) {
                                        setResult(RESULT_OK)
                                        finish()
                                        return@launch
                                    }
                                }

                                is ResultadoValidacaoPlanilha.Invalida -> {
                                    println("VALIDAÇÃO: ${validacao.motivo}")
                                    exibirMensagem(validacao.motivo)
                                }
                            }
                        } catch (erro: Exception) {
                            erro.printStackTrace()

                            exibirMensagem(
                                "Não foi possível validar ou importar a planilha selecionada."
                            )
                        } finally {
                            ocultarCarregamento()
                        }
                    }

                } catch (erro: Exception) {
                    erro.printStackTrace()

                    exibirMensagem(
                        "Falha ao processar a seleção do Google Picker."
                    )
                }
            } else {
                exibirMensagem("Seleção de planilhas cancelada.")
            }
        }

    private val cadastroPinLauncher =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
        ) {
            abrirAplicativo()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        fluxoCadastroIniciado =
            savedInstanceState?.getBoolean(
                CHAVE_FLUXO_CADASTRO_INICIADO
            ) ?: false

        navegacaoRealizada =
            savedInstanceState?.getBoolean(
                CHAVE_NAVEGACAO_REALIZADA
            ) ?: false

        setContentView(R.layout.activity_acesso)

        configurarBotoes()

        lifecycleScope.launch {
            (application as FinanceiroApplication)
                .aparenciaInicializada
                .await()

            if (!isFinishing && !isDestroyed) {
                observarModoAcesso()
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)

        outState.putBoolean(
            CHAVE_FLUXO_CADASTRO_INICIADO,
            fluxoCadastroIniciado
        )

        outState.putBoolean(
            CHAVE_NAVEGACAO_REALIZADA,
            navegacaoRealizada
        )
    }

    private fun configurarBotoes() {
        findViewById<Button>(R.id.btnContinuarVisitante).apply {
            visibility = if (modoConexao) View.GONE else View.VISIBLE

            setOnClickListener {
                lifecycleScope.launch {
                    viewModel.salvarModoAcesso(ModoAcesso.VISITANTE)
                }
            }
        }

        findViewById<Button>(R.id.btnConectarGoogle)
            .setOnClickListener {
                Log.e("DEBUG_ACESSO", "BOTÃO CONECTAR GOOGLE CLICADO")
                iniciarAutorizacaoGoogle()
            }

        findViewById<Button>(R.id.btnTestarPicker)
            .setOnClickListener {
                iniciarSelecaoPlanilha()
            }
    }

    private fun mostrarCarregamento(mensagem: String) {
        findViewById<TextView>(R.id.tvMensagemImportacao).text = mensagem

        findViewById<View>(R.id.layoutImportacao).visibility =
            View.VISIBLE
    }

    private fun atualizarMensagemCarregamento(mensagem: String) {
        findViewById<TextView>(R.id.tvMensagemImportacao).text = mensagem
    }

    private fun ocultarCarregamento() {
        findViewById<View>(R.id.layoutImportacao).visibility =
            View.GONE
    }

    private fun iniciarAutorizacaoGoogle() {
        Log.e("DEBUG_ACESSO", "INICIANDO AUTORIZAÇÃO CONVENCIONAL")

        lifecycleScope.launch {
            try {
                when (
                    val resultado =
                        googleAuthorizationRepository.obterAccessToken()
                ) {
                    is ResultadoAutorizacao.TokenDisponivel -> {
                        processarTokenGoogle(resultado.token)
                    }

                    ResultadoAutorizacao.RequerInteracao -> {
                        solicitarConsentimentoGoogle()
                    }
                }
            } catch (erro: Exception) {
                exibirMensagem(
                    "Não foi possível obter autorização Google."
                )
            }
        }
    }

    private fun iniciarSelecaoPlanilha() {
        lifecycleScope.launch {
            try {
                when (
                    val resultado =
                        googleAuthorizationRepository.solicitarSelecaoPlanilha()
                ) {
                    is ResultadoSelecaoPlanilha.RequerInteracao -> {
                        pickerAuthorizationLauncher.launch(
                            IntentSenderRequest.Builder(
                                resultado.pendingIntent.intentSender
                            ).build()
                        )
                    }

                    is ResultadoSelecaoPlanilha.SelecaoConcluida -> {
                        println("Picker IDs: ${resultado.spreadsheetIds}")
                    }

                    ResultadoSelecaoPlanilha.Cancelada -> {
                        exibirMensagem("Seleção cancelada.")
                    }
                }
            } catch (erro: Exception) {
                exibirMensagem(
                    "Não foi possível iniciar o Google Picker."
                )
            }
        }
    }

    private fun solicitarConsentimentoGoogle() {
        val requisicao = AuthorizationRequest.builder()
            .setRequestedScopes(
                listOf(
                    Scope("https://www.googleapis.com/auth/drive.file")
                )
            )
            .build()

        Identity.getAuthorizationClient(this)
            .authorize(requisicao)
            .addOnSuccessListener { resultado ->

                if (resultado.hasResolution()) {
                    val pendingIntent = resultado.pendingIntent

                    if (pendingIntent != null) {
                        autorizacaoGoogleLauncher.launch(
                            IntentSenderRequest.Builder(
                                pendingIntent.intentSender
                            ).build()
                        )
                    } else {
                        exibirMensagem(
                            "Não foi possível iniciar a autorização Google."
                        )
                    }
                } else {
                    processarTokenGoogle(resultado.accessToken)
                }
            }
            .addOnFailureListener {
                exibirMensagem(
                    "Não foi possível solicitar autorização Google."
                )
            }
    }

    private fun processarTokenGoogle(accessToken: String?) {
        Log.e(
            "ORIGEM_TOKEN",
            "processarTokenGoogle foi chamado",
            Throwable("Stack trace da chamada")
        )

        Throwable("DEBUG -> ORIGEM DA CHAMADA").printStackTrace()

        println("DEBUG -> PROCESSAR TOKEN GOOGLE EXECUTADO")

        if (accessToken.isNullOrBlank()) {
            exibirMensagem("O Google não forneceu um token de acesso.")
            return
        }

        lifecycleScope.launch {
            try {
                conectarGoogleUseCase(accessToken)

                println("TESTE -> INICIANDO SEGUNDA CONEXÃO")
                println("TESTE -> SEGUNDA CONEXÃO FINALIZADA")

                exibirMensagem(
                    "Google conectado e planilha configurada com sucesso!"
                )

                if (modoConexao) {
                    setResult(RESULT_OK)
                    finish()
                    return@launch
                }

            } catch (erro: Exception) {
                exibirMensagem(
                    "Não foi possível concluir a conexão com o Google."
                )
            }
        }
    }

    private fun observarModoAcesso() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.modoAcesso.collect { modo ->

                    when (modo) {
                        ModoAcesso.NAO_CONFIGURADO -> Unit

                        ModoAcesso.VISITANTE,
                        ModoAcesso.CONECTADO_GOOGLE -> {
                            if (!modoConexao) {
                                iniciarFluxoCadastroPin()
                            }
                        }
                    }
                }
            }
        }
    }

    private fun iniciarFluxoCadastroPin() {
        if (navegacaoRealizada || fluxoCadastroIniciado) return

        fluxoCadastroIniciado = true

        lifecycleScope.launch {
            try {
                val pinAtivado = pinRepository
                    .observarPinAtivado()
                    .first()

                if (pinAtivado) {
                    abrirAplicativo()
                } else {
                    cadastroPinLauncher.launch(
                        Intent(
                            this@AcessoActivity,
                            CadastroPinActivity::class.java
                        )
                    )
                }
            } catch (erro: Exception) {
                fluxoCadastroIniciado = false

                exibirMensagem(
                    "Não foi possível verificar a configuração do PIN."
                )
            }
        }
    }

    private fun abrirAplicativo() {
        if (navegacaoRealizada) return

        navegacaoRealizada = true

        startActivity(
            Intent(this, MainActivity::class.java)
        )

        finish()
    }

    private fun exibirMensagem(mensagem: String) {
        Toast.makeText(
            this,
            mensagem,
            Toast.LENGTH_LONG
        ).show()
    }
}