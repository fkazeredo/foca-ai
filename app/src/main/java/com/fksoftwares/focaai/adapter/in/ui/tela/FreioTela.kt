package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.FreioViewModel
import com.fksoftwares.focaai.domain.dia.ItemDoDia
import com.fksoftwares.focaai.domain.item.Acao
import com.fksoftwares.focaai.domain.regra.Atitude
import com.fksoftwares.focaai.domain.regra.Freada
import com.fksoftwares.focaai.domain.regra.Momento
import com.fksoftwares.focaai.domain.regra.Termos
import com.fksoftwares.focaai.domain.shared.Id
import java.time.LocalDate
import kotlinx.coroutines.delay

/** O tempo que a exceção pede. Curto, mas suficiente para o impulso não decidir sozinho. */
private const val SEGUNDOS_ANTES_DA_EXCECAO = 10

private enum class Parte {
    REGRA,
    MOTIVO,
    IMPREVISTO,
}

/** A regra por cima de tudo, na hora em que ela vale. Voltar não faz nem uma coisa nem outra. */
@Composable
fun FreioTela(ambiente: Ambiente, navegador: Navegador) {
    val visto = ambiente.freio.aberto().observar() ?: return
    val freada = visto.freada ?: return
    var parte by remember(visto) { mutableStateOf(Parte.REGRA) }
    fun voltar() {
        if (parte == Parte.REGRA) ambiente.freio.fechar() else parte = Parte.REGRA
    }
    BackHandler { voltar() }
    Surface(
        Modifier.fillMaxSize().pointerInput(Unit) {},
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(Modifier.safeDrawingPadding()) {
            PaginaInterna(t(R.string.antes_de_agir), ::voltar) {
                when (parte) {
                    Parte.REGRA -> ARegra(ambiente, navegador, visto, freada) { parte = it }
                    Parte.MOTIVO -> Motivo(freada) { ambiente.freio.abrirExcecao(visto, it) }
                    Parte.IMPREVISTO ->
                        Imprevisto { ambiente.freio.relatarImprevisto(visto, it) }
                }
            }
        }
    }
}

@Composable
private fun ARegra(
    ambiente: Ambiente,
    navegador: Navegador,
    visto: FreioViewModel.Aberto,
    freada: Freada,
    aoMudar: (Parte) -> Unit,
) {
    val inteiro = Modifier.fillMaxWidth()
    CartaoDaRegra(freada.termos())
    if (freada.seguidas() > 0) Apoio(contar(R.plurals.seguiu_na_semana, freada.seguidas()))
    BotaoPrincipal(freada.termos().aoSeguir(), inteiro) {
        ambiente.freio.seguir(visto) { navegador.ir("foco") }
    }
    when (freada.saida()) {
        Freada.Saida.EXCECAO -> {
            ComEspera(visto, t(R.string.abrir_excecao)) { aoMudar(Parte.MOTIVO) }
            Apoio(contar(R.plurals.excecoes_restantes, freada.restantes()))
        }
        Freada.Saida.MESMO_ASSIM ->
            ComEspera(visto, t(R.string.seguir_mesmo_assim)) {
                ambiente.freio.abrirExcecao(visto, "")
            }
        else ->
            Apoio(
                if (freada.termos().excecoes() == 0) t(R.string.esta_regra_nao_tem_excecao)
                else t(R.string.voce_ja_usou_as_excecoes_desta)
            )
    }
    if (visto.impulso.momento() == Momento.ADIAR) Saidas(ambiente, navegador, visto)
    if (freada.aceitaImprevisto())
        BotaoDeTexto(t(R.string.aconteceu_um_imprevisto), inteiro) { aoMudar(Parte.IMPREVISTO) }
}

@Composable
fun CartaoDaRegra(termos: Termos) =
    Cartao(cor = cores.alarme.fundo, corDoTexto = cores.alarme.texto) {
        Text(t(R.string.sua_regra), style = MaterialTheme.typography.labelMedium)
        Text(termos.texto().ler(), style = MaterialTheme.typography.headlineSmall)
    }

