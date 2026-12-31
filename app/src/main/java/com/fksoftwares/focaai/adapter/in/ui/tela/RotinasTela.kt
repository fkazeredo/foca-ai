package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Tudo
import com.fksoftwares.focaai.domain.rotina.Rotina
import com.fksoftwares.focaai.domain.shared.Id
import com.fksoftwares.focaai.domain.shared.Recorrencia
import java.time.LocalTime
import java.util.Optional

/** Conjuntos que se repetem. Vários podem valer no mesmo dia. */
@Composable
fun RotinasTela(ambiente: Ambiente, navegador: Navegador) {
    LifecycleResumeEffect(ambiente) {
        ambiente.tudo.carregar()
        onPauseOrDispose {}
    }
    val tudo = ambiente.tudo.estado().observar() ?: return
    PaginaDeAba("Rotinas", acoes = { BotaoDestravar(navegador) }) {
        if (tudo.rotinas.isEmpty())
            item(key = "sem-rotinas") {
                Vazio(
                    "Monte o que se repete",
                    "Trabalho, cuidados, fim de semana. Cada rotina tem seus dias, e no mesmo dia cabem várias.",
                    "Criar rotina",
                ) {
                    navegador.ir("rotina-form")
                }
            }
        tudo.rotinas.forEachIndexed { indice, rotina ->
            umaRotina(rotina, tudo, indice == 0, ambiente, navegador)
        }
        if (tudo.rotinas.isNotEmpty())
            item(key = "nova") {
                BotaoSuave("Nova rotina", Modifier.fillMaxWidth()) { navegador.ir("rotina-form") }
            }
    }
}

private fun LazyListScope.umaRotina(
    rotina: Rotina,
    tudo: Tudo,
    primeira: Boolean,
    ambiente: Ambiente,
    navegador: Navegador,
) {
    val itens =
        tudo.itens
            .filter { it.plano().todaVez() && it.plano().rotina() == Optional.of(rotina.id()) }
            .sortedBy { it.plano().quando().hora().map(::aPartirDas4).orElse(Int.MAX_VALUE) }
    item(key = "rotina-${rotina.id()}") {
        Column(if (primeira) Modifier.alvo("rotina") else Modifier) {
            Cabecalho(rotina, tudo, ambiente, navegador)
            if (itens.isNotEmpty())
                GrupoDeLinhas(itens) { item ->
                    Linha(
                        item.titulo(),
                        detalhe = item.tipo().nome(),
                        aoTocar = { navegador.ir("item/${item.id()}/${tudo.hoje}") },
                        inicio = { Selo(item.tipo().icone(), item.tipo().par()) },
                        fim = {
                            Text(
                                item.plano().quando().hora().map { it.texto() }.orElse("Quando der"),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        },
                    )
                }
            BotaoDeTexto("Pôr algo em ${rotina.nome().texto()}") {
                navegador.ir("anotar/rotina/${rotina.id()}")
            }
        }
    }
}

/** A madrugada vem no fim da lista, junto da noite a que pertence. */
private fun aPartirDas4(hora: LocalTime) = Math.floorMod(hora.toSecondOfDay() - 4 * 3600, 24 * 3600)

@Composable
private fun Cabecalho(
    rotina: Rotina,
    tudo: Tudo,
    ambiente: Ambiente,
    navegador: Navegador,
) {
    val vale = rotina.vale(tudo.hoje)
    Linha(
        rotina.nome().texto(),
        detalhe =
            (if (rotina.dias().repete()) rotina.dias().texto() else "Quando eu ligar") +
                if (vale) ", vale hoje" else ", não vale hoje",
        inicio = { Selo(Icons.Rounded.Repeat, cores.destaque) },
        fim = {
            IconButton({ navegador.ir("rotina-form/${rotina.id()}") }) {
                Icon(Icons.Rounded.Edit, "Editar ${rotina.nome().texto()}")
            }
            Switch(
                vale,
                { ambiente.tudo.ligarRotina(rotina.id(), tudo.hoje, it) },
                Modifier.semantics {
                    contentDescription = "${rotina.nome().texto()} vale hoje"
                },
            )
        },
    )
}

private const val QUANDO_EU_LIGAR = "NENHUMA"

@Composable
fun RotinaForm(ambiente: Ambiente, navegador: Navegador, id: String?) {
    LaunchedEffect(id) { ambiente.tudo.carregar() }
    val tudo = ambiente.tudo.estado().observar() ?: return
    val rotina = tudo.rotinas.firstOrNull { it.id().valor() == id }
    if (id != null && rotina == null) return
    var nome by rememberSaveable { mutableStateOf(rotina?.nome()?.texto().orEmpty()) }
    var dias by rememberSaveable {
        mutableStateOf(rotina?.dias()?.codigo() ?: Recorrencia.diasUteis().codigo())
    }
    val semanal = Recorrencia.de(dias).dias().isNotEmpty()
    Formulario(
        if (rotina == null) "Nova rotina" else "Editar rotina",
        navegador::voltar,
        {
            ambiente.tudo.salvarRotina(
                id?.let(Id::de),
                nome,
                Recorrencia.de(dias),
                navegador::voltar,
            )
        },
        podeSalvar = nome.isNotBlank(),
    ) {
        CampoDeTexto(nome, "Nome", ditado = true) { nome = it }
        Text("Quando vale?", style = MaterialTheme.typography.titleSmall)
        Opcoes(
            listOf(
                "SEMANAL" to "Dias da semana",
                "DIARIA" to "Todo dia",
                QUANDO_EU_LIGAR to "Quando eu ligar",
            ),
            if (semanal) "SEMANAL" else dias,
        ) {
            dias = if (it != "SEMANAL") it else if (semanal) dias else Recorrencia.diasUteis().codigo()
        }
        if (semanal)
            DiasDaSemana(Recorrencia.de(dias).dias()) { novos ->
                if (novos.isNotEmpty()) dias = Recorrencia.nosDias(novos).codigo()
            }
        Apoio("Depois de criar, ponha dentro o que quiser: tarefa, compromisso, lembrete e o resto.")
        if (rotina != null)
            Excluir(
                "Excluir rotina",
                "Leva junto o que se repete nela. O que já foi feito continua no histórico.",
            ) {
                ambiente.tudo.excluirRotina(rotina.id(), navegador::voltar)
            }
    }
}
