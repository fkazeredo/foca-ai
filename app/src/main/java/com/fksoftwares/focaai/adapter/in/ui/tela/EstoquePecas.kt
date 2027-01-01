package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Cadastro
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.RemedioAberto
import com.fksoftwares.focaai.domain.dia.ItemDoDia
import com.fksoftwares.focaai.domain.estoque.Previsao
import com.fksoftwares.focaai.domain.item.Porcao
import java.math.BigDecimal
import java.time.LocalDate

/** O tamanho, ou o que dizer quando a pessoa não sabe os mg. */
@Composable
private fun tamanho(miligramas: BigDecimal): String =
    if (miligramas.signum() > 0) miligramas.emMg() else t(R.string.sem_mg_informado)

/** De que a dose é feita e quantos a pessoa tem de cada. Tudo é opcional. */
@Composable
fun CampoDeDose(rascunho: Rascunho, cadastro: Cadastro) {
    val porcoes = rascunho.porcoesAtuais(cadastro)
    /** A posição na lista, ou o tamanho dela para somar outro. */
    var editando by rememberSaveable { mutableStateOf<Int?>(null) }
    Text(t(R.string.dose_e_quantidade), style = MaterialTheme.typography.titleSmall)
    if (porcoes.isNotEmpty())
        GrupoDeLinhas(porcoes.withIndex().toList()) { (indice, porcao) ->
            val nome = tamanho(porcao.miligramas)
            Linha(
                nome,
                detalhe =
                    listOf(
                            t(R.string.x_por_vez, porcao.unidades),
                            rascunho.tenho(
                                porcao,
                                cadastro,
                            )?.let { t(R.string.tem_x, it) } ?: t(R.string.nao_contado),
                        )
                        .joinToString(", "),
                aoTocar = { editando = indice },
                fim = {
                    IconButton({ rascunho.porcoes = porcoes - porcao }) {
                        Icon(Icons.Rounded.Close, t(R.string.tirar_x, nome))
                    }
                },
            )
        }
    val total = porcoes.sumOf { it.miligramas * BigDecimal(it.unidades) }
    if (total.signum() > 0) Apoio(t(R.string.dose_de_x, total.emMg()))
    BotaoSuave(
        if (porcoes.isEmpty()) t(R.string.dizer_a_dose_e_quantos_tenho)
        else t(R.string.somar_outro_tamanho),
        Modifier.fillMaxWidth(),
    ) {
        editando = porcoes.size
    }
    Apoio(
        t(R.string.cada_feito_desconta_da_quantidade_e)
    )
    editando?.let { posicao ->
        val atual = porcoes.getOrNull(posicao)
        DialogoDaPorcao(
            atual?.copy(tenho = rascunho.tenho(atual, cadastro)),
            outras = porcoes.filterIndexed { indice, _ -> indice != posicao },
            aoFechar = { editando = null },
        ) { nova ->
            // Mudar só a dose não é contar de novo.
            val contou =
                atual == null ||
                    nova.miligramas.compareTo(atual.miligramas) != 0 ||
                    nova.tenho != rascunho.tenho(atual, cadastro)
            val guardada = if (contou) nova else nova.copy(tenho = atual.tenho)
            rascunho.porcoes = porcoes.take(posicao) + guardada + porcoes.drop(posicao + 1)
            editando = null
        }
    }
}

private fun String.numero(): BigDecimal? = replace(',', '.').toBigDecimalOrNull()

