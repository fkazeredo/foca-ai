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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.componente.hora
import com.fksoftwares.focaai.adapter.`in`.ui.componente.ler
import com.fksoftwares.focaai.adapter.`in`.ui.componente.t
import com.fksoftwares.focaai.adapter.`in`.ui.tema.TemaFoca
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.shared.AvisoIntent
import com.fksoftwares.focaai.configuration.FocaAiApplication
import com.fksoftwares.focaai.domain.aviso.Aviso
import com.fksoftwares.focaai.domain.aviso.Intensidade
import com.fksoftwares.focaai.domain.aviso.Mensagem
import com.fksoftwares.focaai.domain.item.Acao
import com.fksoftwares.focaai.domain.item.Resposta
import java.time.LocalDateTime

/** O alarme por cima da tela bloqueada. Parar o som não é responder: a pergunta continua. */
class AlarmeActivity : ComponentActivity() {
    private lateinit var conversa: ConversaNaTela
    private val fila = mutableStateListOf<Aviso>()
    private var mensagem by mutableStateOf<Mensagem?>(null)
    private var comSom by mutableStateOf(true)

    override fun onCreate(estado: Bundle?) {
        super.onCreate(estado)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge()
        conversa = ConversaNaTela(this)
        val preferencias = FocaAiApplication.de(this).casos().preferencias.ler()
        entrar(AvisoIntent.ler(intent))
        setContent {
            BackHandler {}
            TemaFoca(preferencias) {
                val aviso = fila.firstOrNull()
                val texto = mensagem
                if (aviso != null && texto != null) Tocando(aviso, texto)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        entrar(AvisoIntent.ler(intent))
    }

    /** Dois alarmes no mesmo minuto esperam a vez, sem que um esconda o outro. */
    private fun entrar(aviso: Aviso) {
        if (fila.any { it.chave() == aviso.chave() }) return
        fila.add(aviso)
        if (fila.size == 1) mostrar()
    }

    private fun mostrar() {
        val aviso = fila.firstOrNull()
        if (aviso == null) {
            finish()
            return
        }
        conversa.carregar(aviso) { if (it == null) seguir() else mensagem = it }
    }

    private fun seguir() {
        if (fila.isNotEmpty()) fila.removeAt(0)
        comSom = fila.firstOrNull()?.intensidade() == Intensidade.ALARME
        mostrar()
    }

    private fun responder(aviso: Aviso, resposta: Resposta) {
        if (resposta.acao() == Acao.UMA_POR_VEZ) return separar(aviso, resposta)
        val proximo = conversa.responder(aviso, resposta)
        if (proximo == null) return seguir()
        if (comSom) pararSom(aviso)
        fila[0] = proximo
        mostrar()
    }

    /** O som para, e cada item espera a sua vez na tela. */
    private fun separar(aviso: Aviso, resposta: Resposta) {
        conversa.responder(aviso, resposta)
        fila.addAll(1, conversa.separados(aviso))
        seguir()
    }

    private fun pararSom(aviso: Aviso) {
        conversa.pararSom(aviso)
        comSom = false
    }

    @Composable
    private fun Tocando(aviso: Aviso, mensagem: Mensagem) {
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
                    Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(LocalDateTime.now().hora(), style = MaterialTheme.typography.displayLarge)
                    Text(
                        mensagem.titulo().ler(),
                        Modifier.padding(top = 16.dp),
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        mensagem.texto().ler(),
                        color = cores.agoraSuave,
                        textAlign = TextAlign.Center,
                    )
                }
                mensagem.respostas().forEachIndexed { indice, resposta ->
                    if (indice == 0)
                        Principal(resposta.rotulo().ler()) { responder(aviso, resposta) }
                    else Secundaria(resposta.rotulo().ler()) { responder(aviso, resposta) }
                }
                when {
                    mensagem.respostas().isEmpty() ->
                        Principal(t(R.string.parar)) {
                            pararSom(aviso)
                            seguir()
                        }
                    comSom -> Secundaria(t(R.string.parar_o_som)) { pararSom(aviso) }
                    else -> Secundaria(t(R.string.fechar)) { seguir() }
                }
            }
        }
    }

    @Composable
    private fun Principal(texto: String, aoTocar: () -> Unit) {
        Button(
            aoTocar,
            Modifier.fillMaxWidth().heightIn(min = 76.dp),
            shape = MaterialTheme.shapes.small,
            colors = ButtonDefaults.buttonColors(cores.destaque.fundo, cores.destaque.texto),
        ) {
            Text(texto, style = MaterialTheme.typography.titleLarge)
        }
    }

    @Composable
    private fun Secundaria(texto: String, aoTocar: () -> Unit) {
        OutlinedButton(
            aoTocar,
            Modifier.fillMaxWidth().heightIn(min = 60.dp),
            shape = MaterialTheme.shapes.small,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = cores.agora.texto),
        ) {
            Text(texto, style = MaterialTheme.typography.titleMedium)
        }
    }
}
