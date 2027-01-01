package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.fksoftwares.focaai.domain.dia.Dia
import com.fksoftwares.focaai.domain.dia.ItemDoDia
import com.fksoftwares.focaai.domain.dia.ProximaAcao
import com.fksoftwares.focaai.domain.dia.Relevancia
import com.fksoftwares.focaai.domain.item.Acao
import com.fksoftwares.focaai.domain.item.TipoDeItem
import kotlinx.coroutines.delay

private const val MAXIMO_SEM_HORA = 5
private const val UM_MINUTO = 60_000L
private const val TEMPO_DO_GIRO = 600L

/** Um intervalo menor não vale um aviso. */
private const val UMA_HORA = 60L

/** Hoje no meio do caminho: uma página para trás e algumas semanas para a frente. */
@Composable
fun HojeTela(ambiente: Ambiente, navegador: Navegador) {
    LifecycleResumeEffect(ambiente) {
        ambiente.hoje.carregar()
        ambiente.guardados.carregar()
        onPauseOrDispose {}
    }
    AtualizarComOTempo(ambiente)
    var adiando by remember { mutableStateOf<ItemDoDia?>(null) }
    val hoje = ambiente.hoje.estado().observar() ?: return
    val guardados = ambiente.guardados.estado().observar()
    val dias = hoje.dias()
    val paginas =
        rememberPagerState(dias.indexOfFirst { it.data() == hoje.dia().data() }) { dias.size }
    PuxarParaAtualizar(ambiente.hoje::atualizar) {
        Column(Modifier.fillMaxSize()) {
            val aVista = dias[paginas.currentPage].data()
            Column(Modifier.padding(start = Margem, end = Margem, top = 16.dp, bottom = 10.dp)) {
                CabecalhoDeAba(aVista.titulo(), navegador, aVista.abaixoDoTitulo()) {
                    Sino(hoje.silencio().isPresent, navegador)
                }
                // O que está guardado não é de um dia: os botões são só de hoje.
                if (aVista == hoje.dia().data())
                    BotoesDoGuardado(guardados, navegador)
            }
            HorizontalPager(paginas, Modifier.weight(1f)) {
                val dia = dias[it]
                if (dia.data() == hoje.dia().data())
                    DiaDeHoje(hoje, ambiente, navegador) { item -> adiando = item }
                else OutroDia(dia, hoje, ambiente, navegador)
            }
        }
    }
    adiando?.let { item ->
        DialogoDeAdiar(item, { adiando = null }) { acao, recado ->
            adiando = null
            ambiente.hoje.adiar(item, acao, recado)
        }
    }
}

/** Uma página. O espaço embaixo é o do botão de anotar. */
@Composable
private fun Pagina(rolagem: LazyListState, conteudo: LazyListScope.() -> Unit) =
    LazyColumn(
        Modifier.fillMaxSize(),
        rolagem,
        PaddingValues(start = Margem, end = Margem, bottom = 104.dp),
        content = conteudo,
    )

@Composable
private fun DiaDeHoje(
    hoje: Hoje,
    ambiente: Ambiente,
    navegador: Navegador,
    aoAdiar: (ItemDoDia) -> Unit,
) {
    val avisos = avisos(hoje, ambiente, navegador)
    val (antes, depois) =
        hoje.naLinhaDoTempo().partition { !it.comeca().get().isAfter(hoje.agora()) }
    val semResposta = hoje.faltaConfirmar()
    val naHora = hoje.remediosEmFalta().mapNotNull { hoje.horaDoRemedio(it).orElse(null) }
    val semOutroHorario = hoje.remediosEmFalta().filter { hoje.horaDoRemedio(it).isEmpty }
    // Sem avisos no alto, a tela já abre perto do que fazer agora.
    val inicio = if (avisos.isEmpty()) maxOf(0, antes.size - 1) else 0
    var todas by rememberSaveable { mutableStateOf(false) }
    Pagina(rememberLazyListState(inicio)) {
        if (avisos.isNotEmpty())
            item(key = "avisos") {
                GrupoDeLinhas(avisos, Modifier.padding(bottom = 16.dp).alvo("sobreposicoes")) {
                    it()
                }
            }
        itemsIndexed(antes, { _, item -> chave(item) }) { indice, item ->
            val falta = if (item in semResposta) t(R.string.falta_confirmar) else null
            Momento(
                item,
                NaLinha(passou = true, primeiro = indice == 0, ultimo = false),
                ambiente,
                navegador,
                falta,
                comprar = item in naHora,
            )
        }
        items(semOutroHorario, { "comprar-$it" }) { nome ->
            SobreALinha(antes.isEmpty(), depois.isEmpty()) { FaixaDeCompra(nome, ambiente) }
        }
        item(key = "agora") {
            SobreALinha(antes.isEmpty(), depois.isEmpty()) {
                Agora(hoje, ambiente, navegador, aoAdiar)
            }
        }
        depois.forEachIndexed { indice, item ->
            val livre = if (indice == 0) 0 else hoje.dia().livreAntesDe(item)
            if (livre >= UMA_HORA)
                item(key = "livre-${chave(item)}") { TempoLivre(livre) }
            item(key = chave(item)) {
                Momento(
                    item,
                    NaLinha(passou = false, primeiro = false, ultimo = indice == depois.size - 1),
                    ambiente,
                    navegador,
                    modifier = if (indice == 0) Modifier.alvo("daqui") else Modifier,
                    comprar = item in naHora,
                )
            }
        }
        semHora(hoje.semHora(), todas, { todas = true }, ambiente, navegador)
        if (hoje.poucaEnergia())
            item(key = "pouca-energia") {
                BotaoDeTexto(t(R.string.so_o_essencial_ate_amanha_mostrar)) {
                    ambiente.hoje.mostrarTudo()
                }
            }
        item(key = "reorganizar") {
            Reorganizar(hoje.deAntes().size, "reorganizar", navegador)
        }
    }
}

