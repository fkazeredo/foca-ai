package com.fksoftwares.focaai.adapter.`in`.ui.tela

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tema.Par
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Cadastro
import com.fksoftwares.focaai.domain.dia.ItemDoDia
import com.fksoftwares.focaai.domain.item.Antecedencia
import com.fksoftwares.focaai.domain.item.Compra
import com.fksoftwares.focaai.domain.item.Detalhes
import com.fksoftwares.focaai.domain.item.Grupo
import com.fksoftwares.focaai.domain.item.Item
import com.fksoftwares.focaai.domain.item.Passo
import com.fksoftwares.focaai.domain.item.TipoDeItem
import com.fksoftwares.focaai.domain.shared.Alcance
import com.fksoftwares.focaai.domain.shared.Id
import com.fksoftwares.focaai.domain.shared.MetodoDeFoco
import com.fksoftwares.focaai.domain.shared.Prioridade
import com.fksoftwares.focaai.domain.shared.Recorrencia
import java.time.LocalDate
import java.time.LocalTime

/**
 * Anotar qualquer coisa. Escrever já basta: o app sugere o tipo e mostra só os campos dele.
 *
 * @param argumentos vazio, "tipo/NOME", "dia/DATA", "sem-data", "editar/ID", com o novo tipo no fim se ele for
 *   mudar, ou "alcance/ID/DATA/ALCANCE" para o que se repete
 */
@Composable
fun AnotarTela(
    ambiente: Ambiente,
    navegador: Navegador,
    argumentos: List<String>,
    textoDoTour: String?,
) {
    val valor = argumentos.getOrNull(1)
    val editando = valor.takeIf { argumentos.firstOrNull() in setOf("editar", ALCANCE) }
    val alcance =
        if (argumentos.firstOrNull() == ALCANCE) Alcance.valueOf(argumentos[3]) else null
    val dia = if (alcance == null) null else LocalDate.parse(argumentos[2])
    LaunchedEffect(valor) { ambiente.item.prepararCadastro(editando?.let { Id.de(it) }) }
    DisposableEffect(valor) { onDispose { ambiente.item.fecharCadastro() } }
    val cadastro = ambiente.item.cadastro().observar() ?: return
    if (cadastro.item?.id()?.valor() != editando) return
    val rascunho =
        rememberSaveable(saver = Rascunho.salvo(cadastro.vocabulario)) {
            val tipo =
                when (argumentos.firstOrNull()) {
                    "tipo" -> valor
                    "editar" -> argumentos.getOrNull(2)
                    else -> null
                }
            val palavras = cadastro.vocabulario
            val rascunho =
                cadastro.item?.let {
                    when (alcance) {
                        Alcance.SO_ESTE_DIA -> Rascunho.soNoDia(it, dia!!, palavras)
                        Alcance.ESTE_E_OS_PROXIMOS -> Rascunho.aPartirDe(it, dia!!, palavras)
                        else -> Rascunho.de(it, palavras)
                    }
                } ?: Rascunho(palavras)
            rascunho.apply {
                if (tipo != null) this.tipo = TipoDeItem.valueOf(tipo)
                if (argumentos.firstOrNull() == SEM_DATA) {
                    this.tipo = TipoDeItem.TAREFA
                    quando = SEM_DATA
                }
                if (argumentos.firstOrNull() == "dia") {
                    this.dia = LocalDate.parse(valor)
                    quando = ESCOLHER
                }
            }
        }
    val envio = novoEnvio()
    LaunchedEffect(textoDoTour) { if (textoDoTour != null) rascunho.texto = textoDoTour }
    EditorDeItem(
        if (editando == null) t(R.string.anotar) else t(R.string.editar),
        when (alcance) {
            null -> t(R.string.qual_seu_proximo_objetivo)
            Alcance.SO_ESTE_DIA -> t(R.string.so_este_dia_x, dia!!.curto())
            Alcance.ESTE_E_OS_PROXIMOS -> t(R.string.de_x_em_diante, dia!!.curto().noMeioDaFrase())
            Alcance.TODOS -> t(R.string.todos_os_dias)
        },
        rascunho,
        cadastro,
        { nova -> ambiente.ajustes.mudar { it.comAntecedencia(nova) } },
        navegador::voltar,
        aoDesejar =
            if (editando == null) ({ navegador.trocar(rotaDoDesejo(rascunho.produto())) })
            else null,
    ) {
        if (alcance != null)
            ambiente.item.editar(
                envio,
                Id.de(editando!!),
                dia!!,
                alcance,
                { rascunho.planos(cadastro) },
                navegador::voltar,
            )
        else
            ambiente.item.salvar(
                envio,
                editando?.let { Id.de(it) },
                { rascunho.planos(cadastro) },
                navegador::voltar,
            )
    }
}

