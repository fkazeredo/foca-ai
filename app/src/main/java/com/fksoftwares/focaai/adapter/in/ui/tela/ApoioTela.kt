package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tema.Par
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.application.port.`in`.Ajuda
import com.fksoftwares.focaai.application.port.`in`.RegraEmUso
import com.fksoftwares.focaai.domain.decisao.Fase
import com.fksoftwares.focaai.domain.dia.ItemDoDia
import java.time.Duration

private class Caminho(
    val icone: ImageVector,
    val nome: String,
    val detalhe: String,
    val par: Par,
    val aoTocar: () -> Unit,
)

/** O que fazer quando travou, com o que já está no dia, e o que segura um impulso. */
@Composable
fun ApoioTela(ambiente: Ambiente, navegador: Navegador) {
    LifecycleResumeEffect(ambiente) {
        ambiente.apoio.carregar()
        ambiente.calma.carregar()
        ambiente.regras.carregar()
        onPauseOrDispose {}
    }
    val ajuda = ambiente.apoio.ajuda().observar()
    val painel = ambiente.calma.painel().observar()
    val perguntas = painel?.decisoes.orEmpty().filter { it.fase().pergunta() }
    val emEspera =
        painel?.decisoes.orEmpty().count {
            it.fase() == Fase.EM_ESPERA && it.decisao().compra()
        }
    val regras = ambiente.regras.lista().observar().orEmpty()
    PaginaDeAba(t(R.string.apoio), navegador, sobre = ajuda?.let { tempo(it) }) {
        if (ajuda != null) {
            item(key = "pergunta") { Secao(t(R.string.o_que_voce_precisa_agora)) }
            item(key = "caminhos") {
                val caminhos = caminhos(ajuda, ambiente, navegador)
                GrupoDeLinhas(caminhos, Modifier.alvo("caminhos")) { LinhaDoCaminho(it) }
            }
            item(key = "comprar-remedio") {
                val faltam =
                    ambiente.apoio.remedios().observar().orEmpty().filter { it.falta() }
                GrupoDeLinhas(listOf(faltam), Modifier.alvo("comprar-remedio")) { marcados ->
                    Linha(
                        t(R.string.comprar_remedio),
                        detalhe =
                            marcados
                                .joinToString(", ") { it.nome() }
                                .ifEmpty { t(R.string.marque_o_que_esta_faltando) },
                        aoTocar = { navegador.ir("comprar-remedio") },
                        inicio = { Selo(Icons.Rounded.Medication, cores.compra) },
                        fim = { Seta() },
                    )
                }
            }
            item(key = "mais") { MaisOpcoes(ajuda, ambiente, navegador) }
        }
        if (perguntas.isNotEmpty()) {
            item(key = "titulo-perguntas") { Secao(t(R.string.esperando_sua_resposta)) }
            item(key = "perguntas") { ListaDeDecisoes(perguntas, navegador) }
        }
        item(key = "titulo-impulso") { Secao(t(R.string.antes_de_agir)) }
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
                if (ajuda?.naRua() == true) t(R.string.ligado_toque_para_ver_o_que_2)
                else t(R.string.limite_listas_e_hora_de_voltar),
                cores.alarme,
                Modifier.alvo("rua"),
            ) {
                navegador.ir("rua")
            }
        }
        item(key = "regras") {
            GrupoDeLinhas(
                listOf(
                    Triple(
                        Icons.Rounded.Gavel,
                        t(R.string.minhas_regras),
                        resumo(regras),
                    ) to "regras",
                    Triple(
                        Icons.Rounded.History,
                        t(R.string.decisoes),
                        if (emEspera > 0) contar(R.plurals.compras_em_espera, emEspera)
                        else t(R.string.o_que_voce_decidiu_e_se),
                    ) to "decisoes",
                ),
                Modifier.alvo("regras"),
            ) { (linha, rota) ->
                Linha(
                    linha.second,
                    detalhe = linha.third,
                    aoTocar = { navegador.ir(rota) },
                    inicio = { Selo(linha.first, cores.rotina) },
                    fim = { Seta() },
                )
            }
        }
    }
}