/** O botão diz o que vai acontecer, e não só "ok". */
@Composable
fun Termos.aoSeguir(): String =
    when (atitude()) {
        Atitude.ESPERAR -> t(R.string.esperar)
        Atitude.ENCERRAR -> t(R.string.encerrar_as_compras)
        Atitude.PRIMEIRO_PASSO -> t(R.string.fazer_so_o_primeiro_passo)
        Atitude.MAIS_CINCO -> t(R.string.continuar_mais_5_minutos)
        Atitude.OUTRA_COISA -> t(R.string.vou_fazer_isso_agora)
    }

/** Só libera depois de alguns segundos. A contagem começa de novo a cada vez. */
@Composable
private fun ComEspera(chave: Any, texto: String, aoTocar: () -> Unit) {
    var faltam by remember(chave) { mutableIntStateOf(SEGUNDOS_ANTES_DA_EXCECAO) }
    LaunchedEffect(chave) {
        while (faltam > 0) {
            delay(1_000)
            faltam--
        }
    }
    BotaoSuave(
        if (faltam > 0) t(R.string.x_em_x_s, texto, faltam) else texto,
        Modifier.fillMaxWidth(),
        ativo = faltam == 0,
        aoTocar = aoTocar,
    )
}

/** Adiar de novo sem exceção não deixa a tarefa presa: dá para diminuir ou desistir dela. */
@Composable
private fun Saidas(ambiente: Ambiente, navegador: Navegador, visto: FreioViewModel.Aberto) {
    val id = visto.impulso.item().orElse(null) ?: return
    val dia = visto.impulso.dia().orElse(null) ?: return
    LaunchedEffect(id) { ambiente.item.abrir(id, dia) }
    val item = ambiente.item.aberto().observar()?.takeIf { it.id() == id } ?: return
    if (item.tipo().aceitaFoco())
        BotaoSuave(t(R.string.dividir_em_um_passo_menor), Modifier.fillMaxWidth()) {
            ambiente.freio.fechar()
            navegador.ir("ajuda/$id/$dia")
        }
    BotaoDeTexto(t(R.string.desistir_disso), Modifier.fillMaxWidth()) { desistir(ambiente, item) }
}

private fun desistir(ambiente: Ambiente, item: ItemDoDia) {
    ambiente.freio.fechar()
    ambiente.item.desistir(item, ambiente.hoje::carregar)
}

@Composable
private fun Motivo(freada: Freada, aoEscolher: (String) -> Unit) {
    Text(t(R.string.por_que_hoje), style = MaterialTheme.typography.headlineSmall)
    val motivos =
        listOf(
            t(R.string.falta_pouco_para_terminar),
            t(R.string.a_regra_nao_serve_para_hoje),
            t(R.string.so_quero_continuar),
        )
    GrupoDeLinhas(motivos) { motivo ->
        Linha(motivo, aoTocar = { aoEscolher(motivo) }, fim = { Seta() })
    }
    Apoio(t(R.string.excecoes_que_restam_depois_desta_x, freada.restantes() - 1))
}

@Composable
private fun Imprevisto(aoConfirmar: (String) -> Unit) {
    var texto by remember { mutableStateOf("") }
    Text(t(R.string.o_que_aconteceu), style = MaterialTheme.typography.headlineSmall)
    CampoDeTexto(texto, t(R.string.conte_em_uma_frase), ditado = true, linhas = 3) { texto = it }
    Apoio(t(R.string.um_imprevisto_nao_gasta_excecao_ele))
    BotaoPrincipal(t(R.string.continuar), Modifier.fillMaxWidth(), ativo = texto.isNotBlank()) {
        aoConfirmar(texto)
    }
}

/** O botão da notificação que tem regra chega aqui. */
@Composable
fun ChegadaDoAviso(ambiente: Ambiente, navegador: Navegador, argumentos: List<String>) {
    LaunchedEffect(argumentos) {
        val (id, dia, acao) = argumentos
        ambiente.item.responderPeloAviso(Id.de(id), LocalDate.parse(dia), Acao.valueOf(acao)) {
            ambiente.hoje.carregar()
        }
        navegador.voltar()
    }
}
