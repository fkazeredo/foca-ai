package com.fksoftwares.focaai.adapter.`in`.ui.tela

import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tema.Par
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.domain.orientacao.BibliotecaDeDicas
import com.fksoftwares.focaai.domain.orientacao.EscolhaDeDicaService
import com.fksoftwares.focaai.domain.orientacao.Situacao
import java.time.LocalDateTime

private class Atalho(
    val icone: ImageVector,
    val nome: String,
    val detalhe: String,
    val rota: String,
)

/** O que ajuda em um momento difícil, a um toque, e o que se ajusta de vez em quando. */
@Composable
fun ApoioTela(ambiente: Ambiente, navegador: Navegador) {
    LifecycleResumeEffect(ambiente) {
        ambiente.calma.carregar()
        ambiente.rua.carregar()
        onPauseOrDispose {}
    }
    val painel = ambiente.calma.painel().observar()
    val naRua = ambiente.rua.estado().observar()?.aberta?.isPresent == true
    val perguntas = painel?.decisoes.orEmpty().filter { it.fase().pergunta() }
    PaginaDeAba(t(R.string.apoio)) {
        item(key = "calma") {
            Ferramenta(
                Icons.Rounded.Air,
                t(R.string.decidir_com_calma),
                t(R.string.antes_de_comprar_gastar_mais_responder),
                cores.tarefa,
                Modifier.alvo("calma"),
            ) {
                navegador.ir("calma")
            }
        }
        item(key = "rua") {
            Ferramenta(
                Icons.AutoMirrored.Rounded.DirectionsWalk,
                t(R.string.modo_rua),
                if (naRua) t(R.string.ligado_toque_para_ver_o_que)
                else t(R.string.limite_listas_e_hora_de_voltar),
                cores.alarme,
                Modifier.alvo("rua"),
            ) {
                navegador.ir("rua")
            }
        }
        if (perguntas.isNotEmpty()) {
            item(key = "titulo-perguntas") { Secao(t(R.string.esperando_sua_resposta)) }
            item(key = "perguntas") { ListaDeDecisoes(perguntas, navegador) }
        }
        item(key = "atalhos") {
            val atalhos =
                listOf(
                    Atalho(
                        Icons.Rounded.Gavel,
                        t(R.string.minhas_regras),
                        painel?.regras?.firstOrNull()?.texto()?.ler() ?: t(R.string.nenhuma_ainda),
                        "regras",
                    ),
                    Atalho(
                        Icons.Rounded.History,
                        t(R.string.decisoes),
                        t(R.string.o_que_voce_decidiu_e_se),
                        "decisoes",
                    ),
                    Atalho(
                        Icons.Rounded.Settings,
                        t(R.string.ajustes),
                        t(R.string.avisos_aparencia_backup_manual_e_demonstracao),
                        "ajustes",
                    ),
                )
            GrupoDeLinhas(atalhos, Modifier.alvo("ajustes")) {
                Linha(
                    it.nome,
                    detalhe = it.detalhe,
                    aoTocar = { navegador.ir(it.rota) },
                    inicio = { Selo(it.icone, cores.rotina) },
                    fim = { Seta() },
                )
            }
        }
        item(key = "ideia") { IdeiaDoMomento(navegador) }
    }
}

@Composable
private fun Ferramenta(
    icone: ImageVector,
    nome: String,
    detalhe: String,
    par: Par,
    modifier: Modifier,
    aoTocar: () -> Unit,
) {
    Cartao(modifier, cor = par.fundo, corDoTexto = par.texto, aoTocar = aoTocar) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Selo(icone, Par(par.texto, par.fundo))
            Column(Modifier.weight(1f)) {
                Text(nome, style = MaterialTheme.typography.titleLarge)
                Text(detalhe, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun IdeiaDoMomento(navegador: Navegador) {
    val dica = remember { EscolhaDeDicaService().escolher(LocalDateTime.now()) }
    Cartao {
        Apoio(t(R.string.uma_ideia_para_agora))
        Text(dica.texto(), style = MaterialTheme.typography.titleMedium)
        BotaoSuave(t(R.string.outras_ideias), Modifier.fillMaxWidth()) { navegador.ir("ideias") }
    }
}

/** As ideias por situação. Cada uma termina em algo para fazer. */
@Composable
fun IdeiasTela(navegador: Navegador) {
    var situacao by rememberSaveable { mutableStateOf<Situacao?>(null) }
    fun voltar() {
        if (situacao == null) navegador.voltar() else situacao = null
    }
    BackHandler { voltar() }
    PaginaInterna(t(R.string.ideias), ::voltar) {
        val escolhida = situacao
        if (escolhida == null) {
            Text(t(R.string.o_que_esta_acontecendo), style = MaterialTheme.typography.headlineSmall)
            GrupoDeLinhas(Situacao.entries) {
                Linha(it.nome(), aoTocar = { situacao = it }, fim = { Seta() })
            }
        } else Ideia(escolhida, navegador)
    }
}

@Composable
private fun Ideia(situacao: Situacao, navegador: Navegador) {
    var indice by rememberSaveable(situacao) { mutableIntStateOf(0) }
    val dicas = BibliotecaDeDicas.sobre(situacao)
    val texto = dicas[indice % dicas.size].texto()
    val (acao, rota) =
        when (situacao) {
            Situacao.PRIORIDADES,
            Situacao.ROTINA -> t(R.string.reorganizar_o_dia) to "reorganizar"
            Situacao.IMPULSO -> t(R.string.decidir_com_calma) to "calma"
            Situacao.NOITE -> t(R.string.anotar_o_de_amanha) to "anotar"
            Situacao.COMECAR,
            Situacao.RETOMADA -> t(R.string.ver_minhas_tarefas) to "tudo"
            else -> t(R.string.voltar_ao_meu_dia) to "hoje"
        }
    Destaque {
        Text(situacao.nome(), style = MaterialTheme.typography.labelMedium)
        Text(texto, style = MaterialTheme.typography.headlineSmall)
    }
    BotaoPrincipal(acao, Modifier.fillMaxWidth()) {
        if (rota == "tudo" || rota == "hoje") navegador.aba(rota) else navegador.trocar(rota)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BotaoSuave(t(R.string.outra), Modifier.weight(1f), Icons.Rounded.Refresh) { indice++ }
        Ouvir(texto, Modifier.weight(1f))
    }
}

@Composable
private fun Ouvir(texto: String, modifier: Modifier) {
    val contexto = LocalContext.current
    val idioma = idioma()
    var pronta by remember { mutableStateOf(false) }
    val voz =
        remember(contexto) { TextToSpeech(contexto) { pronta = it == TextToSpeech.SUCCESS } }
    DisposableEffect(voz) { onDispose { voz.shutdown() } }
    if (!pronta) return
    BotaoSuave(t(R.string.ouvir), modifier, Icons.AutoMirrored.Rounded.VolumeUp) {
        voz.language = idioma
        voz.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "ideia")
    }
}
