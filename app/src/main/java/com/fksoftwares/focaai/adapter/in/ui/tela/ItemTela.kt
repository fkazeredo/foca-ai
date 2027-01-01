package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.domain.dia.ItemDoDia
import com.fksoftwares.focaai.domain.dia.Relevancia
import com.fksoftwares.focaai.domain.item.Chamada
import com.fksoftwares.focaai.domain.item.Passo
import com.fksoftwares.focaai.domain.item.TipoDeItem
import com.fksoftwares.focaai.domain.shared.Alcance
import com.fksoftwares.focaai.domain.shared.Id
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** Um item aberto: o que fazer com ele vem primeiro, os detalhes depois. */
@Composable
fun ItemTela(ambiente: Ambiente, navegador: Navegador, id: String, dia: LocalDate) {
    LaunchedEffect(id, dia) { ambiente.item.abrir(Id.de(id), dia) }
    val item = ambiente.item.aberto().observar()?.takeIf { it.tem(Id.de(id)) }
    PaginaInterna(
        item?.tipo()?.nome().orEmpty(),
        navegador::voltar,
        acoes = {
            if (item != null) BotaoDeEditar(item, navegador)
        },
    ) {
        if (item == null) return@PaginaInterna
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Selo(item.tipo().icone(), item.tipo().par())
            Column(Modifier.weight(1f)) {
                Text(item.titulo(), style = MaterialTheme.typography.headlineSmall)
                Apoio((listOf(quando(item)) + item.detalhes()).joinToString(", "))
            }
        }
        if (item.descricao().isNotEmpty())
            Cartao {
                Text(item.descricao(), style = MaterialTheme.typography.bodyLarge)
            }
        val nota = item.plano().detalhes().nota()
        val rotulo = item.tipo().rotuloDaNota()
        if (nota.isNotEmpty() && rotulo != null)
            Cartao {
                Apoio(rotulo)
                Text(nota, style = MaterialTheme.typography.bodyLarge)
            }
        if (item.tipo().atividade()) SemanaDoHabito(item)
        if (item.aberto()) Aberto(item, ambiente, navegador) else Respondido(item, ambiente)
        if (item.repetido())
            Apoio(t(R.string.este_item_foi_anotado_mais_de))
        AvisosJuntos(item, ambiente)
        if (item.item().repete())
            ExcluirAte(t(R.string.excluir), alcancesDeExcluir(item)) {
                ambiente.item.excluir(item, it, navegador::voltar)
            }
        else
            Excluir(t(R.string.excluir), t(R.string.o_que_ja_foi_feito_continua)) {
                ambiente.item.excluir(item, Alcance.TODOS, navegador::voltar)
            }
    }
}

@Composable
private fun quando(item: ItemDoDia): String {
    val quando = item.plano().quando()
    val comeca = item.comeca().orElse(null)
    return when {
        quando.dia().isEmpty -> t(R.string.sem_data)
        comeca == null -> t(R.string.dia_sem_hora, item.dia().curto())
        else -> t(R.string.dia_e_hora, comeca.toLocalDate().curto(), comeca.hora())
    }
}

/** Conta o que aconteceu, sem falar do que faltou. */
@Composable
private fun SemanaDoHabito(item: ItemDoDia) {
    val inicio = item.dia().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val vezes = item.item().feitosEntre(inicio, item.dia()).toInt()
    if (vezes > 0) Apoio(contar(R.plurals.vezes_na_semana, vezes))
}

@Composable
private fun Respondido(item: ItemDoDia, ambiente: Ambiente) {
    Cartao {
        Text(
            item.respondidoEm().orElse(null)?.hora().orEmpty().let {
                when {
                    item.item().fora(item.dia()) -> t(R.string.fora_deste_dia)
                    item.feito() -> t(R.string.feito_as_x, it)
                    else -> t(R.string.pulado_as_x, it)
                }
            },
            style = MaterialTheme.typography.titleMedium,
        )
    }
    BotaoSuave(t(R.string.reabrir), Modifier.fillMaxWidth()) {
        ambiente.item.reabrir(item) { ambiente.item.abrir(item.id(), item.dia()) }
    }
}

