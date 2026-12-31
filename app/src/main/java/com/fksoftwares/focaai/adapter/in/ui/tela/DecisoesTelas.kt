package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.application.port.`in`.DecisaoEmPauta
import com.fksoftwares.focaai.domain.decisao.Avaliacao
import com.fksoftwares.focaai.domain.decisao.Decisao
import com.fksoftwares.focaai.domain.decisao.Fase
import com.fksoftwares.focaai.domain.shared.Id

private const val MOTIVOS_NO_CARTAO = 3

/** A única decisão que aparece em Hoje. Responder não exige abrir outra tela. */
@Composable
fun CartaoDaDecisao(
    pauta: DecisaoEmPauta,
    ambiente: Ambiente,
    navegador: Navegador,
    aoResponder: () -> Unit,
) {
    val decisao = pauta.decisao()
    val reflexao = decisao.reflexao()
    val par = if (pauta.fase() == Fase.EM_ESPERA) null else cores.compra
    Cartao(
        cor = par?.fundo ?: MaterialTheme.colorScheme.surfaceContainerLowest,
        corDoTexto = par?.texto ?: MaterialTheme.colorScheme.onSurface,
        aoTocar = { navegador.ir("decisao/${decisao.id()}") },
    ) {
        Text(pauta.situacao(), style = MaterialTheme.typography.labelMedium)
        Text(reflexao.dilema().resumo(), style = MaterialTheme.typography.titleLarge)
        when (pauta.fase()) {
            Fase.FIM_DA_ESPERA -> {
                reflexao.contra().take(MOTIVOS_NO_CARTAO).forEach { Text(it.ler()) }
                Text(t(R.string.ainda_quer), style = MaterialTheme.typography.titleMedium)
                DuasRespostas(
                    t(R.string.desisti) to { ambiente.calma.desistir(decisao.id(), aoResponder) },
                    t(R.string.decidir_de_novo) to { navegador.ir("calma/${decisao.id()}") },
                )
            }
            Fase.VALEU_A_PENA -> Avaliar(decisao, ambiente, aoResponder)
            else -> {
                pauta.regra().orElse(null)?.let {
                    Text(t(R.string.sua_regra_x, it.texto().ler().noMeioDaFrase()))
                }
                decisao.plano().orElse(null)?.let {
                    Text(t(R.string.se_a_vontade_voltar_x, it.nome().noMeioDaFrase()))
                }
            }
        }
    }
}

@Composable
private fun Avaliar(decisao: Decisao, ambiente: Ambiente, aoResponder: () -> Unit) {
    if (decisao.razao().isNotEmpty()) Text(t(R.string.seu_motivo_foi_x, decisao.razao()))
    fun responder(avaliacao: Avaliacao) =
        ambiente.calma.responder(decisao.id(), avaliacao, aoResponder)
    DuasRespostas(
        t(R.string.nao_valeu) to { responder(Avaliacao.NAO_VALEU) },
        t(R.string.valeu) to { responder(Avaliacao.VALEU) },
    )
    BotaoDeTexto(t(R.string.ainda_nao_sei), Modifier.fillMaxWidth()) {
        responder(Avaliacao.AINDA_NAO_SEI)
    }
}

@Composable
private fun DuasRespostas(primeira: Pair<String, () -> Unit>, segunda: Pair<String, () -> Unit>) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BotaoSuave(primeira.first, Modifier.weight(1f), aoTocar = primeira.second)
        BotaoSuave(segunda.first, Modifier.weight(1f), aoTocar = segunda.second)
    }
}

/** Uma decisão inteira: os fatos, o que foi escolhido e o que ainda dá para fazer. */
@Composable
fun DecisaoTela(ambiente: Ambiente, navegador: Navegador, id: String) {
    val decisaoId = Id.de(id)
    LifecycleResumeEffect(id) {
        ambiente.calma.abrir(decisaoId)
        onPauseOrDispose {}
    }
    val pauta = ambiente.calma.aberta().observar()?.takeIf { it.decisao().id() == decisaoId }
    PaginaInterna(t(R.string.decisao), navegador::voltar) {
        if (pauta == null) return@PaginaInterna
        val decisao = pauta.decisao()
        val reflexao = decisao.reflexao()
        Text(reflexao.dilema().resumo(), style = MaterialTheme.typography.headlineSmall)
        Apoio("${pauta.situacao()}. ${reflexao.dilema().caminho().nome()}")
        if (reflexao.dilema().detalhe().isNotEmpty())
            Cartao { Text(reflexao.dilema().detalhe(), style = MaterialTheme.typography.bodyLarge) }
        if (reflexao.contra().isNotEmpty()) Fatos(t(R.string.pesa_contra), reflexao.contra())
        if (reflexao.aFavor().isNotEmpty()) Fatos(t(R.string.pesa_a_favor), reflexao.aFavor())
        pauta.regra().orElse(null)?.let { Fatos(t(R.string.sua_regra), listOf(it.texto())) }
        decisao.plano().orElse(null)?.let { plano ->
            Cartao {
                Apoio(t(R.string.se_a_vontade_voltar))
                Text(plano.nome(), style = MaterialTheme.typography.titleSmall)
            }
        }
        when (pauta.fase()) {
            Fase.VALEU_A_PENA -> Avaliar(decisao, ambiente, navegador::voltar)
            Fase.FIM_DA_ESPERA,
            Fase.EM_ESPERA -> {
                BotaoPrincipal(
                    reflexao.dilema().caminho().naoFazer(),
                    Modifier.fillMaxWidth(),
                ) {
                    ambiente.calma.desistir(decisao.id(), navegador::voltar)
                }
                BotaoSuave(t(R.string.decidir_de_novo), Modifier.fillMaxWidth()) {
                    navegador.trocar("calma/${decisao.id()}")
                }
            }
            else ->
                if (decisao.razao().isNotEmpty())
                    Cartao {
                        Apoio(t(R.string.seu_motivo))
                        Text(decisao.razao(), style = MaterialTheme.typography.bodyLarge)
                    }
        }
        Excluir(t(R.string.excluir), t(R.string.ela_deixa_de_contar_no_seu)) {
            ambiente.calma.excluir(decisao.id(), navegador::voltar)
        }
    }
}

