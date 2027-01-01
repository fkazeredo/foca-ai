package com.fksoftwares.focaai.adapter.`in`.ui.tela

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.application.port.`in`.DecisaoEmPauta
import com.fksoftwares.focaai.domain.decisao.Avaliacao
import com.fksoftwares.focaai.domain.decisao.Caminho
import com.fksoftwares.focaai.domain.decisao.Decisao
import com.fksoftwares.focaai.domain.decisao.Fase
import com.fksoftwares.focaai.domain.shared.Id
import java.time.LocalDateTime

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
        if (reflexao.dilema().detalhe().isNotEmpty()) OQueEscreveu(decisao)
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

/** Durante a espera, a mensagem fica fechada. Depois, dá para copiar e enviar. */
@Composable
private fun OQueEscreveu(decisao: Decisao) {
    val dilema = decisao.reflexao().dilema()
    if (decisao.textoFechado(LocalDateTime.now())) {
        val volta = decisao.voltarEm().get()
        Cartao {
            Text(
                t(R.string.o_que_voce_escreveu_esta_guardado),
                style = MaterialTheme.typography.titleSmall,
            )
            Apoio(t(R.string.abre_x_as_x, volta.toLocalDate().curto().lowercase(), volta.hora()))
        }
        return
    }
    val contexto = LocalContext.current
    Cartao {
        Text(dilema.detalhe(), style = MaterialTheme.typography.bodyLarge)
        if (dilema.caminho() == Caminho.RESPONDER)
            BotaoSuave(t(R.string.copiar_o_texto)) {
                contexto
                    .getSystemService(ClipboardManager::class.java)
                    .setPrimaryClip(ClipData.newPlainText(null, dilema.detalhe()))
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
