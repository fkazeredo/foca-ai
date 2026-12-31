package com.fksoftwares.focaai.adapter.ui

import android.Manifest
import android.content.*
import android.os.*
import android.provider.Settings
import android.speech.*
import android.speech.tts.TextToSpeech
import androidx.activity.*
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*
import com.fksoftwares.focaai.adapter.out.*
import com.fksoftwares.focaai.application.*
import com.fksoftwares.focaai.domain.*
import java.time.*
import java.util.*
import kotlinx.coroutines.*

fun dica(i: Int) = Dicas.todas()[i % 120]

@Composable
fun Tela.Tour() {
    var i by remember { mutableIntStateOf(0) }
    val passos =
        listOf(
            "Hoje" to
                "Veja uma ação de cada vez. Use Adicionar para guardar uma tarefa só com o título.",
            "Agenda" to
                "Escolha uma data e defina um horário. Preparo e trajeto podem ter avisos próprios.",
            "Listas" to
                "Em Mais, abra Listas para montar rotinas, agrupar compras ou dividir uma tarefa.",
            "Foco" to "Inicie um bloco. Durante a sessão, anote ideias sem perder a contagem.",
            "Modo Rua" to
                "Reserve o dinheiro da volta e escolha quando receber lembretes discretos.",
            "Um minuto" to "Faça uma pausa antes de decidir. Você pode pular as perguntas.",
            "Mais" to
                "Consulte seu panorama ou abra Ajustes para personalizar os avisos e rever este tour.",
        )
    Nota("Passo " + (i + 1) + " de " + passos.size)
    Caixa {
        Titulo(passos[i].first)
        Text(passos[i].second)
    }
    Acao(if (i == passos.lastIndex) "Começar" else "Continuar") {
        if (i == passos.lastIndex) fechar() else i++
    }
    Row {
        if (i > 0) Link("Voltar") { i-- }
        Link("Pular") { fechar() }
    }
}

@Composable
fun Tela.Ajuda() {
    var guia by remember { mutableIntStateOf(-1) }
    val opcoes =
        listOf(
            "Não consigo começar",
            "Tudo ao mesmo tempo",
            "Perdi o foco",
            "Quero decidir com calma",
            "Fiquei dias fora",
            "Não consigo parar",
            "Preciso descansar",
            "Preparar a noite",
            "Retomar uma tarefa",
        )
    val destinos =
        listOf(
            "Listas",
            "Meu dia mudou",
            "Foco",
            "Um minuto",
            "Meu dia mudou",
            "Foco",
            "Foco",
            "Alarmes",
            "Listas",
        )
    val base = listOf(0, 15, 30, 45, 65, 80, 90, 100, 110)
    var passo by remember { mutableIntStateOf(0) }
    val ctx = LocalContext.current
    var voz by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(Unit) {
        val t = TextToSpeech(ctx) { if (it == TextToSpeech.SUCCESS) voz?.language = pt }
        voz = t
        onDispose { t.shutdown() }
    }
    if (guia == -1)
        opcoes.forEachIndexed { i, s ->
            Linha(s) {
                guia = i
                passo = 0
            }
        }
    else {
        val frase = dica(base[guia] + passo)
        Caixa {
            Nota(opcoes[guia])
            Titulo(frase)
            Acao("Abrir " + destinos[guia]) { ir(destinos[guia]) }
        }
        Link("Ouvir orientação") {
            val v = voz
            val local =
                v?.voices?.firstOrNull {
                    it.locale.language == "pt" && !it.isNetworkConnectionRequired
                }
            if (local != null) {
                v.voice = local
                v.speak(frase, TextToSpeech.QUEUE_FLUSH, null, "guia")
            } else aviso(app, "Voz local indisponível")
        }
        Link("Outra sugestão") {
            passo = (passo + 1) % (base.getOrElse(guia + 1) { 120 } - base[guia])
        }
        Link("Voltar às opções") { guia = -1 }
    }
}

@Composable
fun Tela.Ajustes() {
    versao
    val ctx = LocalContext.current
    val calendario =
        rememberLauncherForActivityResult(RequestPermission()) {
            pref("externo", if (it) "1" else "0")
        }
    val notificacoes = rememberLauncherForActivityResult(RequestPermission()) { versao++ }
    Opcoes(listOf("Sistema", "Claro", "Escuro"), c.opcao("tema", "Sistema")) { pref("tema", it) }
    Chave("Modo essencial", c.opcao("essencial", "0") == "1") {
        pref("essencial", if (it) "1" else "0")
    }
    Chave("Dica na tela Hoje", c.opcao("frase", "1") == "1") { pref("frase", if (it) "1" else "0") }
    Chave("Horários da agenda do aparelho", c.opcao("externo", "0") == "1") {
        if (it) calendario.launch(Manifest.permission.READ_CALENDAR) else pref("externo", "0")
    }
    Chave("Ocultar títulos nos avisos", c.opcao("privado", "1") == "1") {
        pref("privado", if (it) "1" else "0")
    }
    Chave("Dicas às 9h, 14h e 19h", c.opcao("dicas", "0") == "1") {
        pref("dicas", if (it) "1" else "0")
        if (it && Build.VERSION.SDK_INT >= 33)
            notificacoes.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    Nota(
        if (Alarmes.exato(app)) "Horários exatos permitidos"
        else "Horários aproximados. O sistema pode atrasar avisos."
    )
    if (Build.VERSION.SDK_INT >= 31 && !Alarmes.exato(app))
        Link("Permitir horários exatos") {
            tentar {
                ctx.startActivity(
                    Intent(
                        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        android.net.Uri.parse("package:" + app.packageName),
                    )
                )
            }
        }
    Link("Som e permissões") {
        ctx.startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, app.packageName)
        )
    }
    Link("Testar aviso") {
        Alarmes.executar(
            app,
            c,
            Intent("teste").putExtra("id", "teste").putExtra("texto", "Teste de lembrete"),
        )
    }
    Linha("Backup", "Cópia protegida por senha") { ir("Backup") }
    Link("Refazer tour") { ir("Tour") }
}