@Composable
fun DecisoesTela(ambiente: Ambiente, navegador: Navegador) {
    LifecycleResumeEffect(ambiente) {
        ambiente.calma.carregar()
        onPauseOrDispose {}
    }
    val painel = ambiente.calma.painel().observar()
    PaginaInterna(t(R.string.decisoes), navegador::voltar) {
        if (painel == null) return@PaginaInterna
        if (painel.decisoes.isEmpty())
            Apoio(t(R.string.nenhuma_ainda_o_que_passar_por))
        else ListaDeDecisoes(painel.decisoes, navegador)
    }
}

@Composable
fun ListaDeDecisoes(decisoes: List<DecisaoEmPauta>, navegador: Navegador) =
    GrupoDeLinhas(decisoes) { pauta ->
        Linha(
            pauta.decisao().reflexao().dilema().resumo(),
            detalhe = pauta.situacao(),
            aoTocar = { navegador.ir("decisao/${pauta.decisao().id()}") },
            fim = { Seta() },
        )
    }

@Composable
fun RegrasTela(ambiente: Ambiente, navegador: Navegador) {
    LifecycleResumeEffect(ambiente) {
        ambiente.calma.carregar()
        onPauseOrDispose {}
    }
    val painel = ambiente.calma.painel().observar()
    PaginaInterna(t(R.string.minhas_regras), navegador::voltar) {
        if (painel == null) return@PaginaInterna
        Apoio(
            t(R.string.combine_agora_com_calma_quanto_tempo)
        )
        if (painel.regras.isNotEmpty())
            GrupoDeLinhas(painel.regras) { regra ->
                Linha(
                    regra.texto().ler(),
                    aoTocar = { navegador.ir("regra/${regra.id()}") },
                    fim = { Seta() },
                )
            }
        BotaoPrincipal(t(R.string.criar_regra), Modifier.fillMaxWidth()) { navegador.ir("regra") }
    }
}

/** @param argumentos vazio para uma regra nova, "sugerida/centavos" ou o identificador */
@Composable
fun RegraTela(ambiente: Ambiente, navegador: Navegador, argumentos: List<String>) {
    val sugerido = argumentos.getOrNull(1)?.toLong()
    val id = argumentos.firstOrNull().takeIf { sugerido == null }
    LaunchedEffect(id) { ambiente.calma.carregar() }
    val painel = ambiente.calma.painel().observar() ?: return
    val regra = painel.regras.firstOrNull { it.id().valor() == id }
    var limite by rememberSaveable(regra?.id()?.valor()) {
        mutableLongStateOf(regra?.limite()?.emCentavos() ?: sugerido ?: 0)
    }
    var dias by rememberSaveable(regra?.id()?.valor()) { mutableIntStateOf(regra?.dias() ?: 1) }
    Formulario(
        if (regra == null) t(R.string.criar_regra) else t(R.string.editar_regra),
        navegador::voltar,
        { ambiente.calma.salvarRegra(regra?.id(), limite, dias, navegador::voltar) },
    ) {
        EscolhaDeValor(t(R.string.em_compras_acima_de), limite, t(R.string.qualquer_valor)) {
            limite = it
        }
        Text(t(R.string.esperar_quantos_dias), style = MaterialTheme.typography.titleSmall)
        Segmentos(listOf(1, 2, 3, 7).map { it to it.toString() }, dias) { dias = it }
        if (regra != null)
            Excluir(t(R.string.excluir), t(R.string.as_decisoes_que_voce_ja_tomou)) {
                ambiente.calma.excluirRegra(regra.id(), navegador::voltar)
            }
    }
}

/** Depois da segunda compra que não valeu a pena, enquanto não há nenhuma regra. */
@Composable
fun SugestaoDeRegra(ambiente: Ambiente, navegador: Navegador) {
    val valor = ambiente.calma.regraSugerida().observar() ?: return
    AlertDialog(
        onDismissRequest = ambiente.calma::sugestaoVista,
        title = { Text(t(R.string.quer_criar_uma_regra)) },
        text = {
            Text(
                t(R.string.duas_compras_nao_valeram_a_pena)
            )
        },
        confirmButton = {
            BotaoDeTexto(t(R.string.criar_regra)) {
                ambiente.calma.sugestaoVista()
                navegador.ir("regra/sugerida/${valor.emCentavos()}")
            }
        },
        dismissButton = {
            BotaoDeTexto(t(R.string.agora_nao), aoTocar = ambiente.calma::sugestaoVista)
        },
    )
}