@Composable
private fun DialogoDaPorcao(
    atual: PorcaoEmEdicao?,
    outras: List<PorcaoEmEdicao>,
    aoFechar: () -> Unit,
    aoConfirmar: (PorcaoEmEdicao) -> Unit,
) {
    val mgInicial = atual?.miligramas?.takeIf { it.signum() > 0 }
    var miligramas by rememberSaveable {
        mutableStateOf(mgInicial?.toPlainString()?.replace('.', ',').orEmpty())
    }
    var unidades by rememberSaveable { mutableStateOf((atual?.unidades ?: 1).toString()) }
    var tenho by rememberSaveable { mutableStateOf(atual?.tenho?.toString().orEmpty()) }
    val mg = if (miligramas.isBlank()) BigDecimal.ZERO else miligramas.numero()
    val repetida = mg != null && outras.any { it.miligramas.compareTo(mg) == 0 }
    val porVez = unidades.toIntOrNull() ?: 0
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text(t(R.string.dose_e_quantidade)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CampoDeNumero(miligramas, t(R.string.quantos_mg_cada_um_tem), decimal = true) {
                    miligramas = it
                }
                CampoDeNumero(unidades, t(R.string.quantos_voce_toma_por_vez)) { unidades = it }
                CampoDeNumero(tenho, t(R.string.quantos_voce_tem_agora)) { tenho = it }
                if (repetida) Apoio(t(R.string.esse_tamanho_ja_esta_na_dose))
            }
        },
        confirmButton = {
            TextButton(
                { aoConfirmar(PorcaoEmEdicao(mg!!, porVez, tenho.toIntOrNull())) },
                enabled = mg != null && !repetida && porVez in 1..Porcao.MAIS_UNIDADES,
            ) {
                Text(t(R.string.pronto))
            }
        },
        dismissButton = { TextButton(aoFechar) { Text(t(R.string.cancelar)) } },
    )
}

/** Até quando dá, em poucas palavras. */
@Composable
fun Previsao.situacao(): String {
    val falta = falta().orElse(null)
    return when {
        estoque().resta() == 0 -> t(R.string.acabou)
        falta == null -> t(R.string.longe_de_acabar)
        !falta.isAfter(LocalDate.now()) -> t(R.string.nao_da_para_a_proxima_dose)
        else -> t(R.string.da_ate_x, falta.minusDays(1).curto().noMeioDaFrase())
    }
}

@Composable
private fun Previsao.nome(): String {
    val miligramas = estoque().miligramas()
    return if (miligramas.signum() > 0) "${estoque().nome()}, ${miligramas.emMg()}"
    else estoque().nome()
}

