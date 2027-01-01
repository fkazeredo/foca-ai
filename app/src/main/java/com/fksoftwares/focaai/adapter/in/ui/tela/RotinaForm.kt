package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Cadastro
import com.fksoftwares.focaai.application.port.`in`.ItemDaRotina
import com.fksoftwares.focaai.domain.item.Item
import com.fksoftwares.focaai.domain.item.TipoDeItem
import com.fksoftwares.focaai.domain.item.Vocabulario
import com.fksoftwares.focaai.domain.rotina.Rotina
import com.fksoftwares.focaai.domain.shared.Alcance
import com.fksoftwares.focaai.domain.shared.Id
import com.fksoftwares.focaai.domain.shared.Recorrencia
import java.time.DayOfWeek

private enum class Dias {
    TODOS,
    UTEIS,
    ESCOLHIDOS,
}

/** Na rota, diz que o formulário começa com os dados da rotina e salva outra. */
const val DUPLICAR = "duplicar"

/** Nome, dias e tudo o que faz parte, em uma tela só. Nada é gravado antes de salvar. */
@Composable
fun RotinaForm(ambiente: Ambiente, navegador: Navegador, id: String?, duplicar: Boolean) {
    LaunchedEffect(id) {
        ambiente.tudo.carregar()
        ambiente.item.prepararCadastro(null)
    }
    DisposableEffect(id) { onDispose { ambiente.item.fecharCadastro() } }
    val tudo = ambiente.tudo.estado().observar() ?: return
    val cadastro = ambiente.item.cadastro().observar() ?: return
    val rotina = tudo.rotinas.firstOrNull { it.id().valor() == id }
    if (id != null && rotina == null) return
    Montagem(
        ambiente,
        navegador,
        rotina,
        tudo.itens.filter { rotina?.tem(it) == true },
        cadastro,
        duplicar,
        tudo.rotinas
            .filter { duplicar || it.id().valor() != id }
            .associateWith { outra -> tudo.itens.filter { outra.tem(it) } }
            .filterValues { it.isNotEmpty() },
    )
}

private fun Rotina.tem(item: Item) = item.plano().rotina().orElse(null) == id()