@Composable
private fun OutroDia(dia: Dia, hoje: Hoje, ambiente: Ambiente, navegador: Navegador) {
    val passou = dia.data().isBefore(hoje.dia().data())
    val feriado = dia.feriado().orElse(null)
    val itens = dia.comHora()
    var todas by rememberSaveable { mutableStateOf(false) }
    Pagina(rememberLazyListState()) {
        if (feriado != null)
            item(key = "feriado") {
                Box(Modifier.padding(bottom = 16.dp)) {
                    LinhaDoFeriado(dia.data(), feriado, navegador)
                }
            }
        if (dia.itens().isEmpty())
            item(key = "livre") {
                Apoio(t(R.string.nada_marcado_neste_dia), Modifier.padding(bottom = 16.dp))
            }
        itens.forEachIndexed { indice, item ->
            val livre = if (passou) 0 else dia.livreAntesDe(item)
            if (livre >= UMA_HORA)
                item(key = "livre-${chave(item)}") { TempoLivre(livre) }
            item(key = chave(item)) {
                val falta =
                    if (passou && item.aberto() && item.tipo().pedeResposta())
                        t(R.string.falta_confirmar)
                    else null
                Momento(
                    item,
                    NaLinha(passou, indice == 0, indice == itens.size - 1),
                    ambiente,
                    navegador,
                    falta,
                )
            }
        }
        semHora(dia.semHora(), todas, { todas = true }, ambiente, navegador)
        if (!passou)
            item(key = "reorganizar") {
                Reorganizar(0, "reorganizar/${dia.data()}", navegador)
            }
    }
}

private fun chave(item: ItemDoDia) = "${item.id()}-${item.dia()}"

private fun LazyListScope.semHora(
    itens: List<ItemDoDia>,
    todas: Boolean,
    aoVerTodas: () -> Unit,
    ambiente: Ambiente,
    navegador: Navegador,
) {
    if (itens.isEmpty()) return
    item(key = "sem-hora") {
        Secao(t(R.string.sem_hora), Modifier.padding(bottom = EntrePartes))
    }
    val abertos = itens.filter { it.aberto() }
    val quantas = if (todas) abertos.size else MAXIMO_SEM_HORA
    val aVista = abertos.take(quantas) + itens.filter { !it.aberto() }
    items(aVista, ::chave) { Momento(it, null, ambiente, navegador) }
    if (abertos.size > quantas)
        item(key = "ver-todas") { BotaoDeTexto(t(R.string.ver_todas), aoTocar = aoVerTodas) }
}

@Composable
private fun Momento(
    item: ItemDoDia,
    lugar: NaLinha?,
    ambiente: Ambiente,
    navegador: Navegador,
    falta: String? = null,
    modifier: Modifier = Modifier,
    comprar: Boolean = false,
) {
    val respondido = item.respondidoEm().orElse(null)?.hora().orEmpty()
    val detalhes =
        when {
            comprar -> listOf(t(R.string.falta_comprar))
            item.feito() -> listOf(t(R.string.feito_as_x, respondido))
            !item.aberto() -> listOf(t(R.string.pulado_as_x, respondido))
            else ->
                listOfNotNull(falta, prioridade(item)) +
                    item.detalhes() +
                    listOfNotNull(madrugada(item))
        }
    MomentoDoDia(
        item,
        detalhes.joinToString(", "),
        lugar,
        aoMarcar = {
            if (item.aberto()) ambiente.hoje.concluir(item)
            else ambiente.item.reabrir(item, ambiente.hoje::carregar)
        },
        aoAbrir = { navegador.ir(item.rota()) },
        modifier = modifier,
        faltaComprar =
            if (comprar)
                ({
                    BotaoDeCompra(
                        item.titulo(),
                        ambiente,
                        Modifier.fillMaxWidth().padding(top = 8.dp),
                    )
                })
            else null,
    )
}