/** Na rota, diz até onde vai a mudança no que se repete. */
private const val ALCANCE = "alcance"

/** O caminho para editar o que se repete. */
fun rotaDeEdicao(item: ItemDoDia, alcance: Alcance) =
    "anotar/$ALCANCE/${item.id()}/${item.dia()}/$alcance"

/** Uma vontade de comprar passa pelas perguntas, e não pelos itens do dia. */
private fun rotaDoDesejo(produto: String) = "calma/nova/COMPRAR/${Uri.encode(produto)}"

/**
 * O formulário de um item. A tela de anotar e a da rotina usam o mesmo.
 *
 * @param aoDesejar nulo onde não cabe pensar em uma compra
 */
@Composable
fun EditorDeItem(
    titulo: String,
    pergunta: String,
    rascunho: Rascunho,
    cadastro: Cadastro,
    aoPadronizar: (Antecedencia) -> Unit,
    aoVoltar: () -> Unit,
    aoDesejar: (() -> Unit)? = null,
    aoSalvar: () -> Unit,
) {
    var trocando by rememberSaveable { mutableStateOf(false) }
    val pedirNotificacao = pedidoDeNotificacao()
    val tipo = rascunho.tipoAtual()
    val escreveu = rascunho.texto.isNotBlank()
    val escolhendo = trocando || (!escreveu && rascunho.tipo == null)
    val naRotina = rascunho.rotina == NESTA_ROTINA
    val compra = if (aoDesejar == null || escolhendo) Compra.NAO else rascunho.compra()
    BackHandler { if (trocando) trocando = false else aoVoltar() }
    PaginaInterna(
        titulo,
        { if (trocando) trocando = false else aoVoltar() },
        rodape = {
            if (compra == Compra.DESEJO)
                BotaoPrincipal(t(R.string.decidir_com_calma), Modifier.fillMaxWidth()) {
                    aoDesejar?.invoke()
                }
            if (!escolhendo && compra == Compra.NAO)
                BotaoPrincipal(
                    if (rascunho.faltaHora()) t(R.string.escolha_a_hora) else t(R.string.salvar),
                    Modifier.fillMaxWidth().alvo("salvar"),
                    ativo = escreveu && !rascunho.faltaHora(),
                ) {
                    if (!tipo.ficaGuardado()) pedirNotificacao()
                    aoSalvar()
                }
        },
    ) {
        Text(pergunta, style = MaterialTheme.typography.headlineSmall)
        CampoDeTexto(
            rascunho.texto,
            t(R.string.escreva_do_seu_jeito),
            Modifier.alvo("texto"),
            ditado = true,
        ) {
            rascunho.texto = it
        }
        if (escolhendo) {
            if (!trocando) Apoio(t(R.string.escreva_e_o_tipo_aparece_sozinho))
            Tipos(rascunho.tipo ?: tipo.takeIf { escreveu }, naRotina, aoDesejar) {
                rascunho.tipo = it
                trocando = false
            }
            return@PaginaInterna
        }
        if (compra == Compra.PERGUNTAR) {
            ReporOuDesejar({ rascunho.tipo = TipoDeItem.LEMBRETE }, { aoDesejar?.invoke() })
            return@PaginaInterna
        }
        if (compra == Compra.DESEJO) {
            TipoEscolhido(
                Icons.Rounded.Savings,
                cores.compra,
                t(R.string.desejo),
                t(R.string.tipo_desejo_explicado),
            ) {
                trocando = true
            }
            return@PaginaInterna
        }
        if (!rascunho.soEsteDia)
            TipoEscolhido(tipo.icone(), tipo.par(), tipo.nome(), tipo.explicacao()) {
                trocando = true
            }
        CampoDeTexto(rascunho.descricao, t(R.string.descricao_opcional), linhas = 2) {
            rascunho.descricao = it
        }
        CamposDoTipo(tipo, rascunho, cadastro)
        ComoChamar(tipo, rascunho, cadastro, aoPadronizar)
        if (tipo == TipoDeItem.TAREFA) MaisOpcoes(rascunho, cadastro)
        else if (!naRotina && !rascunho.soEsteDia) NaRotina(tipo, rascunho, cadastro)
    }
}

