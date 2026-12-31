package com.fksoftwares.focaai.adapter.`in`.ui

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fksoftwares.focaai.adapter.`in`.ui.componente.hora
import com.fksoftwares.focaai.adapter.`in`.ui.tema.TemaFoca
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.shared.AvisoIntent
import com.fksoftwares.focaai.application.port.`in`.ResponderAvisosPort
import com.fksoftwares.focaai.configuration.FocaAiApplication
import com.fksoftwares.focaai.domain.aviso.Aviso
import com.fksoftwares.focaai.domain.aviso.Mensagem
import com.fksoftwares.focaai.domain.aviso.TipoDeAviso
import java.time.LocalDateTime

/** O alarme tocando, por cima da tela bloqueada. Duas respostas grandes e nada mais. */
class AlarmeActivity : ComponentActivity() {
    private var aviso by mutableStateOf<Aviso?>(null)

    override fun onCreate(estado: Bundle?) {
        super.onCreate(estado)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge()
        aviso = AvisoIntent.ler(intent)
        val preferencias = FocaAiApplication.de(this).casos().preferencias.ler()
        setContent {
            BackHandler {}
            TemaFoca(preferencias) {
                aviso?.let { Tocando(it, Mensagem.de(it, preferencias.titulosNosAvisos())) }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        aviso = AvisoIntent.ler(intent)
    }

    private fun responder(resposta: ResponderAvisosPort.() -> Unit) {
        val app = FocaAiApplication.de(this)
        app.executar({ app.casos().responderAvisos.resposta() }) {}
        finish()
    }

    @Composable
    private fun Tocando(aviso: Aviso, mensagem: Mensagem) {
        val podeConcluir = aviso.tipo() == TipoDeAviso.TAREFA || aviso.tipo() == TipoDeAviso.ROTINA
        Surface(
            Modifier.fillMaxSize(),
            color = cores.agora.fundo,
            contentColor = cores.agora.texto,
        ) {
            Column(
                Modifier.safeDrawingPadding().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(
                    Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(LocalDateTime.now().hora(), style = MaterialTheme.typography.displayLarge)
                    Text(
                        mensagem.titulo(),
                        Modifier.padding(top = 16.dp),
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center,
                    )
                    Text(mensagem.texto(), color = cores.agoraSuave)
                }
                if (podeConcluir)
                    Resposta("Concluir", Modifier) { responder { concluir(aviso) } }
                Button(
                    { responder { dispensar(aviso) } },
                    Modifier.fillMaxWidth().heightIn(min = 84.dp),
                    colors =
                        ButtonDefaults.buttonColors(cores.destaque.fundo, cores.destaque.texto),
                ) {
                    Text("Parar", style = MaterialTheme.typography.headlineSmall)
                }
                Resposta("Mais 10 minutos", Modifier) { responder { adiar(aviso) } }
            }
        }
    }

    @Composable
    private fun Resposta(texto: String, modifier: Modifier, aoTocar: () -> Unit) {
        OutlinedButton(
            aoTocar,
            modifier.fillMaxWidth().heightIn(min = 68.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = cores.agora.texto),
        ) {
            Text(texto, style = MaterialTheme.typography.titleMedium)
        }
    }
}