@Composable
private fun Aberto(item: ItemDoDia, ambiente: Ambiente, navegador: Navegador) {
    var adiando by remember { mutableStateOf(false) }
    val pista = item.item().pista(item.dia())
    if (pista.isNotEmpty())
        Destaque {
            Text(t(R.string.voce_parou_aqui), style = MaterialTheme.typography.labelMedium)
            Text(pista, style = MaterialTheme.typography.titleMedium)
        }
    Etapas(item) { ambiente.item.alternarEtapa(item, it) }
    if (item.tipo().aceitaFoco()) {
        BotaoPrincipal(t(R.string.comecar), Modifier.fillMaxWidth(), Icons.Rounded.PlayArrow) {
            navegador.ir("comecar/${item.id()}/${item.dia()}")
        }
        BotaoSuave(item.tipo().verbo(), Modifier.fillMaxWidth()) {
            ambiente.item.concluir(item, navegador::voltar)
        }
        BotaoSuave(t(R.string.preciso_de_ajuda), Modifier.fillMaxWidth()) {
            navegador.ir("ajuda/${item.id()}/${item.dia()}")
        }
        VemPrimeiro(item, ambiente)
    } else
        BotaoPrincipal(item.tipo().verbo(), Modifier.fillMaxWidth()) {
            ambiente.item.concluir(item, navegador::voltar)
        }
    if (item.tipo() == TipoDeItem.IDEIA)
        BotaoSuave(t(R.string.virar_tarefa), Modifier.fillMaxWidth()) {
            navegador.trocar("anotar/editar/${item.id()}/TAREFA")
        }
    if (item.comeca().isPresent && item.dia() <= LocalDate.now())
        BotaoDeTexto(t(R.string.mudar_a_hora)) { adiando = true }
    if (item.item().repete())
        BotaoDeTexto(t(R.string.pular_so_hoje)) { ambiente.item.pular(item, navegador::voltar) }
    Chamadas(item, ambiente)
    if (adiando)
        DialogoDeAdiar(item, { adiando = false }) { acao, recado ->
            adiando = false
            ambiente.item.adiar(item, acao, recado, navegador::voltar)
        }
}

/** A escolha da pessoa passa na frente de prazo e consequência. */
@Composable
private fun VemPrimeiro(item: ItemDoDia, ambiente: Ambiente) {
    val primeiro = item.relevancia() == Relevancia.ESCOLHIDA
    item.relevancia().motivo()?.let { Apoio(it) }
    BotaoDeTexto(
        if (primeiro) t(R.string.deixar_a_ordem_normal) else t(R.string.fazer_primeiro_hoje)
    ) {
        ambiente.item.porEmPrimeiro(item, !primeiro)
    }
}

@Composable
fun Etapas(item: ItemDoDia, aoAlternar: (Int) -> Unit) {
    val etapas = item.item().etapas(item.dia()).todas()
    if (etapas.isEmpty()) return
    GrupoDeLinhas(etapas.withIndex().toList()) { (indice, etapa) ->
        Linha(
            etapa.texto(),
            riscado = etapa.feita(),
            inicio = {
                CirculoDeConcluir(etapa.feita(), etapa.texto()) { aoAlternar(indice) }
            },
        )
    }
}

/** A hora de cada chamada, para não haver surpresa. */
@Composable
private fun Chamadas(item: ItemDoDia, ambiente: Ambiente) {
    val preferencias =
        ambiente.ajustes.preferencias().observar() ?: ambiente.ajustes.atuais()
    val chamadas = item.item().chamadas(item.dia(), preferencias.ritmo())
    if (chamadas.isEmpty()) return
    Secao(t(R.string.como_o_app_vai_chamar))
    ListaDeChamadas(item.tipo(), chamadas, item.dia(), comData = true)
    Apoio(t(R.string.quando_voce_responde_ele_para))
}

@Composable
fun ListaDeChamadas(
    tipo: TipoDeItem,
    chamadas: List<Chamada>,
    dia: LocalDate,
    comData: Boolean,
) =
    GrupoDeLinhas(chamadas) { chamada ->
        Linha(
            explicacao(tipo, chamada.passo()),
            detalhe = horaDoAviso(chamada.quando(), dia, comData),
        )
    }

/** O que a pessoa juntou ao resolver um conflito, com o caminho de volta. */
@Composable
private fun AvisosJuntos(item: ItemDoDia, ambiente: Ambiente) {
    val juntos = ambiente.item.juntos().observar().orEmpty()
    if (juntos.isEmpty()) return
    val nomes = juntos.joinToString(", ")
    Apoio(t(R.string.avisa_junto_com_x_quando_tocam, nomes))
    BotaoDeTexto(t(R.string.separar_os_avisos)) { ambiente.item.separarAvisos(item) }
}

