package com.fksoftwares.focaai.adapter.ui

import android.Manifest
import android.content.*
import android.os.*
import android.speech.*
import androidx.activity.*
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*
import com.fksoftwares.focaai.adapter.out.*
import com.fksoftwares.focaai.application.*
import com.fksoftwares.focaai.domain.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.*
import kotlinx.coroutines.*

val tipos = listOf("Tarefa", "Rotina", "Evento", "Alarme", "Compra", "Ideia", "Desejo")

@Composable
fun Tela.Cartao(t: Item, d: LocalDate) {
    versao
    Linha(
        (if (t.pendente(d)) "" else "✓ ") + t.titulo(),
        listOf(t.hora(), t.tipo(), t.proximo(d)).filter { it.isNotBlank() }.joinToString("  ·  "),
    ) {
        abrir(t, d)
    }
}

@Composable
fun Tela.Hoje() {
    versao
    val d = LocalDate.now()
    val essencial = c.opcao("essencial", "0") == "1"
    Nota(dia(d))
    val lista =
        p.pendentes(d).filter { !essencial || it.prioridade() == "A" || it.hora().isNotEmpty() }
    val fixo = lista.firstOrNull { it.hora() != "" && it.inicio(d).isAfter(LocalDateTime.now()) }
    val item =
        lista.firstOrNull { it.id() == c.opcao("fixa", "") }
            ?: lista.firstOrNull { it.hora() == "" }
            ?: lista.firstOrNull()
    Caixa {
        if (c.foco() != null) {
            Nota(if (c.foco().pausado()) "Onde você parou" else "Em andamento")
            Titulo(c.titulo())
            a.buscar(c.alvo())?.let { Nota(it.proximo(LocalDate.parse(c.dia()))) }
            Acao("Abrir sessão") { ir("Foco") }
        } else if (item != null) {
            Nota("Agora")
            Titulo(item.titulo())
            if (item.proximo(d).isNotBlank()) Text(item.proximo(d))
            Acao("Começar por 5 min") {
                c.iniciar(item.titulo(), item.id(), d.toString(), "Início", agora(), 300)
                salvar()
                ir("Foco")
            }
            Row {
                Link("Detalhes") { abrir(item, d) }
                Link("Concluir") {
                    c.concluir(item.id(), d, LocalDateTime.now())
                    salvar()
                }
            }
        } else {
            Titulo(if (essencial) "Sem prioridades pendentes" else "O que você quer lembrar?")
            Nota("Você pode começar só pelo título.")
        }
    }
    if (fixo != null && fixo != item) Cartao(fixo, d)
    if (!essencial && c.opcao("frase", "1") == "1" && c.foco() == null)
        Linha(dica(d.dayOfYear + LocalTime.now().hour), "Ver orientação") { ir("Ajuda") }
    if (essencial) Link("Mostrar tudo") { pref("essencial", "0") }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Link("Adicionar") { novo() }
        Link(if (a.saida() == null) "Modo Rua" else "Rua ativa") { ir("Modo Rua") }
        Link("Ajuda") { ir("Ajuda") }
    }
    if (!essencial && lista.size > 1)
        Link("Ver meu dia · " + lista.size) {
            p.data = d
            ir("Agenda")
        }
}

@Composable
fun Voz(f: (String) -> Unit) {
    val ctx = LocalContext.current
    val launcher =
        rememberLauncherForActivityResult(StartActivityForResult()) { r ->
            r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let(f)
        }
    Link("Ditar") {
        try {
            launcher.launch(
                Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                    )
                    .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
            )
        } catch (e: ActivityNotFoundException) {
            aviso(ctx, "Ditado indisponível. Use o teclado.")
        }
    }
}