/** Em Hoje, até a pessoa dizer que comprou. */
@Composable
fun CartaoAcabando(previsoes: List<Previsao>, ambiente: Ambiente, modifier: Modifier = Modifier) {
    var comprando by rememberSaveable { mutableStateOf(false) }
    Destaque(modifier) {
        Text(t(R.string.remedio_acabando), style = MaterialTheme.typography.titleMedium)
        previsoes.forEach { previsao ->
            Text(
                t(
                    R.string.x_x_tem_x,
                    previsao.nome(),
                    previsao.situacao().noMeioDaFrase(),
                    previsao.estoque().resta(),
                ),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        BotaoSuave(t(R.string.comprei_mais), Modifier.fillMaxWidth()) { comprando = true }
    }
    if (comprando)
        DialogoDeQuantidades(
            t(R.string.quantos_voce_comprou),
            previsoes.map { it.estoque().chave() to it.nome() },
            { comprando = false },
        ) { quantos ->
            comprando = false
            ambiente.hoje.comprar(
                previsoes
                    .filter { it.estoque().chave() in quantos }
                    .groupBy { it.estoque().nome() }
                    .mapValues { (_, lista) ->
                        lista.associate {
                            it.estoque().miligramas() to quantos.getValue(it.estoque().chave())
                        }
                    }
            )
        }
}

/** Na tela de um remédio: a dose, até quando dá e o que corrigir. */
@Composable
fun DoseEEstoque(
    item: ItemDoDia,
    remedio: RemedioAberto,
    ambiente: Ambiente,
    navegador: Navegador,
) {
    val porcoes = item.item().plano().detalhes().dose().porcoes()
    var corrigindo by remember { mutableStateOf<Porcao?>(null) }
    var comprando by remember { mutableStateOf(false) }
    Secao(t(R.string.dose_e_quantidade))
    if (porcoes.isEmpty())
        BotaoSuave(t(R.string.dizer_a_dose_e_quantos_tenho), Modifier.fillMaxWidth()) {
            navegador.ir("anotar/editar/${item.id()}")
        }
    else {
        GrupoDeLinhas(porcoes) { porcao ->
            val previsao = remedio.previsao(porcao).orElse(null)
            val quantos =
                if (previsao == null) t(R.string.nao_contado)
                else t(R.string.tem_x_x, previsao.estoque().resta(), previsao.situacao())
            Linha(
                tamanho(porcao.miligramas()),
                detalhe = t(R.string.x_por_vez_x, porcao.unidades(), quantos),
                aoTocar = { corrigindo = porcao },
                fim = { Icon(Icons.Rounded.Edit, t(R.string.corrigir_a_quantidade)) },
            )
        }
        val esquecidos = porcoes.maxOf { remedio.previsao(it).map(Previsao::semResposta).orElse(0) }
        if (esquecidos > 0)
            Apoio(contar(R.plurals.doses_sem_resposta, esquecidos))
        BotaoSuave(t(R.string.comprei_mais), Modifier.fillMaxWidth()) { comprando = true }
    }
    UltimosDias(remedio.ultimosDias, navegador)
    corrigindo?.let { porcao ->
        val nome = tamanho(porcao.miligramas())
        DialogoDeQuantidades(
            t(R.string.quantos_voce_tem_agora_2),
            listOf(nome to nome),
            { corrigindo = null },
            remedio.previsao(porcao).map { it.estoque().resta() }.orElse(null),
        ) {
            corrigindo = null
            ambiente.item.contar(item, mapOf(porcao.miligramas() to it.getValue(nome)))
        }
    }
    if (comprando)
        DialogoDeQuantidades(
            t(R.string.quantos_voce_comprou),
            porcoes.map { it.miligramas().toPlainString() to tamanho(it.miligramas()) },
            { comprando = false },
        ) { quantos ->
            comprando = false
            ambiente.item.comprar(item, quantos.mapKeys { (chave, _) -> BigDecimal(chave) })
        }
}

/** Para marcar o que foi tomado e esquecido, ou desfazer o que foi marcado errado. */
@Composable
private fun UltimosDias(dias: List<ItemDoDia>, navegador: Navegador) {
    if (dias.isEmpty()) return
    Secao(t(R.string.ultimos_dias))
    GrupoDeLinhas(dias) { item ->
        val hora = item.respondidoEm().orElse(null)?.hora().orEmpty()
        Linha(
            item.dia().curto(),
            detalhe =
                when {
                    item.aberto() -> t(R.string.falta_confirmar)
                    item.feito() -> t(R.string.feito_as_x, hora)
                    else -> t(R.string.pulado_as_x, hora)
                },
            aoTocar = { navegador.ir(item.rota()) },
            fim = { Seta() },
        )
    }
    Apoio(t(R.string.toque_em_um_dia_para_corrigir))
}

/**
 * Um número para cada linha. Só devolve as que foram preenchidas.
 *
 * @param linhas uma chave e o nome que aparece
 */
@Composable
private fun DialogoDeQuantidades(
    titulo: String,
    linhas: List<Pair<String, String>>,
    aoFechar: () -> Unit,
    inicial: Int? = null,
    aoConfirmar: (Map<String, Int>) -> Unit,
) {
    val textos = remember {
        mutableStateMapOf<String, String>().apply {
            if (inicial != null) linhas.forEach { (chave, _) -> put(chave, inicial.toString()) }
        }
    }
    val quantos = textos.mapNotNull { (chave, texto) -> texto.toIntOrNull()?.let { chave to it } }
    AlertDialog(
        onDismissRequest = aoFechar,
        title = { Text(titulo) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                linhas.forEach { (chave, nome) ->
                    CampoDeNumero(textos[chave].orEmpty(), nome) { textos[chave] = it }
                }
            }
        },
        confirmButton = {
            TextButton({ aoConfirmar(quantos.toMap()) }, enabled = quantos.isNotEmpty()) {
                Text(t(R.string.pronto))
            }
        },
        dismissButton = { TextButton(aoFechar) { Text(t(R.string.cancelar)) } },
    )
}
