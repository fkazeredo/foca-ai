package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Listas
import com.fksoftwares.focaai.domain.alarme.Alarme
import com.fksoftwares.focaai.domain.decisao.Desejo
import com.fksoftwares.focaai.domain.shared.Dinheiro
import com.fksoftwares.focaai.domain.shared.Id
import com.fksoftwares.focaai.domain.shared.Recorrencia
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

@Composable
fun ListasTela(ambiente: Ambiente, navegador: Navegador, abaInicial: String?) {
    var aba by rememberSaveable { mutableStateOf(abaInicial ?: "tarefas") }
    LifecycleResumeEffect(ambiente) {
        ambiente.listas.carregar()
        onPauseOrDispose {}
    }
    val listas = ambiente.listas.estado().observar() ?: return
    PaginaDeAba("Listas") {
        item(key = "abas") {
            Segmentos(
                listOf(
                    "tarefas" to "Tarefas",
                    "rotinas" to "Rotinas",
                    "alarmes" to "Alarmes",
                    "compras" to "Compras",
                ),
                aba,
            ) {
                aba = it
            }
        }
        when (aba) {
            "rotinas" -> rotinas(listas, navegador)
            "alarmes" -> alarmes(listas, ambiente, navegador)
            "compras" -> compras(listas, ambiente)
            else -> tarefas(listas, ambiente, navegador)
        }
    }
}

private fun LazyListScope.tarefas(listas: Listas, ambiente: Ambiente, navegador: Navegador) {
    if (listas.distracoes.isNotEmpty()) {
        item(key = "titulo-anotadas") { Secao("Anotado durante o foco") }
        item(key = "anotadas") {
            GrupoDeLinhas(listas.distracoes) { anotacao ->
                Linha(
                    anotacao.texto().texto(),
                    fim = {
                        BotaoDeTexto("Virar tarefa") {
                            ambiente.listas.virarTarefa(anotacao.id())
                        }
                        IconButton({ ambiente.listas.descartarDistracao(anotacao.id()) }) {
                            Icon(Icons.Rounded.Close, "Descartar ${anotacao.texto().texto()}")
                        }
                    },
                )
            }
        }
    }
    val abertas =
        listas.tarefas
            .filter { it.aberta() }
            .sortedWith(
                compareBy(
                    { it.plano().dia().orElse(LocalDate.MAX) },
                    { it.plano().hora().orElse(LocalTime.MAX) },
                    { it.plano().prioridade() },
                )
            )
    val feitas =
        listas.tarefas
            .filter { !it.aberta() }
            .sortedByDescending { it.concluidaEm().get() }
            .take(10)
    if (abertas.isEmpty())
        item(key = "sem-tarefas") {
            Vazio("Nenhuma tarefa aberta", "Anote o que está na cabeça. Só o título já basta.", "Criar tarefa") {
                navegador.ir("tarefa-form")
            }
        }
    abertas.groupBy { grupo(it.plano().dia().orElse(null)) }.forEach { (nome, tarefas) ->
        item(key = "titulo-$nome") { Secao(nome) }
        item(key = "grupo-$nome") {
            GrupoDeLinhas(tarefas) { tarefa ->
                Linha(
                    tarefa.titulo(),
                    detalhe =
                        listOfNotNull(
                                tarefa.plano().dia().map { it.curto() }.orElse(null),
                                tarefa.plano().hora().map { it.texto() }.orElse(null),
                                tarefa.proximoPasso().orElse(null),
                            )
                            .joinToString(", "),
                    aoTocar = { navegador.ir("tarefa/${tarefa.id()}") },
                    inicio = {
                        CirculoDeConcluir(false, tarefa.titulo()) {
                            ambiente.listas.concluirTarefa(tarefa.id())
                        }
                    },
                    fim = { if (tarefa.fixada()) Alfinete() },
                )
            }
        }
    }
    if (feitas.isNotEmpty()) {
        item(key = "titulo-feitas") { Secao("Concluídas") }
        item(key = "feitas") {
            GrupoDeLinhas(feitas) { tarefa ->
                Linha(
                    tarefa.titulo(),
                    riscado = true,
                    aoTocar = { navegador.ir("tarefa/${tarefa.id()}") },
                    inicio = {
                        CirculoDeConcluir(true, tarefa.titulo()) {
                            ambiente.listas.reabrirTarefa(tarefa.id())
                        }
                    },
                )
            }
        }
    }
}

private fun grupo(dia: LocalDate?): String {
    val hoje = LocalDate.now()
    return when {
        dia == null -> "Sem dia"
        dia < hoje -> "De antes"
        dia == hoje -> "Hoje"
        dia <= hoje.plusDays(7) -> "Próximos dias"
        else -> "Mais tarde"
    }
}

