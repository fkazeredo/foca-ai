package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.application.port.`in`.Hoje
import com.fksoftwares.focaai.domain.dia.ItemDoDia
import com.fksoftwares.focaai.domain.dia.ProximaAcao
import com.fksoftwares.focaai.domain.dia.Relevancia
import com.fksoftwares.focaai.domain.item.Acao
import com.fksoftwares.focaai.domain.item.TipoDeItem
import kotlinx.coroutines.delay

private const val MAXIMO_QUANDO_DER = 5
private const val UM_MINUTO = 60_000L
private const val TEMPO_DO_GIRO = 600L

@Composable
fun HojeTela(ambiente: Ambiente, navegador: Navegador) {
    LifecycleResumeEffect(ambiente) {
        ambiente.hoje.carregar()
        onPauseOrDispose {}
    }
    AtualizarComOTempo(ambiente)
    var verFeitos by rememberSaveable { mutableStateOf(false) }
    var adiando by remember { mutableStateOf<ItemDoDia?>(null) }
    val hoje = ambiente.hoje.estado().observar() ?: return
    val data = hoje.dia().data().longo()
    val feriado = hoje.dia().feriado().orElse(null)
    PuxarParaAtualizar(ambiente.hoje::atualizar) {
        PaginaDeAba(t(R.string.hoje), navegador, sobre = data) {
            if (feriado != null)
                item(key = "feriado") { LinhaDoFeriado(hoje.dia().data(), feriado, navegador) }
            if (hoje.naRua()) item(key = "rua") { FaixaDaRua(navegador) }
            item(key = "agora") { Agora(hoje, ambiente, navegador) { adiando = it } }
            if (hoje.remediosEmFalta().isNotEmpty())
                item(key = "comprar-remedio") {
                    CartaoComprarRemedio(
                        hoje.remediosEmFalta(),
                        ambiente,
                        Modifier.alvo("comprar-remedio"),
                    )
                }
            if (hoje.sobreposicoes().isNotEmpty())
                item(key = "sobreposicoes") {
                    LinhaDasSobreposicoes(
                        hoje.sobreposicoes(),
                        "sobreposicoes",
                        navegador,
                        Modifier.alvo("sobreposicoes"),
                    )
                }
            hoje.decisao().ifPresent { pauta ->
                item(key = "decisao") {
                    CartaoDaDecisao(pauta, ambiente, navegador, ambiente.hoje::carregar)
                }
            }
            if (hoje.decisao().isEmpty)
                hoje.sugestao().ifPresent { sugestao ->
                    item(key = "sugestao") {
                        CartaoDaSugestao(sugestao, ambiente, navegador, ambiente.hoje::carregar)
                    }
                }
            // Em um feriado, a pessoa acabou de dizer quais ficam de fora.
            val desligadas = if (feriado != null) emptyList() else hoje.desligadas()
            desligadas.forEach { rotina ->
                item(key = "desligada-${rotina.id()}") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Apoio(
                            t(R.string.x_esta_desligada_hoje, rotina.nome().texto()),
                            Modifier.weight(1f),
                        )
                        BotaoDeTexto(t(R.string.religar)) {
                            ambiente.hoje.religar(rotina, hoje.dia().data())
                        }
                    }
                }
            }
            lista(R.string.falta_confirmar, hoje.faltaConfirmar(), ambiente, navegador)
            lista(R.string.mais_tarde, hoje.daquiParaFrente(), ambiente, navegador, "daqui")
            quandoDer(hoje, ambiente, navegador)
            if (hoje.poucaEnergia())
                item(key = "pouca-energia") {
                    BotaoDeTexto(t(R.string.so_o_essencial_ate_amanha_mostrar)) {
                        ambiente.hoje.mostrarTudo()
                    }
                }
            else lista(R.string.amanha, hoje.amanha(), ambiente, navegador)
            item(key = "reorganizar") { Reorganizar(hoje.deAntes().size, navegador) }
            if (!hoje.poucaEnergia())
                feitos(hoje, verFeitos, ambiente) { verFeitos = !verFeitos }
        }
    }
    adiando?.let { item ->
        DialogoDeAdiar(item, { adiando = null }) { acao, recado ->
            adiando = null
            ambiente.hoje.adiar(item, acao, recado)
        }
    }
}