@Composable
fun Tela.Editor() {
    val itContext = LocalContext.current
    val t = p.atual
    var nome by texto(t?.titulo() ?: "")
    var tipo by texto(t?.tipo() ?: p.tipo)
    var data by texto(t?.data() ?: p.data.toString())
    var hora by texto(t?.hora() ?: "")
    var minutos by texto(t?.minutos()?.toString() ?: "")
    var prioridade by texto(t?.prioridade() ?: "B")
    var passos by texto(t?.etapas() ?: "")
    var preparo by texto(t?.preparo()?.toString() ?: "")
    var trajeto by texto(t?.trajeto()?.toString() ?: "")
    var repetir by texto(t?.regra()?.name ?: "UNICA")
    var alerta by flag(t?.aviso() ?: true)
    var mais by flag(t != null)
    val permissao =
        rememberLauncherForActivityResult(RequestPermission()) {
            if (!it) aviso(app, "Avisos desativados no sistema")
        }
    Campo("Título", nome) { nome = it }
    Row {
        Voz { nome = it }
        Link("Mais opções") { mais = !mais }
    }
    Opcoes(tipos, tipo) {
        tipo = it
        if (t == null) repetir = if (it == "Rotina") "DIARIA" else "UNICA"
    }
    if (tipo == "Rotina" || tipo == "Compra" || mais) {
        Campo("Uma etapa por linha", passos, true) { passos = it }
        if (passos.isBlank())
            Opcoes(listOf("Sair de casa", "Mesa", "Ensaio"), "") {
                passos =
                    when (it) {
                        "Mesa" -> "Retirar copos\nGuardar papéis\nLimpar superfície"
                        "Ensaio" -> "Instrumento\nCabos\nFonte\nAfinador"
                        else -> "Chaves\nCarteira\nCelular"
                    }
            }
    }
    Row(Modifier.horizontalScroll(rememberScrollState())) {
        Link(data) {
            val d = runCatching { LocalDate.parse(data) }.getOrDefault(LocalDate.now())
            android.app
                .DatePickerDialog(
                    itContext,
                    { _, y, m, b -> data = LocalDate.of(y, m + 1, b).toString() },
                    d.year,
                    d.monthValue - 1,
                    d.dayOfMonth,
                )
                .show()
        }
        Link(hora.ifEmpty { "Definir hora" }) {
            android.app
                .TimePickerDialog(
                    itContext,
                    { _, h, m ->
                        hora = LocalTime.of(h, m).format(DateTimeFormatter.ofPattern("HH:mm"))
                    },
                    LocalTime.now().hour,
                    0,
                    true,
                )
                .show()
        }
        if (hora != "") Link("Limpar") { hora = "" }
    }
    if (hora != "") Chave("Avisar no horário", alerta) { alerta = it }
    if (mais || tipo == "Rotina" || tipo == "Alarme" || tipo == "Evento") {
        Nota("Repetir")
        val rotulos = listOf("Uma vez", "Diária", "Dias úteis", "Semanal", "Mensal")
        Opcoes(rotulos, rotulos[Recorrencia.valueOf(repetir).ordinal]) {
            repetir = Recorrencia.values()[rotulos.indexOf(it)].name
        }
        Campo("Duração em minutos", minutos) { minutos = it }
        if (hora != "") {
            Campo("Preparo em minutos", preparo) { preparo = it }
            Campo("Trajeto em minutos", trajeto) { trajeto = it }
        }
        Nota("Prioridade · A é essencial")
        Opcoes(listOf("A", "B", "C"), prioridade) { prioridade = it }
    }
    if (t != null && t.regra() != Recorrencia.UNICA) Nota("A edição altera a série completa.")
    Acao("Salvar") {
        tentar {
            require(tipo != "Alarme" || hora != "")
            fun n(s: String) = s.ifBlank { "0" }.toInt().also { require(it in 0..1440) }
            val novo =
                Item(
                    nome,
                    tipo,
                    data,
                    hora,
                    n(minutos),
                    Recorrencia.valueOf(repetir),
                    n(preparo),
                    n(trajeto),
                    prioridade,
                    passos.trim(),
                    hora != "" && alerta,
                )
            if (novo.aviso() && Build.VERSION.SDK_INT >= 33)
                permissao.launch(Manifest.permission.POST_NOTIFICATIONS)
            p.salvar(novo)
            salvar()
        }
    }
}

@Composable
fun Tela.Detalhes() {
    versao
    val t = p.atual ?: return
    val d = p.data
    var excluir by flag()
    var pista by texto(t.pista(d))
    Titulo(t.titulo())
    Nota(dia(d) + "   " + t.hora() + "   ·   " + t.tipo())
    if (t.pendente(d)) {
        t.lista().forEachIndexed { i, s ->
            Chave(s, t.feita(d, i)) {
                t.alternarEtapa(d, i)
                salvar()
            }
        }
        if (c.foco() == null)
            Acao("Iniciar foco") {
                p.vinculo = t.id()
                ir("Foco")
            }
        var depois by flag()
        Link("Agendar após concluir") { depois = !depois }
        if (depois) {
            var nome by texto(c.opcao("apos" + t.id(), ""))
            var atraso by texto(c.opcao("espera" + t.id(), "30"))
            Campo("Próxima atividade", nome) { nome = it }
            Campo("Minutos depois", atraso) { atraso = it }
            Link("Salvar sequência") {
                tentar {
                    c.vincular(t.id(), nome, atraso.toInt())
                    salvar()
                    depois = false
                }
            }
        }
        Campo("Onde retomar", pista, true) { pista = it }
        Row {
            Link("Guardar pista") {
                t.lembrar(d, pista)
                salvar()
                fechar()
            }
            Link("Fixar") {
                pref("fixa", t.id())
                fechar()
            }
        }
    }
    if (t.ocorre(d))
        Linha(if (t.pendente(d)) "Concluir" else "Reabrir") {
            if (t.pendente(d)) c.concluir(t.id(), d, LocalDateTime.now()) else t.alternar(d)
            salvar()
            fechar()
        }
    Row {
        Link("Editar") { ir("Editar") }
        if (t.regra() != Recorrencia.UNICA)
            Link("Pular hoje") {
                t.pular(d)
                salvar()
                fechar()
            }
        Link("Excluir") { excluir = true }
    }
    if (excluir)
        Acao("Confirmar exclusão da série") {
            a.remover(t.id())
            salvar()
            fechar()
        }
}

