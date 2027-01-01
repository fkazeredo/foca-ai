package com.fksoftwares.focaai.adapter.`in`.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.componente.Apoio
import com.fksoftwares.focaai.adapter.`in`.ui.componente.BotaoDeTexto
import com.fksoftwares.focaai.adapter.`in`.ui.componente.BotaoPrincipal
import com.fksoftwares.focaai.adapter.`in`.ui.componente.BotaoSuave
import com.fksoftwares.focaai.adapter.`in`.ui.componente.ler
import com.fksoftwares.focaai.adapter.`in`.ui.componente.t
import com.fksoftwares.focaai.adapter.`in`.ui.tema.TemaFoca
import com.fksoftwares.focaai.adapter.shared.AvisoIntent
import com.fksoftwares.focaai.configuration.FocaAiApplication
import com.fksoftwares.focaai.domain.aviso.Aviso
import com.fksoftwares.focaai.domain.aviso.Mensagem
import com.fksoftwares.focaai.domain.item.Acao

/** O cartão que aparece por cima de outro aplicativo. Só existe com a permissão da pessoa. */
class PopUpActivity : ComponentActivity() {
    private lateinit var conversa: ConversaNaTela
    private var aviso by mutableStateOf<Aviso?>(null)
    private var mensagem by mutableStateOf<Mensagem?>(null)
    private val esperando = ArrayDeque<Aviso>()

    override fun onCreate(estado: Bundle?) {
        super.onCreate(estado)
        conversa = ConversaNaTela(this)
        abrir(AvisoIntent.ler(intent))
        val preferencias = FocaAiApplication.de(this).casos().preferencias.ler()
        setContent {
            TemaFoca(preferencias) {
                val atual = aviso
                val texto = mensagem
                if (atual != null && texto != null) Cartao(atual, texto)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        abrir(AvisoIntent.ler(intent))
    }

    private fun abrir(novo: Aviso) {
        conversa.carregar(novo) {
            if (it == null) seguir()
            else {
                aviso = novo
                mensagem = it
            }
        }
    }

    /** O próximo item do mesmo aviso ou, sem nenhum, o que estava na tela antes. */
    private fun seguir() {
        val proximo = esperando.removeFirstOrNull()
        if (proximo == null) finish() else abrir(proximo)
    }

    @Composable
    private fun Cartao(aviso: Aviso, mensagem: Mensagem) {
        Surface(
            Modifier.fillMaxWidth().padding(20.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = 12.dp,
        ) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Apoio(t(R.string.nome))
                Text(mensagem.titulo().ler(), style = MaterialTheme.typography.headlineSmall)
                if (mensagem.texto().ler().isNotEmpty()) Apoio(mensagem.texto().ler())
                mensagem.respostas().forEachIndexed { indice, resposta ->
                    val responder = {
                        val proximo = conversa.responder(aviso, resposta)
                        if (resposta.acao() == Acao.UMA_POR_VEZ)
                            esperando.addAll(conversa.separados(aviso))
                        if (proximo == null) seguir() else abrir(proximo)
                    }
                    if (indice == 0)
                        BotaoPrincipal(
                            resposta.rotulo().ler(),
                            Modifier.fillMaxWidth(),
                            aoTocar = responder,
                        )
                    else
                        BotaoSuave(
                            resposta.rotulo().ler(),
                            Modifier.fillMaxWidth(),
                            aoTocar = responder,
                        )
                }
                BotaoDeTexto(t(R.string.fechar), Modifier.fillMaxWidth(), aoTocar = { finish() })
            }
        }
    }
}