/** A cada minuto, com a tela aberta: a hora passa, e o que é "agora" muda com ela. */
@Composable
private fun AtualizarComOTempo(ambiente: Ambiente) {
    val dono = LocalLifecycleOwner.current
    LaunchedEffect(ambiente, dono) {
        dono.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(UM_MINUTO)
                ambiente.hoje.carregar()
            }
        }
    }
}

/** O gesto do Android para quando algo parecer parado. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PuxarParaAtualizar(aoPuxar: () -> Unit, conteudo: @Composable () -> Unit) {
    var atualizando by remember { mutableStateOf(false) }
    LaunchedEffect(atualizando) {
        if (!atualizando) return@LaunchedEffect
        aoPuxar()
        delay(TEMPO_DO_GIRO)
        atualizando = false
    }
    PullToRefreshBox(atualizando, { atualizando = true }) { conteudo() }
}

/** Sempre no mesmo lugar: o dia pode mudar mesmo sem nada atrasado. */
@Composable
private fun Reorganizar(deOutrosDias: Int, navegador: Navegador) =
    GrupoDeLinhas(listOf(deOutrosDias)) { quantos ->
        Linha(
            t(R.string.reorganizar_o_dia),
            detalhe =
                if (quantos > 0) t(R.string.x_de_outros_dias, quantos)
                else t(R.string.o_dia_mudou_o_plano_tambem),
            aoTocar = { navegador.ir("reorganizar") },
            inicio = { Selo(Icons.Rounded.Refresh, cores.alarme) },
            fim = { Seta() },
        )
    }

@Composable
private fun FaixaDaRua(navegador: Navegador) {
    Destaque {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Rounded.DirectionsWalk, null)
            Text(
                t(R.string.modo_rua_ligado),
                Modifier.weight(1f).padding(horizontal = 12.dp),
                style = MaterialTheme.typography.titleSmall,
            )
            BotaoSuave(t(R.string.abrir)) { navegador.ir("rua") }
        }
    }
}

@Composable
private fun Agora(
    hoje: Hoje,
    ambiente: Ambiente,
    navegador: Navegador,
    aoAdiar: (ItemDoDia) -> Unit,
) {
    val sessao = hoje.sessao().orElse(null)
    val proxima = hoje.proximaAcao().orElse(null)
    Surface(
        Modifier.fillMaxWidth().alvo("agora"),
        shape = MaterialTheme.shapes.extraLarge,
        color = cores.agora.fundo,
        contentColor = cores.agora.texto,
    ) {
        Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                situacao(hoje, proxima, sessao != null),
                style = MaterialTheme.typography.labelMedium,
                color = cores.agoraSuave,
            )
            Text(
                sessao?.titulo()
                    ?: proxima?.item()?.titulo()
                    ?: t(R.string.qual_seu_proximo_objetivo),
                style = MaterialTheme.typography.headlineSmall,
            )
            val descricao = proxima?.item()?.item()?.descricao().orEmpty()
            if (sessao == null && descricao.isNotEmpty())
                Text(
                    descricao,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            when {
                sessao != null ->
                    BotaoDoCartao(t(R.string.voltar_ao_foco), Modifier.fillMaxWidth()) {
                        navegador.ir("foco")
                    }
                proxima == null ->
                    BotaoDoCartao(t(R.string.anotar), Modifier.fillMaxWidth()) {
                        navegador.ir("anotar")
                    }
                else -> Acoes(proxima, ambiente, navegador, aoAdiar)
            }
        }
    }
}

@Composable
private fun situacao(hoje: Hoje, proxima: ProximaAcao?, emFoco: Boolean): String {
    val livre =
        hoje.livreAte().orElse(null)?.let { t(R.string.livre_ate_x, it.hora()) }
            ?: t(R.string.o_resto_do_dia_e_seu)
    return when {
        emFoco -> t(R.string.em_foco)
        proxima == null -> livre
        proxima.motivo() == ProximaAcao.Motivo.CHEGOU -> t(R.string.agora)
        proxima.motivo() == ProximaAcao.Motivo.FIM_DA_NOITE ->
            t(R.string.ainda_nesta_noite_as_x, proxima.item().comeca().get().hora())
        else ->
            listOf(livre, proxima.item().relevancia().motivo() ?: t(R.string.cabe_agora))
                .joinToString(". ")
    }
}