@Composable
private fun Montagem(
    ambiente: Ambiente,
    navegador: Navegador,
    rotina: Rotina?,
    atuais: List<Item>,
    cadastro: Cadastro,
    duplicar: Boolean,
    outras: Map<Rotina, List<Item>>,
) {
    val original = rotina?.nome()?.texto().orEmpty()
    val nomeInicial = if (duplicar) t(R.string.x_copia, original) else original
    var nome by rememberSaveable { mutableStateOf(nomeInicial) }
    /** Nulo até a pessoa escolher os dias da cópia: repetir os mesmos dobraria os avisos. */
    var dias by rememberSaveable {
        mutableStateOf<String?>(
            if (duplicar) null
            else rotina?.dias()?.codigo() ?: Recorrencia.diasUteis().codigo()
        )
    }
    var itens by
        rememberSaveable(saver = Rascunho.listaSalva(cadastro.vocabulario)) {
            mutableStateOf(
                atuais.map {
                    val rascunho = nestaRotina(it, cadastro.vocabulario)
                    if (duplicar) rascunho.duplicar() else rascunho
                }
            )
        }
    /** A posição na lista, ou o tamanho dela para algo novo. */
    var editando by rememberSaveable { mutableStateOf<Int?>(null) }
    var sugestao by rememberSaveable { mutableStateOf("") }
    val envio = novoEnvio()
    val posicao = editando
    val acordar =
        itens.firstOrNull { it.tipoAtual() == TipoDeItem.ACORDAR }?.horaAtual()
    itens.forEach { it.acordar = acordar }
    if (posicao != null) {
        val rascunho =
            rememberSaveable(posicao, saver = Rascunho.salvo(cadastro.vocabulario)) {
                itens.getOrNull(posicao)?.copia() ?: novoItem(sugestao, cadastro.vocabulario)
            }
        rascunho.acordar = acordar
        EditorDeItem(
            if (posicao < itens.size) t(R.string.editar_item) else t(R.string.novo_item),
            t(R.string.o_que_acontece_nessa_hora),
            rascunho,
            cadastro,
            { nova -> ambiente.ajustes.mudar { it.comAntecedencia(nova) } },
            { editando = null },
        ) {
            itens = itens.take(posicao) + rascunho + itens.drop(posicao + 1)
            editando = null
        }
        return
    }
    val falta = itens.firstOrNull { it.faltaHora() }
    PaginaInterna(
        when {
            rotina == null -> t(R.string.nova_rotina)
            duplicar -> t(R.string.duplicar_rotina)
            else -> t(R.string.editar_rotina)
        },
        navegador::voltar,
        rodape = {
            BotaoPrincipal(
                t(R.string.salvar_rotina),
                Modifier.fillMaxWidth(),
                ativo = nome.isNotBlank() && dias != null && falta == null,
            ) {
                ambiente.tudo.salvarRotina(
                    envio,
                    rotina?.id()?.takeIf { !duplicar },
                    nome,
                    Recorrencia.de(dias!!),
                    { itens.flatMap { it.paraRotina(cadastro) } },
                    navegador::voltar,
                )
            }
        },
    ) {
        CampoDeTexto(nome, t(R.string.nome_da_rotina), ditado = true) { nome = it }
        EscolhaDosDias(dias) { dias = it }
        if (rotina != null && duplicar) DiasEmComum(rotina, dias)
        Secao(t(R.string.o_que_faz_parte))
        AdicaoRapida(
            aoDetalhar = {
                sugestao = ""
                editando = itens.size
            },
            aoAdicionar = { texto ->
                val novo = novoItem(texto, cadastro.vocabulario)
                itens = itens + novo
                if (novo.faltaHora()) editando = itens.size - 1
            },
        )
        Sugestoes(itens) {
            sugestao = it
            editando = itens.size
        }
        if (outras.isNotEmpty())
            ImportarDeOutraRotina(outras) { escolhidos ->
                itens = itens + escolhidos.map { nestaRotina(it, cadastro.vocabulario).duplicar() }
            }
        if (falta != null) Apoio(t(R.string.escolha_a_hora_de_x_para, falta.titulo()))
        ItensDaRotina(itens, { itens = itens - it }) { editando = itens.indexOf(it) }
        if (rotina != null && !duplicar)
            ExcluirAte(
                t(R.string.excluir_rotina),
                listOf(
                    Opcao(
                        Alcance.ESTE_E_OS_PROXIMOS,
                        t(R.string.de_hoje_em_diante),
                        t(R.string.o_que_passou_continua_na_agenda),
                    ),
                    Opcao(
                        Alcance.TODOS,
                        t(R.string.todos_os_dias),
                        t(R.string.os_dias_que_passaram_tambem_saem),
                    ),
                ),
            ) {
                ambiente.tudo.excluirRotina(rotina.id(), it, navegador::voltar)
            }
    }
}

/** Um dia nas duas rotinas avisa duas vezes do que elas têm igual. */
@Composable
private fun DiasEmComum(original: Rotina, codigo: String?) {
    if (codigo == null) {
        Apoio(t(R.string.escolha_os_dias_em_que_a))
        return
    }
    val comuns = diasDa(original.dias()) intersect diasDa(Recorrencia.de(codigo))
    if (comuns.isEmpty()) return
    val quais = Recorrencia.nosDias(comuns).daRotina().noMeioDaFrase()
    Apoio(
        t(R.string.x_tambem_vale_x_o_que, original.nome().texto(), quais)
    )
}

private fun diasDa(dias: Recorrencia): Set<DayOfWeek> =
    if (dias.todoDia()) DayOfWeek.entries.toSet() else dias.dias()

private fun nestaRotina(item: Item, vocabulario: Vocabulario) =
    Rascunho.de(item, vocabulario).apply { rotina = NESTA_ROTINA }

private fun novoItem(texto: String, vocabulario: Vocabulario) =
    Rascunho(vocabulario).apply {
        this.texto = texto
        rotina = NESTA_ROTINA
    }

private fun Rascunho.paraRotina(cadastro: Cadastro): List<ItemDaRotina> =
    planos(cadastro).mapIndexed { indice, plano ->
        ItemDaRotina(id?.takeIf { indice == 0 }?.let { Id.de(it) }, plano)
    }

