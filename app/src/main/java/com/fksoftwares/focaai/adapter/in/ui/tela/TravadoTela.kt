package com.fksoftwares.focaai.adapter.`in`.ui.tela

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.domain.dia.ItemDoDia
import com.fksoftwares.focaai.domain.foco.MetodoDeFoco
import com.fksoftwares.focaai.domain.item.TipoDeItem
import com.fksoftwares.focaai.domain.orientacao.BibliotecaDeDicas
import com.fksoftwares.focaai.domain.orientacao.Situacao
import com.fksoftwares.focaai.domain.shared.Id
import java.time.LocalDate

private val Movimentos =
    listOf("Abrir o arquivo", "Separar o material", "Ler o começo", "Escrever uma linha")

/** Termina em uma ação: escolher um passo menor e começar por cinco minutos. */
@Composable
fun TravadoTela(ambiente: Ambiente, navegador: Navegador, id: String?, dia: LocalDate?) {
    var situacao by rememberSaveable { mutableStateOf<Situacao?>(Situacao.COMECAR) }
    LaunchedEffect(id) {
        if (id != null && dia != null) ambiente.item.abrir(Id.de(id), dia)
        else ambiente.hoje.carregar()
    }
    val aberto = ambiente.item.aberto().observar()?.takeIf { it.id().valor() == id }
    val hoje = ambiente.hoje.estado().observar()
    val tarefa =
        if (id != null) aberto
        else
            hoje?.dia()?.itens()?.firstOrNull {
                it.tipo() == TipoDeItem.TAREFA && it.aberto()
            }
    PaginaInterna("Destravar", navegador::voltar) {
        val escolhida = situacao
        when {
            escolhida == null ->
                GrupoDeLinhas(Situacao.entries) {
                    Linha(it.nome(), aoTocar = { situacao = it }, fim = { Seta() })
                }
            escolhida == Situacao.COMECAR && tarefa != null ->
                PrimeiroPasso(tarefa, ambiente, navegador)
            else -> Orientacao(escolhida, navegador)
        }
        if (escolhida != null) BotaoDeTexto("Outras ideias") { situacao = null }
    }
}

@Composable
private fun PrimeiroPasso(tarefa: ItemDoDia, ambiente: Ambiente, navegador: Navegador) {
    var passo by rememberSaveable { mutableStateOf("") }
    Text(tarefa.titulo(), style = MaterialTheme.typography.headlineSmall)
    Apoio("Escolha um movimento bem pequeno. Só ele, por cinco minutos.")
    CampoDeTexto(passo, "Qual o primeiro movimento?", ditado = true) { passo = it }
    Opcoes(Movimentos.map { it to it }, passo) { passo = it }
    BotaoPrincipal(
        "Começar por 5 minutos",
        Modifier.fillMaxWidth(),
        Icons.Rounded.PlayArrow,
        ativo = passo.isNotBlank(),
    ) {
        ambiente.item.comecarPor(tarefa, passo) {
            ambiente.foco.comecar(tarefa, MetodoDeFoco.INICIO) { navegador.trocar("foco") }
        }
    }
}

@Composable
private fun Orientacao(situacao: Situacao, navegador: Navegador) {
    var indice by rememberSaveable(situacao) { mutableIntStateOf(0) }
    val dicas = BibliotecaDeDicas.sobre(situacao)
    val texto = dicas[indice % dicas.size].texto()
    val (acao, rota) =
        when (situacao) {
            Situacao.PRIORIDADES,
            Situacao.ROTINA -> "Reorganizar o dia" to "reorganizar"
            Situacao.IMPULSO -> "Fazer uma pausa" to "minuto"
            Situacao.NOITE -> "Anotar o de amanhã" to "anotar"
            Situacao.COMECAR,
            Situacao.RETOMADA -> "Ver minhas tarefas" to "tudo"
            else -> "Voltar ao meu dia" to "hoje"
        }
    Destaque(Modifier.alvo("dica")) {
        Text(situacao.nome(), style = MaterialTheme.typography.labelMedium)
        Text(texto, style = MaterialTheme.typography.headlineSmall)
    }
    BotaoPrincipal(acao, Modifier.fillMaxWidth()) {
        if (rota == "tudo" || rota == "hoje") navegador.aba(rota) else navegador.trocar(rota)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BotaoSuave("Outra", Modifier.weight(1f), Icons.Rounded.Refresh) { indice++ }
        Ouvir(texto, Modifier.weight(1f))
    }
}

@Composable
private fun Ouvir(texto: String, modifier: Modifier) {
    val contexto = LocalContext.current
    var pronta by remember { mutableStateOf(false) }
    val voz =
        remember(contexto) { TextToSpeech(contexto) { pronta = it == TextToSpeech.SUCCESS } }
    DisposableEffect(voz) { onDispose { voz.shutdown() } }
    if (!pronta) return
    BotaoSuave("Ouvir", modifier, Icons.AutoMirrored.Rounded.VolumeUp) {
        voz.language = Portugues
        voz.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "dica")
    }
}