@Composable
private fun Acoes(
    proxima: ProximaAcao,
    ambiente: Ambiente,
    navegador: Navegador,
    aoAdiar: (ItemDoDia) -> Unit,
) {
    val item = proxima.item()
    val apoio =
        item.proximoPasso().orElse(null)?.let { t(R.string.proximo_passo_x, it) }
            ?: item.detalhes().joinToString(", ").ifEmpty { null }
    if (apoio != null) Text(apoio, color = cores.agoraSuave)
    when (item.tipo()) {
        TipoDeItem.TAREFA ->
            BotaoDoCartao(
                t(R.string.comecar),
                Modifier.fillMaxWidth().alvo("comecar"),
                Icons.Rounded.PlayArrow,
            ) {
                navegador.ir("comecar/${item.id()}/${item.dia()}")
            }
        TipoDeItem.LEMBRETE ->
            BotaoDoCartao(t(R.string.vou_fazer_agora), Modifier.fillMaxWidth()) {
                ambiente.hoje.adiar(item, Acao.VOU_AGORA, R.string.combinado_volto_em_10_minutos)
            }
        else ->
            BotaoDoCartao(item.tipo().verbo(), Modifier.fillMaxWidth()) {
                ambiente.hoje.concluir(item)
            }
    }
    if (item.tipo().aceitaAjuda())
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ContornoDoCartao(item.tipo().verbo(), Modifier.weight(1f)) {
                ambiente.hoje.concluir(item)
            }
            if (item.tipo() == TipoDeItem.TAREFA)
                ContornoDoCartao(t(R.string.preciso_de_ajuda), Modifier.weight(2f)) {
                    navegador.ir("ajuda/${item.id()}/${item.dia()}")
                }
        }
    if (proxima.motivo() == ProximaAcao.Motivo.CHEGOU)
        ContornoDoCartao(t(R.string.agora_nao), Modifier.fillMaxWidth()) { aoAdiar(item) }
}

@Composable
private fun BotaoDoCartao(
    texto: String,
    modifier: Modifier = Modifier,
    icone: ImageVector? = null,
    aoTocar: () -> Unit,
) {
    Button(
        aoTocar,
        modifier.heightIn(min = 56.dp),
        shape = MaterialTheme.shapes.small,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = cores.agora.texto,
                contentColor = cores.agora.fundo,
            ),
    ) {
        if (icone != null) Icon(icone, null, Modifier.padding(end = 8.dp))
        Text(texto)
    }
}