@Composable
private fun EscolhaDosDias(codigo: String?, aoMudar: (String) -> Unit) {
    val uteis = Recorrencia.diasUteis().codigo()
    var escolhendo by rememberSaveable { mutableStateOf(false) }
    val atual = codigo?.let { Recorrencia.de(it) }
    val semDias = atual?.repete() == false
    Segmentos(listOf(false to t(R.string.com_dias), true to t(R.string.sem_dias)), semDias) { sem ->
        if (sem != semDias) aoMudar(if (sem) Recorrencia.nenhuma().codigo() else uteis)
    }
    if (semDias) {
        Apoio(
            t(R.string.nao_toca_sozinha_fica_guardada_para)
        )
        return
    }
    val escolha =
        when {
            atual == null -> Dias.ESCOLHIDOS
            atual.todoDia() -> Dias.TODOS
            codigo == uteis && !escolhendo -> Dias.UTEIS
            else -> Dias.ESCOLHIDOS
        }
    EscolhaEmLista(
        Icons.Rounded.CalendarMonth,
        t(R.string.dias),
        listOf(
            Opcao(Dias.UTEIS, t(R.string.segunda_a_sexta)),
            Opcao(Dias.TODOS, t(R.string.todo_dia)),
            Opcao(Dias.ESCOLHIDOS, t(R.string.escolher_os_dias)),
        ),
        escolha,
    ) {
        escolhendo = it == Dias.ESCOLHIDOS
        when (it) {
            Dias.TODOS -> aoMudar(Recorrencia.diaria().codigo())
            Dias.UTEIS -> aoMudar(uteis)
            Dias.ESCOLHIDOS -> if (atual?.dias()?.isEmpty() == true) aoMudar(uteis)
        }
    }
    if (escolha == Dias.ESCOLHIDOS)
        DiasDaSemana(atual?.dias().orEmpty()) { novos ->
            if (novos.isNotEmpty()) aoMudar(Recorrencia.nosDias(novos).codigo())
        }
}

@Composable
private fun ItensDaRotina(
    itens: List<Rascunho>,
    aoTirar: (Rascunho) -> Unit,
    aoAbrir: (Rascunho) -> Unit,
) {
    if (itens.isEmpty()) {
        Apoio(t(R.string.escreva_o_que_acontece_e_a))
        return
    }
    GrupoDeLinhas(itens.sortedBy { ordemNaRotina(it.horaAtual(), it.madrugadaAtual()) }) { item ->
        val tipo = item.tipoAtual()
        Linha(
            item.titulo(),
            detalhe = detalheNaRotina(tipo, item.minutosAtuais(), item.madrugadaAtual()),
            aoTocar = { aoAbrir(item) },
            inicio = { Selo(tipo.icone(), tipo.par()) },
            fim = {
                Text(
                    item.horaAtual()?.texto() ?: t(R.string.sem_hora),
                    style = MaterialTheme.typography.labelLarge,
                )
                IconButton({ aoTirar(item) }) {
                    Icon(Icons.Rounded.Close, t(R.string.tirar_x, item.titulo()))
                }
            },
        )
    }
    Apoio(t(R.string.toque_em_um_item_para_mudar))
}

/** O que quase todo dia tem. Um toque abre o item já preenchido, e sobra escolher a hora. */
@Composable
private fun Sugestoes(itens: List<Rascunho>, aoEscolher: (String) -> Unit) {
    val jaTem = itens.map { it.titulo() }
    val comuns =
        listOf(
                t(R.string.acordar),
                t(R.string.cafe_da_manha),
                t(R.string.almoco),
                t(R.string.academia),
                t(R.string.estudar),
                t(R.string.jantar),
                t(R.string.dormir),
            )
            .filter { it !in jaTem }
    if (comuns.isEmpty()) return
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        comuns.forEach { nome -> AssistChip({ aoEscolher(nome) }, { Text(nome) }) }
    }
}

/** Escreve, confirma e já escreve o próximo. Fica acima da lista para não sair do lugar. */
@Composable
private fun AdicaoRapida(aoDetalhar: () -> Unit, aoAdicionar: (String) -> Unit) {
    var novo by rememberSaveable { mutableStateOf("") }
    fun incluir() {
        val texto = novo.trim()
        novo = ""
        if (texto.isEmpty()) aoDetalhar() else aoAdicionar(texto)
    }
    CampoDeTexto(
        novo,
        t(R.string.adicionar_item_e_hora),
        aoTerminar = ::incluir,
        fim = { IconButton(::incluir) { Icon(Icons.Rounded.Add, t(R.string.adicionar)) } },
    ) {
        novo = it
    }
}
