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
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.domain.dia.ItemDoDia
import com.fksoftwares.focaai.domain.item.TipoDeItem
import com.fksoftwares.focaai.domain.orientacao.BibliotecaDeDicas
import com.fksoftwares.focaai.domain.orientacao.Situacao
import com.fksoftwares.focaai.domain.shared.Id
import com.fksoftwares.focaai.domain.shared.MetodoDeFoco
import java.time.LocalDate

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
    PaginaInterna(t(R.string.dar_o_primeiro_passo), navegador::voltar) {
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
        if (escolhida != null) BotaoDeTexto(t(R.string.outras_ideias)) { situacao = null }
    }
}

@Composable
private fun PrimeiroPasso(tarefa: ItemDoDia, ambiente: Ambiente, navegador: Navegador) {
    var passo by rememberSaveable { mutableStateOf("") }
    Text(tarefa.titulo(), style = MaterialTheme.typography.headlineSmall)
    Apoio(t(R.string.escolha_um_passo_bem_pequeno_so))
    CampoDeTexto(passo, t(R.string.qual_o_primeiro_passo), ditado = true) { passo = it }
    ListaDeOpcoes(
        listOf(
            t(R.string.abrir_o_arquivo),
            t(R.string.separar_o_material),
            t(R.string.ler_o_comeco),
            t(R.string.escrever_uma_linha),
        )
            .map { Opcao(it, it) },
        passo,
    ) {
        passo = it
    }
    BotaoPrincipal(
        t(R.string.comecar_por_5_minutos),
        Modifier.fillMaxWidth(),
        Icons.Rounded.PlayArrow,
        ativo = passo.isNotBlank(),
    ) {
        ambiente.item.comecarPor(tarefa, passo) {
            ambiente.foco.comecar(tarefa, MetodoDeFoco.INICIO_CURTO) { navegador.trocar("foco") }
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
            Situacao.ROTINA -> t(R.string.reorganizar_o_dia) to "reorganizar"
            Situacao.IMPULSO -> t(R.string.fazer_uma_pausa) to "minuto"
            Situacao.NOITE -> t(R.string.anotar_o_de_amanha) to "anotar"
            Situacao.COMECAR,
            Situacao.RETOMADA -> t(R.string.ver_minhas_tarefas) to "tudo"
            else -> t(R.string.voltar_ao_meu_dia) to "hoje"
        }
    Destaque(Modifier.alvo("dica")) {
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
        voz.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "dica")
    }
}