@Composable
private fun ContornoDoCartao(texto: String, modifier: Modifier, aoTocar: () -> Unit) {
    OutlinedButton(
        aoTocar,
        modifier.heightIn(min = 52.dp),
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(2.dp, cores.agoraSuave.copy(alpha = 0.6f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = cores.agora.texto),
        contentPadding = PaddingValues(horizontal = 10.dp),
    ) {
        Text(texto, maxLines = 1)
    }
}

private fun LazyListScope.lista(
    @StringRes titulo: Int,
    itens: List<ItemDoDia>,
    ambiente: Ambiente,
    navegador: Navegador,
    alvo: String? = null,
) {
    if (itens.isEmpty()) return
    item(key = "titulo-$titulo") { Secao(t(titulo)) }
    item(key = "lista-$titulo") {
        GrupoDeLinhas(itens, if (alvo == null) Modifier else Modifier.alvo(alvo)) {
            LinhaDoDia(it, ambiente, navegador)
        }
    }
}

/** Só o que não aparece de outro jeito: o prazo já está nos detalhes. */
@Composable
private fun prioridade(item: ItemDoDia): String? =
    item.relevancia()
        .takeIf { it == Relevancia.ESCOLHIDA || it == Relevancia.TEM_CONSEQUENCIA }
        ?.motivo()

/** Dormir à 1:00 aparece no fim de hoje, mas acontece depois da meia-noite. */
@Composable
private fun madrugada(item: ItemDoDia): String? =
    if (item.item().plano().quando().madrugada()) t(R.string.x_na_madrugada_seguinte) else null

/** Concluir fica à esquerda, longe do botão de anotar. */
@Composable
private fun LinhaDoDia(item: ItemDoDia, ambiente: Ambiente, navegador: Navegador) {
    Linha(
        item.titulo(),
        detalhe =
            (listOfNotNull(prioridade(item)) + item.detalhes() + listOfNotNull(madrugada(item)))
                .joinToString(", "),
        riscado = !item.aberto(),
        aoTocar = { navegador.ir(item.rota()) },
        inicio = {
            CirculoDeConcluir(!item.aberto(), item.titulo()) {
                if (item.aberto()) ambiente.hoje.concluir(item)
                else ambiente.item.reabrir(item, ambiente.hoje::carregar)
            }
        },
        fim = {
            val hora = if (item.aberto()) item.comeca() else item.respondidoEm()
            if (hora.isPresent)
                Text(hora.get().hora(), style = MaterialTheme.typography.labelLarge)
            Surface(
                Modifier.width(6.dp).height(34.dp),
                shape = CircleShape,
                color = item.tipo().par().texto,
            ) {}
        },
    )
}

private fun LazyListScope.quandoDer(hoje: Hoje, ambiente: Ambiente, navegador: Navegador) {
    val emAgora = hoje.proximaAcao().map { it.item().id() }.orElse(null)
    val itens =
        hoje.dia().quandoDer().filter {
            it.id() != emAgora &&
                (!hoje.poucaEnergia() || it.relevancia().importa())
        }
    lista(R.string.sem_hora, itens.take(MAXIMO_QUANDO_DER), ambiente, navegador, "quando-der")
    if (itens.size > MAXIMO_QUANDO_DER)
        item(key = "ver-todas") { BotaoDeTexto(t(R.string.ver_todas)) { navegador.aba("tudo") } }
}

private fun LazyListScope.feitos(
    hoje: Hoje,
    aberto: Boolean,
    ambiente: Ambiente,
    aoAlternar: () -> Unit,
) {
    val feitos = hoje.dia().feitos().sortedBy { it.respondidoEm().orElse(hoje.agora()) }
    if (feitos.isEmpty()) return
    item(key = "feitos") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Apoio(
                contar(R.plurals.resolvidos_hoje, feitos.size),
                Modifier.weight(1f),
            )
            BotaoDeTexto(
                if (aberto) t(R.string.esconder) else t(R.string.ver),
                aoTocar = aoAlternar,
            )
        }
    }
    if (aberto)
        item(key = "lista-feitos") {
            GrupoDeLinhas(feitos) { item ->
                Linha(
                    item.titulo(),
                    detalhe =
                        item.respondidoEm().orElse(null)?.hora().orEmpty().let {
                            if (item.feito()) it else t(R.string.pulado_as_x, it)
                        },
                    riscado = true,
                    inicio = {
                        CirculoDeConcluir(true, item.titulo()) {
                            ambiente.item.reabrir(item, ambiente.hoje::carregar)
                        }
                    },
                )
            }
        }
}

@Composable
fun DialogoDeAdiar(
    item: ItemDoDia,
    aoFechar: () -> Unit,
    aoEscolher: (Acao, Int) -> Unit,
) {
    val repete = item.item().plano().repete()
    val opcoes =
        listOf(
            Triple(t(R.string.em_10_minutos), Acao.EM_10_MIN, R.string.volto_em_10_minutos),
            if (repete)
                Triple(t(R.string.em_30_minutos), Acao.EM_30_MIN, R.string.volto_em_30_minutos)
            else Triple(t(R.string.mais_tarde), Acao.MAIS_TARDE, R.string.volto_mais_tarde),
            if (repete) Triple(t(R.string.pular_so_hoje), Acao.PULAR, R.string.pulado_so_hoje)
            else Triple(t(R.string.amanha), Acao.AMANHA, R.string.fica_para_amanha),
        )
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text(t(R.string.quando_eu_volto)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                opcoes.forEach { (nome, acao, recado) ->
                    BotaoSuave(nome, Modifier.fillMaxWidth()) { aoEscolher(acao, recado) }
                }
            }
        },
        confirmButton = { BotaoDeTexto(t(R.string.cancelar), aoTocar = aoFechar) },
    )
}
