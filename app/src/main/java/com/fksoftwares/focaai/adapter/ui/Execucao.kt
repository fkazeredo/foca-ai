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
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.fksoftwares.focaai.adapter.out.*
import com.fksoftwares.focaai.application.*
import com.fksoftwares.focaai.domain.*
import java.time.*
import java.util.*
import kotlinx.coroutines.*

@Composable
fun relogio(): Long {
    var n by remember { mutableLongStateOf(agora()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(500)
            n = agora()
        }
    }
    return n
}

fun tempo(n: Long) = "%02d:%02d".format(n / 60, n % 60)

@Composable
fun Tela.Focar() {
    versao
    val f = c.foco()
    val d = LocalDate.now()
    val permitir = rememberLauncherForActivityResult(RequestPermission()) {}
    LaunchedEffect(f != null) {
        if (
            f != null &&
                f.duracao() > 0 &&
                Build.VERSION.SDK_INT >= 33 &&
                app.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        )
            permitir.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    if (f == null) {
        val item = a.buscar(p.vinculo)
        val nome = item?.titulo() ?: "Foco livre"
        Titulo(nome)
        var modo by texto(c.opcao("metodo", "Pomodoro"))
        var min by texto(c.opcao("bloco", "25"))
        var pausa by texto(c.opcao("pausa", "5"))
        Opcoes(listOf("Pomodoro", "Curto", "50/10", "Flowtime", "Livre", "Timer"), modo) {
            modo = it
            min =
                when (it) {
                    "Curto" -> "5"
                    "50/10" -> "50"
                    "Livre",
                    "Flowtime" -> "0"
                    else -> "25"
                }
            pausa = if (it == "50/10") "10" else "5"
        }
        if (modo != "Livre" && modo != "Flowtime") Campo("Minutos", min) { min = it }
        if (modo != "Flowtime") Campo("Pausa em minutos", pausa) { pausa = it }
        Nota(
            if (modo == "Flowtime")
                "Pare quando precisar. A pausa sugerida considera o tempo registrado."
            else "Você escolhe quando iniciar a pausa."
        )
        Acao("Começar") {
            tentar {
                require(min.toLong() in 0..1440 && pausa.toLong() in 1..120)
                c.configurar("metodo", modo)
                c.configurar("bloco", min)
                c.configurar("pausa", pausa)
                c.iniciar(
                    nome,
                    item?.id() ?: "",
                    p.data.toString(),
                    modo,
                    agora(),
                    min.toLong() * 60,
                )
                salvar()
            }
        }
        if (item != null)
            Link("Desvincular") {
                p.vinculo = ""
                versao++
            }
        return
    }
    val n = relogio()
    val medido = f.medir(n, SystemClock.elapsedRealtime())
    val fim = f.duracao() > 0 && medido >= f.duracao()
    val item = a.buscar(c.alvo())
    var capturar by flag()
    var nota by texto()
    var pista by texto(item?.pista(LocalDate.parse(c.dia())) ?: "")
    Caixa {
        Nota(c.modo())
        Titulo(c.titulo())
        item?.let { Text(it.proximo(LocalDate.parse(c.dia()))) }
        Text(
            tempo(if (f.duracao() == 0L) medido else f.duracao() - medido),
            fontSize = 52.sp,
            fontWeight = FontWeight.Bold,
        )
        if (fim) Text("Bloco encerrado. O tempo parou aqui.")
        else
            Acao(if (f.pausado()) "Retomar" else "Pausar") {
                c.alternar(n)
                salvar()
            }
    }
    if (capturar) {
        Campo("Para depois", nota) { nota = it }
        Voz { nota = it }
        Acao("Guardar e voltar") {
            if (nota.isNotBlank()) {
                a.adicionar(
                    Item(
                        nota,
                        "Ideia",
                        d.toString(),
                        "",
                        0,
                        Recorrencia.UNICA,
                        0,
                        0,
                        "C",
                        "",
                        false,
                    )
                )
                c.anotar("Distração", "", 0)
                salvar()
                nota = ""
                capturar = false
            }
        }
    } else Link("Anotar distração") { capturar = true }
    if (f.pausado() || fim) {
        if (item != null) {
            Campo("Bilhete de retomada", pista, true) { pista = it }
            Link("Salvar bilhete") {
                item.lembrar(LocalDate.parse(c.dia()), pista)
                salvar()
            }
            Nota("A pista ajudou?")
            Opcoes(listOf("Sim", "Em parte", "Não", "Pular"), "") {
                c.anotar("Retomada", it, 0)
                salvar()
                aviso(app, "Registrado")
            }
        }
    }
    if (c.modo() != "Intervalo") {
        val pausa =
            if (c.modo() == "Flowtime") maxOf(1, f.decorrido(n) / 300)
            else c.opcao("pausa", "5").toLong()
        Linha("Descansar por $pausa min", "Salvar o bloco atual") {
            item?.lembrar(LocalDate.parse(c.dia()), pista)
            p.vinculo = c.alvo()
            c.encerrar(n, true)
            c.iniciar("Descanso", "", "", "Intervalo", n, pausa * 60)
            salvar()
        }
    }
    Link("Encerrar e guardar") {
        item?.lembrar(LocalDate.parse(c.dia()), pista)
        c.encerrar(n, true)
        salvar()
    }
    Link("Descartar sessão") {
        c.encerrar(n, false)
        salvar()
    }
}

@Composable
fun Tela.Rua() {
    versao
    val s = a.saida()
    var limite by texto(c.opcao("limite", ""))
    var reserva by texto(c.opcao("reserva", ""))
    var hora by texto(c.opcao("volta", "01:00"))
    var plano by texto(c.opcao("plano", ""))
    var intervalo by texto(c.opcao("intervalo", "45"))
    val pedir = rememberLauncherForActivityResult(RequestPermission()) {}
    if (s == null) {
        Campo("Orçamento em reais", limite) { limite = it }
        Campo("Reserva da volta", reserva) { reserva = it }
        Campo("Voltar às (HH:mm)", hora) { hora = it }
        Campo("Meu combinado", plano, true) { plano = it }
        Nota("Avisos discretos em minutos")
        Opcoes(listOf("15", "30", "45", "60", "90"), intervalo) { intervalo = it }
        Acao("Ativar Modo Rua") {
            tentar {
                val h = LocalTime.parse(hora)
                var volta = LocalDate.now().atTime(h)
                if (!volta.isAfter(LocalDateTime.now())) volta = volta.plusDays(1)
                a.sair(
                    valor(limite),
                    valor(reserva),
                    volta.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                    plano,
                )
                mapOf(
                        "limite" to limite,
                        "reserva" to reserva,
                        "volta" to hora,
                        "plano" to plano,
                        "intervalo" to intervalo,
                    )
                    .forEach { (k, v) -> c.configurar(k, v) }
                salvar()
                if (Build.VERSION.SDK_INT >= 33)
                    pedir.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    } else {
        var gasto by texto()
        var recibo by texto(UUID.randomUUID().toString())
        Caixa {
            Nota("Disponível após reservar a volta")
            Titulo(if (s.limite() == 0L) "Sem limite" else dinheiro(s.livre()))
            Text("Gastos " + dinheiro(s.gastos()) + " · Reserva " + dinheiro(s.reserva()))
            Text("Volta às " + hora(a.volta()))
            if (a.plano().isNotBlank()) Text(a.plano())
        }
        val prox =
            (p.pendentes(LocalDate.now()) + p.pendentes(LocalDate.now().plusDays(1))).firstOrNull {
                it.hora().isNotBlank() &&
                    it.inicio(LocalDate.parse(it.data())).isAfter(LocalDateTime.now())
            }
        prox?.let { Nota("Próximo compromisso · " + it.hora() + "  " + it.titulo()) }
        Opcoes(listOf("10", "20", "30", "50"), gasto) { gasto = it }
        Campo("Outro valor em reais", gasto) { gasto = it }
        Acao("Registrar gasto") {
            tentar {
                a.gastar(recibo, valor(gasto))
                recibo = UUID.randomUUID().toString()
                val atual = a.saida()
                if (s.limite() > 0 && atual.livre() <= (s.limite() - s.reserva()) / 4)
                    aviso(app, "Confira seu planejamento")
                gasto = ""
                salvar()
            }
        }
        Link("Um minuto") { ir("Um minuto") }
        Link("Encerrar saída") {
            c.anotar(
                "Saída",
                "Planejado " + dinheiro(s.limite()) + " · volta " + hora(a.volta()),
                s.gastos(),
            )
            a.voltar()
            salvar()
            fechar()
        }
    }
}

@Composable
fun Tela.Pausa() {
    var caminho by texto()
    var etapa by remember { mutableIntStateOf(0) }
    var valor by texto()
    var nome by texto()
    var respostas by texto()
    var fim by remember { mutableLongStateOf(0) }
    val compra = caminho == "Comprar algo" || caminho == "Gastar mais"
    if (fim > 0) {
        val falta = maxOf(0, (fim - relogio()) / 1000)
        Caixa {
            Titulo(tempo(falta))
            Text(
                if (falta > 0)
                    "Observe a vontade sem precisar agir. Onde você a sente? Veja se a intensidade muda."
                else "O que você prefere fazer agora?"
            )
        }
        Link("Esperar mais 2 minutos") { fim = agora() + 120000 }
        Link("Voltar à decisão") { fim = 0 }
        Link("Encerrar") { fechar() }
        return
    }
    if (caminho == "") {
        Nota("Você pode decidir depois. O que está acontecendo?")
        listOf("Comprar algo", "Gastar mais", "Decidir por emoção", "Rever meu combinado").forEach {
            Linha(it) { caminho = it }
        }
        Acao("Só quero uma pausa") { fim = agora() + 90000 }
        return
    }
    val perguntas =
        if (compra)
            listOf(
                "Já estava nos seus planos?",
                "Já tem algo que resolve isso?",
                "Esperar até amanhã traz alguma consequência importante?",
                "Compraria sem a promoção?",
            )
        else
            listOf(
                "Você pode se afastar um instante?",
                "É preciso responder agora?",
                "Essa escolha combina com o que decidiu antes?",
            )
    if (etapa < perguntas.size) {
        Nota(
            if (compra) "Afaste-se do produto ou feche a loja por um instante."
            else "Pare, dê um passo para trás e observe o que sente."
        )
        Titulo(perguntas[etapa])
        if (a.plano().isNotBlank()) Nota(a.plano())
        listOf("Sim", "Não", "Não sei").forEach {
            Linha(it) {
                respostas +=
                    when (it) {
                        "Sim" -> "S"
                        "Não" -> "N"
                        else -> "?"
                    }
                etapa++
            }
        }
        Link("Pular perguntas") { etapa = perguntas.size }
    } else {
        Titulo(
            if (Reflexao(compra, respostas, 0).podeAguardar()) "Você disse que pode esperar."
            else "Qual escolha vai fazer sentido amanhã?"
        )
        if (compra) {
            Campo("O que deseja guardar?", nome) { nome = it }
            Campo("Preço opcional", valor) { valor = it }
            val custo = runCatching { valor(valor) }.getOrNull()
            a.saida()?.let {
                if (custo != null && it.limite() > 0)
                    Nota(
                        "Após a compra · " +
                            dinheiro(Reflexao(compra, respostas, custo).saldoApos(it))
                    )
            }
            Opcoes(listOf("24 h", "48 h", "72 h"), "") {
                if (custo != null) {
                    val dia = LocalDate.now().plusDays(it.take(2).toLong() / 24)
                    a.adicionar(
                        Item(
                            nome.ifBlank { "Reavaliar compra" },
                            "Desejo",
                            dia.toString(),
                            "12:00",
                            0,
                            Recorrencia.UNICA,
                            0,
                            0,
                            "C",
                            if (custo > 0) dinheiro(custo) else "",
                            true,
                        )
                    )
                    salvar()
                    fechar()
                }
            }
        }
        Acao("Esperar 5 minutos") { fim = agora() + 300000 }
        Link("Encerrar sem registrar") { fechar() }
    }
}