/** "São 13:20. Você tem 40 min até Reunião." */
@Composable
private fun tempo(ajuda: Ajuda): String {
    val agora = t(R.string.sao_x, ajuda.agora().hora())
    val ate = ajuda.livreAte().orElse(null)
    val marcado = ajuda.proximoMarcado().orElse(null)
    val minutos = ate?.let { Duration.between(ajuda.agora(), it).toMinutes() } ?: 0
    return when {
        ate == null || marcado == null -> t(R.string.x_o_resto_do_dia_esta, agora)
        minutos <= 0 -> agora
        else -> t(R.string.x_voce_tem_x_ate_x, agora, duracao(minutos), marcado.titulo())
    }
}

@Composable
private fun resumo(regras: List<RegraEmUso>): String {
    val ligadas = regras.count { it.termos().ligada() }
    val seguidas = regras.sumOf { it.seguidas() }
    val excecoes = regras.sumOf { it.excecoes() }
    return if (seguidas + excecoes == 0) contar(R.plurals.regras_ligadas, ligadas)
    else t(R.string.nesta_semana_x_seguidas_x_excecoes, seguidas.toString(), excecoes.toString())
}

@Composable
private fun caminhos(ajuda: Ajuda, ambiente: Ambiente, navegador: Navegador): List<Caminho> {
    val comecar = ajuda.comecar().orElse(null)
    val passo = ajuda.passo().orElse(null)?.ler().orEmpty()
    val parada = ajuda.retomar().orElse(null)
    val noFoco = ajuda.sessao().isPresent
    val depoisDeComecar = { navegador.ir("foco") }
    return listOfNotNull(
        if (comecar == null)
            Caminho(
                Icons.Rounded.PlayArrow,
                t(R.string.anotar_uma_tarefa),
                t(R.string.nao_ha_tarefas_abertas_para_agora),
                cores.tarefa,
            ) {
                navegador.ir("anotar/tipo/TAREFA")
            }
        else
            Caminho(
                Icons.Rounded.PlayArrow,
                t(R.string.comecar),
                "${comecar.titulo()}: ${passo.noMeioDaFrase()}",
                cores.tarefa,
            ) {
                ambiente.apoio.comecar(comecar, passo, depoisDeComecar)
            },
        if (ajuda.tarefas().size > 1)
            Caminho(
                Icons.Rounded.FilterList,
                t(R.string.escolher),
                t(
                    R.string.x_tarefas_abertas_x_cabem_agora,
                    ajuda.tarefas().size.toString(),
                    ajuda.quantasCabem().toString(),
                ),
                cores.compra,
            ) {
                navegador.ir("escolher")
            }
        else null,
        if (parada != null || noFoco)
            Caminho(
                Icons.AutoMirrored.Rounded.Undo,
                t(R.string.retomar),
                parada?.ondeParou() ?: ajuda.sessao().get().titulo(),
                cores.rotina,
            ) {
                navegador.ir(if (parada == null) "foco" else "retomar")
            }
        else null,
        Caminho(
            Icons.Rounded.Refresh,
            t(R.string.reorganizar),
            if (ajuda.minutosMarcados() > 0)
                t(R.string.x_de_compromissos_pela_frente, duracao(ajuda.minutosMarcados()))
            else t(R.string.mudar_de_dia_o_que_nao),
            cores.alarme,
        ) {
            navegador.ir("reorganizar")
        },
    )
}

@Composable
private fun ItemDoDia.ondeParou(): String {
    val pista = item().pista(dia())
    return if (pista.isEmpty()) titulo() else t(R.string.x_parou_em_x, titulo(), pista)
}