/** O que a pessoa precisa saber antes de olhar o dia, em um cartão só. */
@Composable
private fun avisos(
    hoje: Hoje,
    ambiente: Ambiente,
    navegador: Navegador,
): List<@Composable () -> Unit> {
    val feriado = hoje.dia().feriado().orElse(null)
    val data = hoje.dia().data()
    return buildList {
        hoje.silencio().ifPresent { silencio ->
            add {
                LinhaDeAviso(
                    Icons.Rounded.NotificationsOff,
                    cores.tarefa,
                    silencio.resumo(),
                    t(R.string.os_avisos_chegam_sem_som),
                    { navegador.ir("silencio") },
                    listOf(
                        t(R.string.desligar) to {
                            ambiente.silencio.desligar(ambiente.hoje::carregar)
                        }
                    ),
                )
            }
        }
        if (feriado != null) add { AvisoDeFeriado(data, feriado, navegador) }
        porTipo(hoje.sobreposicoes()).forEach { pares ->
            add { AvisoDeSobreposicao(pares, "sobreposicoes", navegador) }
        }
        hoje.decisao().ifPresent { pauta ->
            add { AvisoDeDecisao(pauta, ambiente, navegador, ambiente.hoje::carregar) }
        }
        if (hoje.decisao().isEmpty)
            hoje.sugestao().ifPresent { sugestao ->
                add { AvisoDeSugestao(sugestao, ambiente, navegador, ambiente.hoje::carregar) }
            }
        // Em um feriado, a pessoa acabou de dizer quais ficam de fora.
        if (feriado == null)
            hoje.desligadas().forEach { rotina ->
                add {
                    LinhaDeAviso(
                        Icons.Rounded.Repeat,
                        cores.rotina,
                        t(R.string.x_esta_desligada_hoje, rotina.nome().texto()),
                        t(R.string.os_itens_dela_nao_tocam),
                        { navegador.aba("rotinas") },
                        listOf(
                            t(R.string.religar) to { ambiente.hoje.religar(rotina, data) },
                        ),
                    )
                }
            }
        if (hoje.naRua())
            add {
                LinhaDeAviso(
                    Icons.AutoMirrored.Rounded.DirectionsWalk,
                    cores.tarefa,
                    t(R.string.modo_rua_ligado),
                    t(R.string.ligado_toque_para_ver_o_que_2),
                    { navegador.ir("rua") },
                )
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

/** Sempre no fim do dia: o plano pode mudar mesmo sem nada atrasado. */
@Composable
private fun Reorganizar(deOutrosDias: Int, rota: String, navegador: Navegador) =
    GrupoDeLinhas(listOf(deOutrosDias), Modifier.padding(top = EntrePartes)) { quantos ->
        Linha(
            t(R.string.reorganizar_o_dia),
            detalhe =
                if (quantos > 0) t(R.string.x_de_outros_dias, quantos)
                else t(R.string.o_dia_mudou_o_plano_tambem),
            aoTocar = { navegador.ir(rota) },
            inicio = { Selo(Icons.Rounded.Refresh, cores.alarme) },
            fim = { Seta() },
        )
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
            val descricao = proxima?.item()?.descricao().orEmpty()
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
    if (item.tipo().aceitaAjuda() && !item.tipo().atividade())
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

/** Só o que não aparece de outro jeito: o prazo já está nos detalhes. */
@Composable
private fun prioridade(item: ItemDoDia): String? =
    item.relevancia()
        .takeIf { it == Relevancia.ESCOLHIDA || it == Relevancia.TEM_CONSEQUENCIA }
        ?.motivo()

/** Dormir à 1:00 aparece no fim de hoje, mas acontece depois da meia-noite. */
@Composable
private fun madrugada(item: ItemDoDia): String? =
    if (item.plano().quando().madrugada()) t(R.string.x_na_madrugada_seguinte) else null

@Composable
fun DialogoDeAdiar(
    item: ItemDoDia,
    aoFechar: () -> Unit,
    aoEscolher: (Acao, Int) -> Unit,
) {
    val repete = item.item().repete()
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
