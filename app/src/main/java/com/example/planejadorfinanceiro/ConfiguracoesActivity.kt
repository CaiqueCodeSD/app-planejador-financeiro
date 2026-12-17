package com.example.planejadorfinanceiro

import android.os.Bundle
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.planejadorfinanceiro.presentation.configuracoes.ConfiguracoesViewModel
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel
import android.app.AlertDialog
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import com.example.planejadorfinanceiro.domain.repository.ResultadoValidacaoPin
import android.widget.RadioGroup
import com.example.planejadorfinanceiro.domain.model.Aparencia

class ConfiguracoesActivity : AppCompatActivity() {

    private val viewModel: ConfiguracoesViewModel by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_configuracoes)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                systemBars.bottom
            )
            insets
        }

        observarEstadoPin()
        configurarDesativacaoPin()
        observarAparencia()
        configurarSeletorAparencia()

    }


    private fun observarEstadoPin() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.pinAtivado.collect { ativado ->

                    findViewById<TextView>(R.id.txtStatusPin).text =
                        if (ativado) {
                            "A proteção por PIN está ativada."
                        } else {
                            "A proteção por PIN está desativada."
                        }

                    findViewById<Button>(R.id.btnDesativarPin).visibility =
                        if (ativado) {
                            View.VISIBLE
                        } else {
                            View.GONE
                        }
                }
            }
        }
    }




    private fun exibirDialogoDesativacaoPin() {
        val dialogView = LayoutInflater.from(this)
            .inflate(R.layout.dialog_confirmar_pin, null)

        val campoPin = dialogView.findViewById<EditText>(
            R.id.etPinConfirmacao
        )

        val layoutCarregamento = dialogView.findViewById<View>(
            R.id.layoutCarregamentoConfirmacao
        )

        val dialog = AlertDialog.Builder(this)
            .setView(dialogView)
            .setNegativeButton("Cancelar", null)
            .setPositiveButton("Confirmar", null)
            .create()

        dialog.setOnShowListener {
            val botaoConfirmar = dialog.getButton(
                AlertDialog.BUTTON_POSITIVE
            )

            val botaoCancelar = dialog.getButton(
                AlertDialog.BUTTON_NEGATIVE
            )

            botaoConfirmar.setOnClickListener {
                val pin = campoPin.text.toString()

                if (pin.length != 4) {
                    campoPin.error = "Informe os quatro dígitos."
                    return@setOnClickListener
                }

                // Inicia o carregamento
                layoutCarregamento.visibility = View.VISIBLE
                campoPin.isEnabled = false
                botaoConfirmar.isEnabled = false
                botaoCancelar.isEnabled = false
                dialog.setCancelable(false)

                lifecycleScope.launch {
                    try {
                        when (viewModel.desativarPin(pin)) {
                            ResultadoValidacaoPin.Valido -> {
                                dialog.dismiss()

                                Toast.makeText(
                                    this@ConfiguracoesActivity,
                                    "Proteção por PIN desativada.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }

                            ResultadoValidacaoPin.Incorreto -> {
                                campoPin.text.clear()
                                campoPin.error = "PIN incorreto."
                            }

                            is ResultadoValidacaoPin.Bloqueado -> {
                                campoPin.text.clear()

                                Toast.makeText(
                                    this@ConfiguracoesActivity,
                                    "Muitas tentativas. Aguarde antes de tentar novamente.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        }
                    } catch (e: Exception) {
                        Toast.makeText(
                            this@ConfiguracoesActivity,
                            "Não foi possível desativar a proteção.",
                            Toast.LENGTH_LONG
                        ).show()
                    } finally {
                        if (dialog.isShowing) {
                            layoutCarregamento.visibility = View.GONE
                            campoPin.isEnabled = true
                            botaoConfirmar.isEnabled = true
                            botaoCancelar.isEnabled = true
                            dialog.setCancelable(true)
                        }
                    }
                }
            }
        }

        dialog.show()
    }


    private fun configurarDesativacaoPin() {
        findViewById<Button>(R.id.btnDesativarPin).setOnClickListener {
            exibirDialogoDesativacaoPin()
        }
    }


    private var atualizandoAparencia = false

    private fun observarAparencia() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.aparencia.collect { aparencia ->

                    val radioGroup = findViewById<RadioGroup>(R.id.rgAparencia)

                    atualizandoAparencia = true

                    val idSelecionado = when (aparencia) {
                        Aparencia.CLARO -> R.id.rbAparenciaClaro
                        Aparencia.ESCURO -> R.id.rbAparenciaEscuro
                        Aparencia.SISTEMA -> R.id.rbAparenciaSistema
                    }

                    radioGroup.check(idSelecionado)

                    atualizandoAparencia = false
                }
            }
        }
    }

    private fun configurarSeletorAparencia() {
        findViewById<RadioGroup>(R.id.rgAparencia)
            .setOnCheckedChangeListener { _, checkedId ->

                if (atualizandoAparencia) return@setOnCheckedChangeListener

                val aparencia = when (checkedId) {
                    R.id.rbAparenciaClaro -> Aparencia.CLARO
                    R.id.rbAparenciaEscuro -> Aparencia.ESCURO
                    R.id.rbAparenciaSistema -> Aparencia.SISTEMA
                    else -> return@setOnCheckedChangeListener
                }

                viewModel.alterarAparencia(aparencia)
            }
    }


}