private fun LazyListScope.rotinas(listas: Listas, navegador: Navegador) {
    val hoje = LocalDate.now()
    if (listas.rotinas.isEmpty())
        item(key = "sem-rotinas") {
            Vazio(
                "Nenhuma rotina ainda",
                "Uma sequência curta que se repete, como sair de casa sem esquecer nada.",
                "Criar rotina",
            ) {
                navegador.ir("rotina-form")
            }
        }
    else
        item(key = "rotinas") {
            GrupoDeLinhas(listas.rotinas) { rotina ->
                Linha(
                    rotina.titulo(),
                    detalhe =
                        listOfNotNull(
                                if (rotina.pausada()) "Em pausa" else rotina.plano().recorrencia().texto(),
                                rotina.horario(hoje).map { it.texto() }.orElse(null),
                                rotina.plano().etapas().size.takeIf { it > 0 }?.let {
                                    if (it == 1) "1 etapa" else "$it etapas"
                                },
                            )
                            .joinToString(", "),
                    aoTocar = { navegador.ir("rotina/${rotina.id()}/$hoje") },
                    inicio = { Selo(Icons.Rounded.Repeat, cores.rotina) },
                    fim = { Seta() },
                )
            }
        }
}

private fun LazyListScope.alarmes(listas: Listas, ambiente: Ambiente, navegador: Navegador) {
    if (listas.alarmes.isEmpty())
        item(key = "sem-alarmes") {
            Vazio("Nenhum alarme", "Toca na tela inteira, mesmo com o celular bloqueado.", "Criar alarme") {
                navegador.ir("alarme-form")
            }
        }
    else
        item(key = "alarmes") {
            GrupoDeLinhas(listas.alarmes) { LinhaDeAlarme(it, ambiente, navegador) }
        }
}

@Composable
private fun LinhaDeAlarme(alarme: Alarme, ambiente: Ambiente, navegador: Navegador) {
    Linha(
        alarme.titulo().texto(),
        detalhe = alarme.recorrencia().texto(),
        aoTocar = { navegador.ir("alarme-form/${alarme.id()}") },
        inicio = {
            Text(
                alarme.hora().texto(),
                style = MaterialTheme.typography.headlineSmall,
                color =
                    if (alarme.ligado()) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        fim = {
            Switch(alarme.ligado(), { ambiente.listas.ligarAlarme(alarme.id(), it) })
        },
    )
}

private fun LazyListScope.compras(listas: Listas, ambiente: Ambiente) {
    item(key = "nova-compra") { NovaCompra(ambiente) }
    if (listas.compras.isNotEmpty()) {
        item(key = "compras") {
            GrupoDeLinhas(listas.compras) { item ->
                Linha(
                    item.nome().texto(),
                    riscado = item.noCarrinho(),
                    aoTocar = { ambiente.listas.alternarCompra(item.id()) },
                    inicio = {
                        CirculoDeConcluir(item.noCarrinho(), item.nome().texto()) {
                            ambiente.listas.alternarCompra(item.id())
                        }
                    },
                )
            }
        }
        if (listas.compras.any { it.noCarrinho() })
            item(key = "tirar") {
                BotaoDeTexto("Tirar os que já peguei") { ambiente.listas.tirarComprados() }
            }
    }
    if (listas.desejos.isNotEmpty()) {
        item(key = "titulo-desejos") { Secao("Esperando para decidir") }
        listas.desejos.forEach { desejo ->
            item(key = "desejo-${desejo.id()}") { CartaoDeDesejo(desejo, ambiente) }
        }
    }
}

@Composable
private fun NovaCompra(ambiente: Ambiente) {
    var nome by rememberSaveable { mutableStateOf("") }
    fun incluir() {
        if (nome.isNotBlank()) ambiente.listas.incluirCompra(nome)
        nome = ""
    }
    CampoDeTexto(
        nome,
        "Adicionar à lista",
        aoTerminar = ::incluir,
        fim = { IconButton(::incluir) { Icon(Icons.Rounded.Add, "Incluir na lista") } },
    ) {
        nome = it
    }
}

@Composable
private fun CartaoDeDesejo(desejo: Desejo, ambiente: Ambiente) {
    val pronto = desejo.prontoParaRever(LocalDateTime.now())
    Cartao {
        Text(desejo.nome().texto(), style = MaterialTheme.typography.titleMedium)
        Apoio(
            listOfNotNull(
                    desejo.preco().takeIf { it.positivo() }?.texto(),
                    if (pronto) "Já dá para decidir"
                    else "Rever ${desejo.reverEm().toLocalDate().curto().lowercase()} às ${desejo.reverEm().hora()}",
                )
                .joinToString(", ")
        )
        if (pronto) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BotaoSuave("Não quero mais", Modifier.weight(1f)) {
                    ambiente.listas.desistirDoDesejo(desejo.id())
                }
                BotaoSuave("Comprei", Modifier.weight(1f)) {
                    ambiente.listas.comprarDesejo(desejo.id())
                }
            }
            BotaoDeTexto("Esperar mais 2 dias") { ambiente.listas.adiarDesejo(desejo.id(), 48) }
        } else BotaoDeTexto("Desistir agora") { ambiente.listas.desistirDoDesejo(desejo.id()) }
    }
}