@Composable
private fun LinhaDoCaminho(caminho: Caminho) =
    Linha(
        caminho.nome,
        detalhe = caminho.detalhe,
        aoTocar = caminho.aoTocar,
        inicio = { Selo(caminho.icone, caminho.par) },
        fim = { Seta() },
    )

/** O que aparece menos. Cada um também termina em algo feito. */
@Composable
private fun MaisOpcoes(ajuda: Ajuda, ambiente: Ambiente, navegador: Navegador) {
    var aberto by rememberSaveable { mutableStateOf(false) }
    val abrirHoje = { navegador.aba("hoje") }
    val opcoes =
        listOf(
            Triple(
                if (ajuda.poucaEnergia()) t(R.string.voltar_ao_dia_inteiro)
                else t(R.string.estou_com_pouca_energia),
                if (ajuda.poucaEnergia()) t(R.string.mostrar_tudo_de_novo_em_hoje)
                else t(R.string.hoje_mostra_so_o_essencial_ate),
            ) {
                ambiente.apoio.poucaEnergia(!ajuda.poucaEnergia(), abrirHoje)
            },
            Triple(t(R.string.nao_consigo_parar), t(R.string.encerra_o_foco_e_o_lazer)) {
                navegador.ir("parar")
            },
            Triple(t(R.string.preciso_descansar), t(R.string.uma_pausa_com_hora_para_voltar)) {
                navegador.ir("descansar")
            },
            Triple(t(R.string.fiquei_dias_fora), t(R.string.ver_so_hoje_e_o_que)) {
                navegador.ir("reorganizar")
            },
        )
    GrupoDeLinhas(listOf(Unit)) {
        Linha(
            t(R.string.mais_opcoes),
            detalhe = t(R.string.pouca_energia_parar_descansar_e_voltar),
            aoTocar = { aberto = !aberto },
            fim = {
                Icon(
                    if (aberto) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    if (aberto) t(R.string.esconder) else t(R.string.mostrar),
                )
            },
        )
        if (aberto)
            Column {
                opcoes.forEach { (nome, detalhe, aoTocar) ->
                    Linha(nome, detalhe = detalhe, aoTocar = aoTocar, fim = { Seta() })
                }
            }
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
private fun comAjuda(ambiente: Ambiente): Ajuda? {
    LifecycleResumeEffect(ambiente) {
        ambiente.apoio.carregar()
        onPauseOrDispose {}
    }
    return ambiente.apoio.ajuda().observar()
}

/** Uma tarefa só passa na frente. O resto continua onde está. */
@Composable
fun EscolherTela(ambiente: Ambiente, navegador: Navegador) {
    val ajuda = comAjuda(ambiente)
    PaginaInterna(t(R.string.escolher), navegador::voltar) {
        if (ajuda == null) return@PaginaInterna
        Text(t(R.string.qual_vem_primeiro_hoje), style = MaterialTheme.typography.headlineSmall)
        val (cabem, naoCabem) = ajuda.tarefas().partition { ajuda.cabeAgora(it) }
        Opcoes(t(R.string.cabem_no_tempo_livre), cabem, ambiente, navegador)
        Opcoes(t(R.string.precisam_de_mais_tempo), naoCabem, ambiente, navegador)
    }
}

@Composable
private fun Opcoes(
    titulo: String,
    tarefas: List<ItemDoDia>,
    ambiente: Ambiente,
    navegador: Navegador,
) {
    if (tarefas.isEmpty()) return
    Secao(titulo)
    GrupoDeLinhas(tarefas) { tarefa ->
        Linha(
            tarefa.titulo(),
            detalhe =
                (listOfNotNull(tarefa.relevancia().motivo()) + tarefa.detalhes())
                    .joinToString(", "),
            aoTocar = { ambiente.apoio.escolher(tarefa) { navegador.aba("hoje") } },
            fim = { Seta() },
        )
    }
}

/** Onde estava, onde parou e o caminho de volta. */
@Composable
fun RetomarTela(ambiente: Ambiente, navegador: Navegador) {
    val ajuda = comAjuda(ambiente)
    var anotando by rememberSaveable { mutableStateOf(false) }
    var distracao by rememberSaveable { mutableStateOf("") }
    PaginaInterna(t(R.string.retomar), navegador::voltar) {
        if (ajuda == null) return@PaginaInterna
        val tarefa = ajuda.retomar().orElse(null) ?: return@PaginaInterna
        val noFoco = ajuda.sessao().isPresent
        val pista = tarefa.item().pista(tarefa.dia())
        fun retomar() = ambiente.apoio.retomar(tarefa, noFoco) { navegador.trocar("foco") }
        Cartao(cor = cores.rotina.fundo, corDoTexto = cores.rotina.texto) {
            Text(t(R.string.voce_estava_em), style = MaterialTheme.typography.labelMedium)
            Text(tarefa.titulo(), style = MaterialTheme.typography.headlineSmall)
            if (pista.isNotEmpty()) Text(t(R.string.parou_em_x, pista))
            else tarefa.proximoPasso().orElse(null)?.let { Text(t(R.string.proximo_passo_x, it)) }
        }
        if (!anotando) {
            BotaoPrincipal(
                t(R.string.voltar_para_a_tarefa),
                Modifier.fillMaxWidth(),
                aoTocar = ::retomar,
            )
            BotaoSuave(t(R.string.anotar_o_que_me_distraiu_e), Modifier.fillMaxWidth()) {
                anotando = true
            }
            return@PaginaInterna
        }
        CampoDeTexto(distracao, t(R.string.o_que_distraiu_voce), ditado = true) { distracao = it }
        BotaoPrincipal(
            t(R.string.guardar_e_voltar),
            Modifier.fillMaxWidth(),
            ativo = distracao.isNotBlank(),
        ) {
            ambiente.foco.anotar(distracao)
            retomar()
        }
    }
}

/** Mostra o que está aberto e encerra tudo de uma vez. */
@Composable
fun PararTela(ambiente: Ambiente, navegador: Navegador) {
    val ajuda = comAjuda(ambiente)
    PaginaInterna(t(R.string.nao_consigo_parar), navegador::voltar) {
        if (ajuda == null) return@PaginaInterna
        val abertos =
            listOfNotNull(ajuda.sessao().orElse(null)?.titulo()) + ajuda.lazer().map { it.titulo() }
        if (abertos.isEmpty()) {
            Text(
                t(R.string.nada_esta_aberto_no_app),
                style = MaterialTheme.typography.headlineSmall,
            )
            Apoio(t(R.string.marque_uma_pausa_curta_quando_ela))
            BotaoPrincipal(t(R.string.fazer_uma_pausa), Modifier.fillMaxWidth()) {
                navegador.trocar("descansar")
            }
            return@PaginaInterna
        }
        Text(t(R.string.esta_aberto_agora), style = MaterialTheme.typography.headlineSmall)
        GrupoDeLinhas(abertos) { Linha(it) }
        BotaoPrincipal(t(R.string.parar_agora), Modifier.fillMaxWidth()) {
            ambiente.apoio.pararTudo { navegador.aba("hoje") }
        }
    }
}

@Composable
fun DescansarTela(ambiente: Ambiente, navegador: Navegador) {
    val volta = t(R.string.voltar_da_pausa)
    PaginaInterna(t(R.string.preciso_descansar), navegador::voltar) {
        Text(t(R.string.de_quanto_tempo), style = MaterialTheme.typography.headlineSmall)
        GrupoDeLinhas(listOf(5, 10, 15, 30)) { minutos ->
            Linha(
                duracao(minutos.toLong()),
                aoTocar = {
                    ambiente.apoio.descansar(minutos, volta) { navegador.aba("hoje") }
                },
                fim = { Seta() },
            )
        }
        Apoio(t(R.string.o_app_chama_voce_quando_a))
    }
}