/** "Comprar X" pode ser o pão que acabou ou uma vontade nova. Cada um tem o seu caminho. */
@Composable
private fun ReporOuDesejar(aoRepor: () -> Unit, aoDesejar: () -> Unit) {
    Text(t(R.string.o_que_e_essa_compra), style = MaterialTheme.typography.titleMedium)
    GrupoDeLinhas(
        listOf(
            Triple(
                t(R.string.repor_algo_que_acabou),
                t(R.string.vira_um_lembrete_com_hora_para),
                aoRepor,
            ),
            Triple(
                t(R.string.algo_novo),
                t(R.string.passa_por_decidir_com_calma_e),
                aoDesejar,
            ),
        )
    ) { (nome, detalhe, aoTocar) ->
        Linha(nome, detalhe = detalhe, aoTocar = aoTocar, fim = { Seta() })
    }
}

/** O que dá para anotar: um tipo de item ou um desejo. */
private class Alternativa(
    val icone: ImageVector,
    val par: Par,
    val nome: String,
    val escolhida: Boolean,
    val aoTocar: () -> Unit,
)

@Composable
private fun Tipos(
    escolhido: TipoDeItem?,
    naRotina: Boolean,
    aoDesejar: (() -> Unit)?,
    aoEscolher: (TipoDeItem) -> Unit,
) {
    Grupo.entries.forEach { grupo ->
        val tipos = grupo.tipos().filter { !naRotina || it.cabeEmRotina() }
        if (tipos.isEmpty()) return@forEach
        Text(grupo.nome(), style = MaterialTheme.typography.titleSmall)
        val blocos =
            tipos.map { tipo ->
                Alternativa(tipo.icone(), tipo.par(), tipo.nome(), tipo == escolhido) {
                    aoEscolher(tipo)
                }
            }
        val desejo =
            if (grupo != Grupo.PARA_DEPOIS || aoDesejar == null) null
            else
                Alternativa(
                    Icons.Rounded.Savings,
                    cores.compra,
                    t(R.string.desejo),
                    false,
                    aoDesejar,
                )
        (blocos + listOfNotNull(desejo)).chunked(2).forEach { par ->
            Row(
                Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                par.forEach { Bloco(it, Modifier.weight(1f).fillMaxHeight()) }
                if (par.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Bloco(alternativa: Alternativa, modifier: Modifier) {
    Surface(
        alternativa.aoTocar,
        modifier.semantics { selected = alternativa.escolhida },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border =
            if (alternativa.escolhida) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
            else null,
    ) {
        Row(
            Modifier.heightIn(min = 64.dp).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Selo(alternativa.icone, alternativa.par)
            Text(alternativa.nome, style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable
private fun TipoEscolhido(
    icone: ImageVector,
    par: Par,
    nome: String,
    explicacao: String,
    aoTrocar: () -> Unit,
) {
    Cartao(Modifier.alvo("tipo"), aoTocar = aoTrocar) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Selo(icone, par)
            Column(Modifier.weight(1f)) {
                Text(nome, style = MaterialTheme.typography.titleMedium)
                Apoio(explicacao)
            }
            Icon(Icons.Rounded.ExpandMore, t(R.string.trocar_o_tipo))
        }
    }
}

@Composable
private fun CamposDoTipo(tipo: TipoDeItem, rascunho: Rascunho, cadastro: Cadastro) {
    when (tipo) {
        TipoDeItem.TAREFA,
        TipoDeItem.LEMBRETE -> Momento(rascunho, cadastro)
        TipoDeItem.HABITO,
        TipoDeItem.ESTUDO -> {
            DiaEHora(rascunho, t(R.string.hora), horaOpcional = true)
            Duracao(t(R.string.dura_quanto), rascunho)
            Nota(tipo, rascunho)
        }
        TipoDeItem.CASA -> {
            DiaEHora(rascunho, t(R.string.hora), horaOpcional = true)
            Duracao(t(R.string.dura_quanto), rascunho)
        }
        TipoDeItem.PET,
        TipoDeItem.REFEICAO,
        TipoDeItem.HIGIENE -> {
            DiaEHora(rascunho, t(R.string.horario))
            if (rascunho.id == null) MaisHorarios(rascunho)
            Duracao(t(R.string.dura_quanto), rascunho)
        }
        TipoDeItem.ACADEMIA -> {
            DiaEHora(rascunho, t(R.string.hora), horaOpcional = true)
            Duracao(t(R.string.dura_quanto), rascunho)
            if (rascunho.horaAtual() != null) Deslocamento(rascunho)
            Nota(tipo, rascunho)
        }
        TipoDeItem.COMPROMISSO -> CamposDoCompromisso(rascunho)
        TipoDeItem.MARCO -> {
            DiaEHora(rascunho, t(R.string.a_que_horas))
            Duracao(t(R.string.dura_quanto), rascunho)
        }
        TipoDeItem.DATA_ESPECIAL -> {
            DiaEscolhido(rascunho, t(R.string.dia))
            AvisarAs(rascunho, cadastro)
            Alternar(t(R.string.todo_ano), rascunho, Recorrencia.anual())
        }
        TipoDeItem.CONTA -> {
            EscolhaDeValor(t(R.string.valor), rascunho.centavos, t(R.string.nao_sei)) {
                rascunho.centavos = it
            }
            DiaEscolhido(rascunho, t(R.string.vence_em))
            AvisarAs(rascunho, cadastro)
            Alternar(t(R.string.todo_mes), rascunho, Recorrencia.mensal())
        }
        TipoDeItem.ESPERANDO -> {
            Nota(tipo, rascunho)
            DiaEscolhido(rascunho, t(R.string.lembrar_de_cobrar_em))
            AvisarAs(rascunho, cadastro)
        }
        TipoDeItem.REMEDIO,
        TipoDeItem.CUIDADO -> {
            DiaEHora(rascunho, t(R.string.horario))
            if (rascunho.id == null) MaisHorarios(rascunho)
        }
        TipoDeItem.ACORDAR -> DiaEHora(rascunho, t(R.string.acordar_as))
        TipoDeItem.SONO -> DiaEHora(rascunho, t(R.string.quero_dormir_as))
        TipoDeItem.LAZER -> {
            DiaEHora(rascunho, t(R.string.comeca_as))
            Duracao(t(R.string.dura_quanto), rascunho, obrigatoria = true)
        }
        TipoDeItem.LISTA -> {
            Text(t(R.string.itens), style = MaterialTheme.typography.titleSmall)
            ListaDeEtapas(rascunho, t(R.string.adicionar_item))
            EscolhaDeDia(
                rascunho.diaDaLista(),
                opcional = true,
                aoEscolher = rascunho::escolherDiaDaLista,
            )
            Apoio(t(R.string.com_um_dia_ela_tambem_aparece))
        }
        TipoDeItem.IDEIA -> {}
    }
}

/** Ao mudar um dia só, o dia já está escolhido. */
@Composable
private fun DiaEscolhido(rascunho: Rascunho, rotulo: String) {
    if (!rascunho.soEsteDia)
        EscolhaDeDia(rascunho.diaAtual(), rotulo) { if (it != null) rascunho.dia = it }
}

/** Para o que tem um dia: a hora em que o app chama. */
@Composable
private fun AvisarAs(rascunho: Rascunho, cadastro: Cadastro) =
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        EscolhaDeHora(t(R.string.avisar_as), rascunho.horaAtual() ?: cadastro.ritmo.manha()) {
            rascunho.hora = it
        }
        CaixaDeMadrugada(rascunho, rascunho.horaAtual() ?: cadastro.ritmo.manha())
    }

/** Existe para qualquer tipo, menos à tarde e à noite. Quem diz o que é madrugada é a pessoa. */
@Composable
private fun CaixaDeMadrugada(rascunho: Rascunho, hora: LocalTime) =
    CaixaDeMadrugada(
        rascunho.madrugadaAtual(),
        hora,
        rascunho.diaAtual().takeIf { rascunho.rotina == null },
    ) {
        rascunho.madrugada = it
    }

/** O que só algumas tarefas usam. Já abre quando algo aqui dentro foi preenchido. */
@Composable
private fun MaisOpcoes(rascunho: Rascunho, cadastro: Cadastro) {
    var aberto by rememberSaveable { mutableStateOf(rascunho.usaMaisOpcoes()) }
    GrupoDeLinhas(listOf(Unit)) {
        Linha(
            t(R.string.mais_opcoes),
            detalhe = t(R.string.duracao_tecnica_etapas_prazo_prioridade_e),
            aoTocar = { aberto = !aberto },
            fim = {
                Icon(
                    if (aberto) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    if (aberto) t(R.string.esconder) else t(R.string.mostrar),
                )
            },
        )
    }
    if (!aberto) return
    CamposDaTarefa(rascunho, cadastro)
    if (rascunho.rotina != NESTA_ROTINA && !rascunho.soEsteDia)
        NaRotina(TipoDeItem.TAREFA, rascunho, cadastro)
}

@Composable
private fun CamposDaTarefa(rascunho: Rascunho, cadastro: Cadastro) {
    Duracao(t(R.string.leva_quanto_tempo), rascunho)
    EscolhaDeMetodo(rascunho.metodo?.let { MetodoDeFoco.de(it) }, cadastro.metodoPadrao) {
        rascunho.metodo = it?.codigo()
    }
    Text(t(R.string.etapas), style = MaterialTheme.typography.titleSmall)
    ListaDeEtapas(rascunho, t(R.string.adicionar_etapa))
    if (rascunho.rotina == null)
        EscolhaDeDia(rascunho.prazo, t(R.string.prazo), opcional = true) { rascunho.prazo = it }
    EscolhaEmLista(
        Icons.Rounded.PriorityHigh,
        t(R.string.se_for_adiada),
        listOf(
            Opcao(
                Prioridade.ALTA,
                t(R.string.tem_consequencias),
                t(R.string.fica_entre_as_primeiras_do_dia),
            ),
            Opcao(
                Prioridade.NORMAL,
                t(R.string.causa_algum_transtorno),
                t(R.string.sobe_quando_o_prazo_se_aproxima),
            ),
            Opcao(
                Prioridade.BAIXA,
                t(R.string.nao_faz_diferenca),
                t(R.string.aparece_depois_das_outras),
            ),
        ),
        rascunho.prioridade,
    ) {
        rascunho.prioridade = it
    }
}

@Composable
private fun CamposDoCompromisso(rascunho: Rascunho) {
    DiaEHora(rascunho, t(R.string.comeca_as))
    Duracao(t(R.string.dura_quanto), rascunho)
    Deslocamento(rascunho)
    Nota(TipoDeItem.COMPROMISSO, rascunho)
}

@Composable
private fun Deslocamento(rascunho: Rascunho) {
    EscolhaDeDuracao(
        t(R.string.tempo_para_se_arrumar),
        rascunho.preparo,
        listOf(15, 30, 45, 60, 90, 120),
        vazio = t(R.string.nenhum),
        maximo = Detalhes.MAIOR_DESLOCAMENTO,
    ) {
        rascunho.preparo = it
    }
    EscolhaDeDuracao(
        t(R.string.tempo_ate_la),
        rascunho.trajeto,
        listOf(15, 30, 60, 120, 180, 240),
        vazio = t(R.string.e_aqui),
        maximo = Detalhes.MAIOR_DESLOCAMENTO,
    ) {
        rascunho.trajeto = it
    }
}

@Composable
private fun Nota(tipo: TipoDeItem, rascunho: Rascunho) =
    CampoDeTexto(rascunho.nota, tipo.rotuloDaNota().orEmpty()) {
        rascunho.nota = it
    }

/** Para o que se repete de um jeito só. */
@Composable
private fun Alternar(rotulo: String, rascunho: Rascunho, recorrencia: Recorrencia) {
    if (rascunho.soEsteDia) return
    GrupoDeLinhas(listOf(Unit)) {
        Interruptor(rotulo, null, rascunho.repeticaoAtual() == recorrencia.codigo()) {
            rascunho.repeticao = (if (it) recorrencia else Recorrencia.nenhuma()).codigo()
        }
    }
}

/** Para o que é flexível: depois de um marco, sem hora, sem data ou com hora escolhida. */
@Composable
private fun Momento(rascunho: Rascunho, cadastro: Cadastro) {
    if (rascunho.rotina != null || rascunho.soEsteDia) {
        DiaEHora(rascunho, t(R.string.hora), horaOpcional = true)
        return
    }
    val escolha = rascunho.quandoAtual(cadastro)
    EscolhaEmLista(
        Icons.Rounded.Event,
        t(R.string.quando_2),
        cadastro.marcos.map {
            Opcao(DEPOIS_DE + it.id(), t(R.string.depois_de_x, it.titulo().lowercase()))
        } +
            listOf(
                Opcao(ESCOLHER, t(R.string.dia_e_hora_2)),
                Opcao(HOJE_SEM_HORA, t(R.string.hoje_sem_hora), t(R.string.fica_em_hoje_sem_aviso)),
                Opcao(
                    AMANHA,
                    t(R.string.amanha_sem_hora),
                    t(R.string.fica_em_hoje_amanha_sem_aviso),
                ),
                Opcao(SEM_DATA, t(R.string.sem_data), t(R.string.fica_em_sem_data_em_hoje)),
            ),
        escolha,
    ) {
        rascunho.quando = it
    }
    if (escolha == ESCOLHER) DiaEHora(rascunho, t(R.string.hora), horaOpcional = true)
}

/** Dentro de uma rotina, quem manda nos dias é ela: sobra só a hora. */
@Composable
private fun DiaEHora(rascunho: Rascunho, rotulo: String, horaOpcional: Boolean = false) {
    val escolheODia = rascunho.rotina == null && !rascunho.soEsteDia
    if (escolheODia) EscolhaDeDia(rascunho.diaAtual()) { if (it != null) rascunho.dia = it }
    EscolhaDeHora(
        rotulo,
        rascunho.horaAtual(),
        opcional = horaOpcional,
        vazio = if (horaOpcional) t(R.string.sem_hora) else t(R.string.escolher),
    ) {
        rascunho.hora = it
        if (rascunho.dia == null) rascunho.dia = rascunho.diaAtual()
    }
    rascunho.horaAtual()?.let { CaixaDeMadrugada(rascunho, it) }
    if (escolheODia)
        EscolhaDeRepeticao(
            rascunho.repeticaoAtual(),
            rascunho.diaAtual(),
            podeNaoRepetir = rascunho.tipoAtual() != TipoDeItem.HABITO,
        ) {
            rascunho.repeticao = it
        }
}

@Composable
private fun Duracao(rotulo: String, rascunho: Rascunho, obrigatoria: Boolean = false) =
    EscolhaDeDuracao(
        rotulo,
        rascunho.minutosAtuais(),
        listOf(15, 30, 60, 90, 120),
        obrigatoria = obrigatoria,
    ) {
        rascunho.minutos = it
    }

@Composable
private fun MaisHorarios(rascunho: Rascunho) {
    var escolhendo by remember { mutableStateOf(false) }
    rascunho.maisHoras.forEach { horario ->
        GrupoDeLinhas(listOf(horario)) {
            Linha(
                it.hora.texto(),
                fim = {
                    IconButton({ rascunho.maisHoras = rascunho.maisHoras - it }) {
                        Icon(Icons.Rounded.Close, t(R.string.tirar_x, it.hora.texto()))
                    }
                },
            )
        }
        CaixaDeMadrugada(
            horario.madrugada,
            horario.hora,
            rascunho.diaAtual().takeIf { rascunho.rotina == null },
        ) { sim ->
            rascunho.maisHoras =
                rascunho.maisHoras.map { if (it == horario) it.copy(madrugada = sim) else it }
        }
    }
    BotaoDeTexto(t(R.string.mais_um_horario)) { escolhendo = true }
    if (escolhendo)
        DialogoDeHora(t(R.string.mais_um_horario), LocalTime.of(20, 0), { escolhendo = false }) {
            val novo = Horario(it, rascunho.sugereMadrugada(it))
            rascunho.maisHoras =
                (rascunho.maisHoras + novo).distinctBy { horario -> horario.hora }
                    .sortedBy { horario -> horario.hora }
            escolhendo = false
        }
}

@Composable
private fun ListaDeEtapas(rascunho: Rascunho, rotulo: String) {
    var nova by rememberSaveable { mutableStateOf("") }
    val etapas = rascunho.etapasAtuais()
    fun incluir() {
        if (nova.isNotBlank()) rascunho.etapas = etapas + nova.trim()
        nova = ""
    }
    if (etapas.isNotEmpty())
        GrupoDeLinhas(etapas.withIndex().toList()) { (indice, etapa) ->
            Linha(
                etapa,
                fim = {
                    IconButton({
                        rascunho.etapas = etapas.filterIndexed { outro, _ -> outro != indice }
                    }) {
                        Icon(Icons.Rounded.Close, t(R.string.tirar_x, etapa))
                    }
                },
            )
        }
    CampoDeTexto(
        nova,
        rotulo,
        aoTerminar = ::incluir,
        fim = { IconButton(::incluir) { Icon(Icons.Rounded.Add, t(R.string.incluir)) } },
    ) {
        nova = it
    }
}

@Composable
private fun ComoChamar(
    tipo: TipoDeItem,
    rascunho: Rascunho,
    cadastro: Cadastro,
    aoPadronizar: (Antecedencia) -> Unit,
) {
    if (!tipo.tocaNaHora()) return
    if (!rascunho.temHora(cadastro)) {
        Apoio(t(R.string.sem_hora_o_app_nao_chama))
        return
    }
    val atual = rascunho.antecedenciaAtual(cadastro)
    val previsto = rascunho.previsto(cadastro)
    val dia = previsto?.plano()?.quando()?.dia()?.orElse(null)
    val comData = previsto?.plano()?.repete() == false
    val hora =
        if (previsto == null || dia == null) null else previsto.avisosContamAte(dia).orElse(null)
    EscolhaDeAntecedencia(
        atual,
        tipo.avisaComDias(),
        efeito = { antes ->
            if (hora == null || dia == null) null
            else t(R.string.toca_x, horaDoAviso(hora.minusMinutes(antes.toLong()), dia, comData))
        },
    ) {
        rascunho.antecedencia = it
    }
    if (rascunho.trajeto > 0 && tipo.temDeslocamento())
        Apoio(t(R.string.a_notificacao_e_o_alarme_antes))
    if (tipo.temHoraDeParar())
        Apoio(t(R.string.a_notificacao_e_o_alarme_antes_2))
    if (!tipo.avisaComDias()) UsarSempreAssim(tipo, atual, cadastro, aoPadronizar)
    if (previsto != null && dia != null) OQueVaiTocar(previsto, dia, comData, cadastro)
    if (tipo == TipoDeItem.CONTA) Apoio(t(R.string.sem_resposta_o_alarme_toca_de))
    if (tipo.pedeResposta()) PermissaoDoAvisoNaTela()
}

/** O item como ficaria se fosse salvo agora. Nulo enquanto falta alguma coisa. */
private fun Rascunho.previsto(cadastro: Cadastro): Item? =
    runCatching {
            val plano = planos(cadastro).first()
            Item.novo(if (rotina == NESTA_ROTINA) plano.naRotina(Id.novo()) else plano)
        }
        .getOrNull()

@Composable
private fun UsarSempreAssim(
    tipo: TipoDeItem,
    atual: Antecedencia,
    cadastro: Cadastro,
    aoPadronizar: (Antecedencia) -> Unit,
) {
    var padrao by remember { mutableStateOf(cadastro.antecedenciaPadrao) }
    if (atual == padrao || tipo.antecedenciaInicial(atual) != atual) return
    BotaoDeTexto(t(R.string.usar_sempre_assim)) {
        aoPadronizar(atual)
        padrao = atual
    }
}

/** A conta inteira antes de salvar: avisos, hora de se arrumar, de sair e de começar. */
@Composable
private fun OQueVaiTocar(item: Item, dia: LocalDate, comData: Boolean, cadastro: Cadastro) {
    val chamadas =
        item.chamadas(dia, cadastro.ritmo).filter { it.passo() in ATE_A_HORA }
    if (chamadas.isEmpty()) return
    Text(t(R.string.como_o_app_vai_chamar), style = MaterialTheme.typography.titleSmall)
    ListaDeChamadas(item.tipo(), chamadas, dia, comData)
}

/** O que acontece se ninguém responder não cabe aqui: aparece na tela do item. */
private val ATE_A_HORA =
    setOf(
        Passo.VESPERA,
        Passo.NOTIFICACAO_ANTES,
        Passo.ALARME_ANTES,
        Passo.PREPARAR,
        Passo.SAIR,
        Passo.ABERTURA,
        Passo.FIM,
    )

/** O aviso por cima de outros apps precisa de uma permissão que só a pessoa pode dar. */
@Composable
private fun PermissaoDoAvisoNaTela() {
    val contexto = LocalContext.current
    if (LocalDemonstracao.current || Settings.canDrawOverlays(contexto)) return
    Cartao {
        Apoio(t(R.string.aviso_na_tela_pedido))
        BotaoSuave(t(R.string.permitir)) { contexto.startActivity(permitirAvisoNaTela(contexto)) }
    }
}

fun permitirAvisoNaTela(contexto: Context) =
    Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${contexto.packageName}"),
    )

@Composable
private fun NaRotina(tipo: TipoDeItem, rascunho: Rascunho, cadastro: Cadastro) {
    if (!tipo.cabeEmRotina() || cadastro.rotinas.isEmpty()) return
    EscolhaEmLista(
        Icons.Rounded.Repeat,
        t(R.string.rotina),
        listOf(Opcao<String?>(null, t(R.string.nenhuma))) +
            cadastro.rotinas.map { Opcao<String?>(it.id().valor(), it.nome().texto()) },
        rascunho.rotina,
    ) {
        rascunho.rotina = it
    }
    val rotina = cadastro.rotinas.firstOrNull { it.id().valor() == rascunho.rotina } ?: return
    Apoio(t(R.string.repete_nos_dias_da_rotina_x, rotina.dias().daRotina().lowercase()))
}