@Composable
fun AlarmeForm(ambiente: Ambiente, navegador: Navegador, id: String?) {
    if (id == null) {
        CamposDoAlarme(ambiente, navegador, null)
        return
    }
    LaunchedEffect(id) { ambiente.listas.abrirAlarme(Id.de(id)) }
    val alarme = ambiente.listas.alarme().observar() ?: return
    CamposDoAlarme(ambiente, navegador, alarme)
}

@Composable
private fun CamposDoAlarme(ambiente: Ambiente, navegador: Navegador, alarme: Alarme?) {
    var titulo by rememberSaveable { mutableStateOf(alarme?.titulo()?.texto() ?: "Alarme") }
    var hora by rememberSaveable { mutableStateOf(alarme?.hora() ?: LocalTime.of(7, 0)) }
    var repeticao by rememberSaveable {
        mutableStateOf((alarme?.recorrencia() ?: Recorrencia.nenhuma()).codigo())
    }
    val pedirNotificacao = pedidoDeNotificacao()
    Formulario(
        if (alarme == null) "Novo alarme" else "Editar alarme",
        navegador::voltar,
        {
            pedirNotificacao()
            ambiente.listas.salvarAlarme(
                alarme?.id(),
                titulo,
                hora,
                Recorrencia.de(repeticao),
                navegador::voltar,
            )
        },
        podeSalvar = titulo.isNotBlank(),
    ) {
        EscolhaDeHora("Toca às", hora, sugestao = hora) { if (it != null) hora = it }
        EscolhaDeRepeticao(repeticao, LocalDate.now()) { repeticao = it }
        CampoDeTexto(titulo, "Nome") { titulo = it }
        if (alarme != null)
            Excluir("Excluir alarme", "Ele não vai mais tocar.") {
                ambiente.listas.excluirAlarme(alarme.id(), navegador::voltar)
            }
    }
}

/** Comprar tem dois caminhos: anotar na lista ou guardar para pensar. */
@Composable
fun CompraForm(ambiente: Ambiente, navegador: Navegador) {
    var pensar by rememberSaveable { mutableStateOf(false) }
    var nome by rememberSaveable { mutableStateOf("") }
    var preco by rememberSaveable { mutableLongStateOf(0) }
    var horas by rememberSaveable { mutableStateOf(48) }
    Formulario(
        "Nova compra",
        navegador::voltar,
        {
            if (pensar)
                ambiente.listas.guardarDesejo(nome, Dinheiro.centavos(preco), horas, navegador::voltar)
            else {
                ambiente.listas.incluirCompra(nome)
                navegador.voltar()
            }
        },
        podeSalvar = nome.isNotBlank(),
    ) {
        Segmentos(listOf(false to "Lista de compras", true to "Quero pensar antes"), pensar) {
            pensar = it
        }
        CampoDeTexto(nome, "O que é?", ditado = true) { nome = it }
        if (pensar) {
            EscolhaDeValor("Preço", preco) { preco = it }
            Text("Decidir em", style = MaterialTheme.typography.titleSmall)
            Opcoes(EsperasPossiveis, horas) { horas = it }
        }
    }
}

val EsperasPossiveis = listOf(24 to "1 dia", 48 to "2 dias", 72 to "3 dias", 168 to "1 semana")

@Composable
fun EscolhaDeValor(
    rotulo: String,
    centavos: Long,
    vazio: String = "Não sei",
    aoEscolher: (Long) -> Unit,
) {
    var aberto by remember { mutableStateOf(false) }
    LinhaDeEscolha(
        Icons.Rounded.Payments,
        rotulo,
        if (centavos == 0L) vazio else Dinheiro.centavos(centavos).texto(),
        aoLimpar = if (centavos > 0) ({ aoEscolher(0) }) else null,
    ) {
        aberto = true
    }
    if (aberto)
        DialogoDeValor(rotulo, { aberto = false }) {
            aoEscolher(it)
            aberto = false
        }
}