@Composable
fun Tela.Calendario() {
    versao
    var d by remember { mutableStateOf(p.data) }
    var modo by texto("Dia")
    Opcoes(listOf("Dia", "Semana", "Mês"), modo) { modo = it }
    fun mudar(n: Long) {
        d =
            when (modo) {
                "Mês" -> d.plusMonths(n)
                "Semana" -> d.plusWeeks(n)
                else -> d.plusDays(n)
            }
        p.data = d
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Link("‹") { mudar(-1) }
        Link(dia(d)) {
            d = LocalDate.now()
            p.data = d
        }
        Link("›") { mudar(1) }
    }
    if (modo != "Dia") {
        val base = if (modo == "Mês") d.withDayOfMonth(1) else d
        val primeiro = base.minusDays((base.dayOfWeek.value - 1).toLong())
        Row {
            listOf("S", "T", "Q", "Q", "S", "S", "D").forEach {
                Text(it, Modifier.weight(1f).padding(start = 10.dp))
            }
        }
        repeat(if (modo == "Mês") 6 else 1) { r ->
            Row {
                repeat(7) { k ->
                    val x = primeiro.plusDays((7 * r + k).toLong())
                    val cor = MaterialTheme.colorScheme
                    Box(
                        Modifier.weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (d == x) cor.primary else cor.surface)
                            .clickable {
                                d = x
                                p.data = x
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            x.dayOfMonth.toString() + (if (a.dia(x).isEmpty()) "" else "·"),
                            color =
                                if (x == d) cor.onPrimary
                                else if (x.month == d.month) cor.onSurface else cor.outline,
                        )
                    }
                }
            }
        }
    }
    Acao("Adicionar neste dia") { novo("Evento", d) }
    val externos by
        produceState<List<String>>(emptyList(), d, c.opcao("externo", "0")) {
            value =
                if (c.opcao("externo", "0") == "1")
                    withContext(Dispatchers.IO) { Arquivos.agenda(app, d) }
                else emptyList()
        }
    externos.forEach { Nota(it) }
    val itens = a.dia(d)
    if (itens.isEmpty()) Nota("Sem itens no Foca Aí.")
    itens.zipWithNext().forEach { (x, y) ->
        if (y.hora() != "" && x.inicio(d).plusMinutes(x.minutos().toLong()) > y.limite(d))
            Nota("Sobreposição entre " + x.titulo() + " e " + y.titulo())
    }
    itens.forEach { Cartao(it, d) }
}

@Composable
fun Tela.Listas(s: String) {
    versao
    var busca by texto()
    var tipo by texto(if (s == "Alarmes") "Alarme" else "Todos")
    Acao("Adicionar") { novo(if (tipo == "Todos") "Tarefa" else tipo) }
    if (s != "Alarmes") {
        Campo("Buscar", busca) { busca = it }
        Opcoes(listOf("Todos") + tipos, tipo) { tipo = it }
    }
    a.todos()
        .filter { (tipo == "Todos" || tipo == it.tipo()) && it.titulo().contains(busca, true) }
        .forEach {
            val d = if (it.ocorre(LocalDate.now())) LocalDate.now() else LocalDate.parse(it.data())
            Cartao(it, d)
        }
}

@Composable
fun Tela.Replanejar() {
    versao
    val hoje = LocalDate.now()
    val m = a.livres(LocalDateTime.now())
    Nota(
        if (m < 0) "Sem outro horário fixo local hoje."
        else "Até o próximo horário local, com preparo e trajeto descontados, há $m min."
    )
    Nota("Confirme cada mudança. Horários e pausas reservadas ficam protegidos.")
    a.todos()
        .filter {
            it.regra() == Recorrencia.UNICA &&
                it.hora() == "" &&
                it.tipo() != "Evento" &&
                it.data() <= hoje.toString() &&
                it.pendente(LocalDate.parse(it.data()))
        }
        .forEach { t ->
            Caixa {
                Text(t.titulo())
                Nota(
                    when {
                        t.minutos() == 0 -> "Sem estimativa"
                        m >= 0 && t.minutos() > m -> "Não cabe agora"
                        else -> t.minutos().toString() + " min"
                    }
                )
                Row {
                    Link("Hoje") {
                        a.mover(t.id(), hoje)
                        salvar()
                    }
                    Link("Amanhã") {
                        a.mover(t.id(), hoje.plusDays(1))
                        salvar()
                    }
                    Link("Dividir") {
                        p.atual = t
                        ir("Editar")
                    }
                }
            }
        }
    Link("Ativar modo essencial") {
        pref("essencial", "1")
        fechar()
    }
}
