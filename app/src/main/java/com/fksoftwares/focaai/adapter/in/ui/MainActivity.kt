package com.fksoftwares.focaai.adapter.`in`.ui

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.fksoftwares.focaai.adapter.`in`.ui.componente.observar
import com.fksoftwares.focaai.adapter.`in`.ui.tema.TemaFoca
import com.fksoftwares.focaai.adapter.`in`.ui.tour.BoasVindasTela
import com.fksoftwares.focaai.adapter.`in`.ui.tour.TourTela
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.adapter.shared.AvisoIntent
import com.fksoftwares.focaai.configuration.FocaAiApplication
import com.fksoftwares.focaai.domain.preferencia.Preferencias

class MainActivity : ComponentActivity() {
    private val ambiente: Ambiente by viewModels {
        viewModelFactory {
            initializer {
                val app = FocaAiApplication.de(applicationContext)
                Ambiente(app.casos(), app.segundoPlano(), app.telaPrincipal())
            }
        }
    }
    private var destino by mutableStateOf<String?>(null)

    override fun onCreate(estado: Bundle?) {
        super.onCreate(estado)
        if (estado == null) destino = AvisoIntent.destino(intent)
        setContent { Conteudo() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        destino = AvisoIntent.destino(intent)
    }

    @Composable
    private fun Conteudo() {
        val preferencias = ambiente.ajustes.preferencias().observar() ?: ambiente.ajustes.atuais()
        val navegador = lembrarNavegador()
        val escuro =
            when (preferencias.tema()) {
                Preferencias.Tema.CLARO -> false
                Preferencias.Tema.ESCURO -> true
                else -> isSystemInDarkTheme()
            }
        LaunchedEffect(escuro) { pintarBarras(escuro) }
        LaunchedEffect(preferencias.telaProtegida()) { proteger(preferencias.telaProtegida()) }
        LaunchedEffect(destino) {
            destino?.let { navegador.chegarEm(it) }
            destino = null
        }
        TemaFoca(preferencias) {
            when {
                !preferencias.tourVisto() ->
                    BoasVindasTela { rota ->
                        ambiente.ajustes.mudar { it.comTourVisto() }
                        navegador.ir(rota)
                    }
                navegador.atual.nome == "tour" -> TourTela(navegador::voltar)
                else -> AppFoca(ambiente, navegador)
            }
        }
    }

    private fun pintarBarras(escuro: Boolean) {
        val transparente = Color.Transparent.toArgb()
        val estilo =
            if (escuro) SystemBarStyle.dark(transparente)
            else SystemBarStyle.light(transparente, transparente)
        enableEdgeToEdge(estilo, estilo)
    }

    private fun proteger(sim: Boolean) {
        val marca = WindowManager.LayoutParams.FLAG_SECURE
        if (sim) window.addFlags(marca) else window.clearFlags(marca)
    }
}