/** O que se repete pergunta quais dias mudam, do mesmo jeito que ao excluir. */
@Composable
private fun BotaoDeEditar(item: ItemDoDia, navegador: Navegador) {
    var escolhendo by remember { mutableStateOf(false) }
    IconButton({
        if (item.item().repete()) escolhendo = true
        else navegador.ir("anotar/editar/${item.id()}")
    }) {
        Icon(Icons.Rounded.Edit, t(R.string.editar))
    }
    if (escolhendo)
        DialogoDeAlcance(
            t(R.string.editar_quais_dias),
            t(R.string.editar),
            alcances(
                item,
                t(R.string.o_que_passou_continua_como_foi),
                t(R.string.os_dias_ja_concluidos_nao_mudam),
            ),
            { escolhendo = false },
        ) {
            escolhendo = false
            navegador.ir(rotaDeEdicao(item, it))
        }
}

@Composable
private fun alcancesDeExcluir(item: ItemDoDia) =
    alcances(
        item,
        t(R.string.o_que_passou_continua_na_agenda),
        t(R.string.os_dias_que_passaram_tambem_saem),
    )

/** Só oferece mexer em um dia quando o item está em aberto nele. */
@Composable
private fun alcances(item: ItemDoDia, proximos: String, todos: String): List<Opcao<Alcance>> =
    listOfNotNull(
        Opcao(Alcance.SO_ESTE_DIA, t(R.string.so_este_dia), item.dia().curto())
            .takeIf { item.item().cabeEm(item.dia()) && item.aberto() },
        Opcao(Alcance.ESTE_E_OS_PROXIMOS, t(R.string.este_e_os_proximos), proximos),
        Opcao(Alcance.TODOS, t(R.string.todos_os_dias), todos),
    )

@Composable
private fun explicacao(tipo: TipoDeItem, passo: Passo): String =
    when (passo) {
        Passo.VESPERA,
        Passo.NOTIFICACAO_ANTES -> t(R.string.notificacao_antes)
        Passo.ALARME_ANTES -> t(R.string.alarme_antes)
        Passo.PREPARAR -> t(R.string.hora_de_se_arrumar)
        Passo.SAIR -> t(R.string.hora_de_sair_com_alarme)
        Passo.ABERTURA ->
            if (tipo.tocaNaHora()) t(R.string.na_hora_com_notificacao_e_alarme)
            else t(R.string.notificacao)
        Passo.FIM -> t(R.string.hora_de_parar_com_alarme)
        Passo.DIA_SEGUINTE -> t(R.string.no_dia_seguinte_se_nao_houver)
        Passo.PERGUNTA ->
            if (tipo == TipoDeItem.ACORDAR) t(R.string.o_alarme_toca_de_novo)
            else t(R.string.pergunta_se_deu_certo)
        Passo.INSISTENCIA -> t(R.string.pergunta_por_cima_do_que_estiver)
        Passo.NA_BARRA -> t(R.string.fica_nas_notificacoes_sem_tocar)
        else -> t(R.string.uma_ultima_chance_no_dia)
    }

@Composable
fun <T> ExcluirAte(texto: String, opcoes: List<Opcao<T>>, aoConfirmar: (T) -> Unit) {
    var aberto by remember { mutableStateOf(false) }
    BotaoDeTexto(texto, perigo = true) { aberto = true }
    if (aberto)
        DialogoDeAlcance(
            "$texto?",
            t(R.string.excluir),
            opcoes,
            { aberto = false },
            perigo = true,
        ) {
            aberto = false
            aoConfirmar(it)
        }
}

/** O que se repete pergunta até onde vai. A primeira opção, a menor, já vem marcada. */
@Composable
private fun <T> DialogoDeAlcance(
    titulo: String,
    confirmar: String,
    opcoes: List<Opcao<T>>,
    aoFechar: () -> Unit,
    perigo: Boolean = false,
    aoConfirmar: (T) -> Unit,
) {
    var escolhida by remember { mutableStateOf(opcoes.first().valor) }
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text(titulo) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                ListaDeOpcoes(opcoes, escolhida) { escolhida = it }
            }
        },
        confirmButton = {
            BotaoDeTexto(confirmar, perigo = perigo) { aoConfirmar(escolhida) }
        },
        dismissButton = { BotaoDeTexto(t(R.string.cancelar), aoTocar = aoFechar) },
    )
}

@Composable
fun Excluir(texto: String, explicacao: String, aoConfirmar: () -> Unit) {
    var confirmando by remember { mutableStateOf(false) }
    BotaoDeTexto(texto, perigo = true) { confirmando = true }
    if (confirmando)
        AlertDialog(
            onDismissRequest = { confirmando = false },
            title = { Text("$texto?") },
            text = { Text(explicacao) },
            confirmButton = {
                BotaoDeTexto(t(R.string.excluir), perigo = true) {
                    confirmando = false
                    aoConfirmar()
                }
            },
            dismissButton = { BotaoDeTexto(t(R.string.cancelar)) { confirmando = false } },
        )
}
