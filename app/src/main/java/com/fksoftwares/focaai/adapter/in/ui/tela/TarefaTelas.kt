package com.fksoftwares.focaai.adapter.`in`.ui.tela

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.domain.foco.Alvo
import com.fksoftwares.focaai.domain.foco.MetodoDeFoco
import com.fksoftwares.focaai.domain.orientacao.BibliotecaDeDicas
import com.fksoftwares.focaai.domain.orientacao.Situacao
import com.fksoftwares.focaai.domain.shared.Id
import com.fksoftwares.focaai.domain.shared.ModoDeAviso
import com.fksoftwares.focaai.domain.shared.Prioridade
import com.fksoftwares.focaai.domain.shared.Titulo
import com.fksoftwares.focaai.domain.tarefa.PlanoDeTarefa
import com.fksoftwares.focaai.domain.tarefa.Tarefa
import java.time.LocalDate
import java.time.LocalTime

val DuracoesComuns = listOf(5, 15, 30, 45, 60, 90, 120)

/** @param tituloDoTour texto que o tour escreve sozinho; nulo no uso normal. */
@Composable
fun TarefaForm(
    ambiente: Ambiente,
    navegador: Navegador,
    id: String?,
    dia: LocalDate?,
    tituloDoTour: String? = null,
) {
    if (id == null) {
        CamposDaTarefa(ambiente, navegador, null, dia, tituloDoTour)
        return
    }
    LaunchedEffect(id) { ambiente.tarefa.abrir(Id.de(id)) }
    val tarefa = ambiente.tarefa.tarefa().observar() ?: return
    CamposDaTarefa(ambiente, navegador, tarefa, null, null)
}

@Composable
private fun CamposDaTarefa(
    ambiente: Ambiente,
    navegador: Navegador,
    tarefa: Tarefa?,
    diaInicial: LocalDate?,
    tituloDoTour: String?,
) {
    val plano = tarefa?.plano()
    var titulo by rememberSaveable { mutableStateOf(tarefa?.titulo().orEmpty()) }
    var dia by rememberSaveable {
        mutableStateOf(if (plano == null) diaInicial ?: LocalDate.now() else plano.dia().orElse(null))
    }
    var hora by rememberSaveable { mutableStateOf(plano?.hora()?.orElse(null)) }
    var minutos by rememberSaveable { mutableIntStateOf(plano?.minutosEstimados() ?: 0) }
    var prioridade by rememberSaveable { mutableStateOf(plano?.prioridade() ?: Prioridade.NORMAL) }
    var aviso by rememberSaveable { mutableStateOf(plano?.aviso() ?: ModoDeAviso.SILENCIO) }
    var completo by rememberSaveable { mutableStateOf(tarefa != null) }
    val etapas = lembrarLista(tarefa?.etapas()?.textos().orEmpty())
    val pedirNotificacao = pedidoDeNotificacao()
    LaunchedEffect(tituloDoTour) { if (tituloDoTour != null) titulo = tituloDoTour }

    Formulario(
        if (tarefa == null) "Nova tarefa" else "Editar tarefa",
        navegador::voltar,
        {
            val novo =
                PlanoDeTarefa(
                    Titulo(titulo),
                    dia,
                    if (dia == null) null else hora,
                    minutos,
                    prioridade,
                    etapas.toList(),
                    if (dia == null || hora == null) ModoDeAviso.SILENCIO else aviso,
                )
            if (novo.aviso().avisa()) pedirNotificacao()
            ambiente.tarefa.salvar(tarefa?.id(), novo, navegador::voltar)
        },
        podeSalvar = titulo.isNotBlank(),
    ) {
        CampoDeTexto(titulo, "O que precisa ser feito?", ditado = true) { titulo = it }
        EscolhaDeDia(dia, opcional = true) { dia = it }
        if (dia != null)
            EscolhaDeHora("Hora", hora, opcional = true) {
                hora = it
                if (it != null && aviso == ModoDeAviso.SILENCIO) aviso = ModoDeAviso.NOTIFICACAO
            }
        if (dia != null && hora != null) EscolhaDeAviso(aviso) { aviso = it }
        if (!completo) {
            BotaoDeTexto("Etapas, duração e prioridade") { completo = true }
            return@Formulario
        }
        EscolhaDeDuracao("Quanto tempo leva?", minutos, DuracoesComuns) { minutos = it }
        Text("Prioridade", style = MaterialTheme.typography.titleSmall)
        Segmentos(
            listOf(
                Prioridade.ESSENCIAL to "Essencial",
                Prioridade.NORMAL to "Normal",
                Prioridade.OPCIONAL to "Opcional",
            ),
            prioridade,
        ) {
            prioridade = it
        }
        Text("Etapas", style = MaterialTheme.typography.titleSmall)
        EditorDeEtapas(etapas)
    }
}

@Composable
fun TarefaTela(ambiente: Ambiente, navegador: Navegador, id: String) {
    LaunchedEffect(id) { ambiente.tarefa.abrir(Id.de(id)) }
    val tarefa = ambiente.tarefa.tarefa().observar()
    val pedirNotificacao = pedidoDeNotificacao()
    PaginaInterna(
        "Tarefa",
        navegador::voltar,
        acoes = {
            if (tarefa != null)
                IconButton({ navegador.ir("tarefa-form/$id") }) {
                    Icon(Icons.Rounded.Edit, "Editar tarefa")
                }
        },
    ) {
        if (tarefa == null) return@PaginaInterna
        val plano = tarefa.plano()
        Text(tarefa.titulo(), style = MaterialTheme.typography.headlineMedium)
        Apoio(
            listOfNotNull(
                    plano.dia().map { it.curto() }.orElse("Sem dia"),
                    plano.hora().map { it.texto() }.orElse(null),
                    plano.minutosEstimados().takeIf { it > 0 }?.let { duracao(it.toLong()) },
                )
                .joinToString(", ")
        )
        if (!tarefa.aberta()) {
            Cartao { Text("Concluída", style = MaterialTheme.typography.titleMedium) }
            BotaoSuave("Reabrir", Modifier.fillMaxWidth()) { ambiente.tarefa.reabrir(tarefa.id()) }
            return@PaginaInterna
        }
        if (tarefa.pista().isNotEmpty())
            Destaque {
                Text("Você parou aqui", style = MaterialTheme.typography.labelMedium)
                Text(tarefa.pista(), style = MaterialTheme.typography.titleMedium)
            }
        if (tarefa.etapas().todas().isNotEmpty())
            GrupoDeLinhas(tarefa.etapas().todas().withIndex().toList()) { (indice, etapa) ->
                Linha(
                    etapa.texto(),
                    riscado = etapa.feita(),
                    inicio = {
                        CirculoDeConcluir(etapa.feita(), etapa.texto()) {
                            ambiente.tarefa.alternarEtapa(tarefa.id(), indice)
                        }
                    },
                )
            }
        BotaoPrincipal("Começar", Modifier.fillMaxWidth(), Icons.Rounded.PlayArrow) {
            pedirNotificacao()
            navegador.aba("foco/tarefa/$id")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BotaoSuave("Concluir", Modifier.weight(1f)) {
                ambiente.tarefa.concluir(tarefa.id()) { navegador.aba("hoje") }
            }
            BotaoSuave("Estou travado", Modifier.weight(1f)) { navegador.ir("travado/$id") }
        }
        Interruptor(
            "Deixar em Agora",
            "Aparece no cartão azul da tela Hoje",
            tarefa.fixada(),
        ) {
            ambiente.tarefa.fixar(tarefa.id(), it)
        }
        Excluir("Excluir tarefa", "O que você já fez continua no histórico.") {
            ambiente.tarefa.excluir(tarefa.id(), navegador::voltar)
        }
    }
}

/** Ajuda que termina em uma ação: escolher um passo menor e começar por cinco minutos. */
@Composable
fun TravadoTela(ambiente: Ambiente, navegador: Navegador, id: String?) {
    var situacao by rememberSaveable { mutableStateOf(if (id == null) null else Situacao.COMECAR) }
    var passo by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(id) { if (id != null) ambiente.tarefa.abrir(Id.de(id)) }
    val tarefa = if (id == null) null else ambiente.tarefa.tarefa().observar()
    PaginaInterna("O que está difícil?", navegador::voltar) {
        val escolhida = situacao
        if (escolhida == null) {
            GrupoDeLinhas(Situacao.entries) {
                Linha(it.nome(), aoTocar = { situacao = it }, fim = { Seta() })
            }
            return@PaginaInterna
        }
        if (escolhida == Situacao.COMECAR && tarefa != null) {
            Text(tarefa.titulo(), style = MaterialTheme.typography.headlineSmall)
            Apoio("Escolha um movimento bem pequeno. Só ele, por cinco minutos.")
            CampoDeTexto(passo, "Qual é o primeiro movimento?", ditado = true) { passo = it }
            Opcoes(
                listOf("Abrir o arquivo", "Separar o material", "Ler o começo", "Escrever uma linha")
                    .map { it to it },
                passo,
            ) {
                passo = it
            }
            BotaoPrincipal(
                "Começar por 5 minutos",
                Modifier.fillMaxWidth(),
                Icons.Rounded.PlayArrow,
                ativo = passo.isNotBlank(),
            ) {
                ambiente.tarefa.comecarPor(tarefa.id(), passo) {
                    ambiente.foco.iniciar(
                        tarefa.titulo(),
                        Alvo.tarefa(tarefa.id()),
                        MetodoDeFoco.INICIO,
                    ) {
                        navegador.aba("foco")
                    }
                }
            }
        } else Orientacao(escolhida, navegador)
        BotaoDeTexto("É outra coisa") { situacao = null }
    }
}

@Composable
private fun Orientacao(situacao: Situacao, navegador: Navegador) {
    var indice by rememberSaveable(situacao) { mutableIntStateOf(0) }
    val dicas = BibliotecaDeDicas.sobre(situacao)
    val texto = dicas[indice % dicas.size].texto()
    val (acao, rota) =
        when (situacao) {
            Situacao.PRIORIDADES,
            Situacao.ROTINA -> "Reorganizar o dia" to "reorganizar"
            Situacao.IMPULSO -> "Fazer uma pausa" to "minuto"
            Situacao.NOITE -> "Criar um alarme" to "alarme-form"
            Situacao.COMECAR,
            Situacao.RETOMADA -> "Ver minhas tarefas" to "listas"
            else -> "Abrir o Foco" to "foco"
        }
    Destaque(Modifier.alvo("dica")) {
        Text(situacao.nome(), style = MaterialTheme.typography.labelMedium)
        Text(texto, style = MaterialTheme.typography.headlineSmall)
    }
    BotaoPrincipal(acao, Modifier.fillMaxWidth()) {
        if (rota == "foco" || rota == "listas") navegador.aba(rota) else navegador.trocar(rota)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BotaoSuave("Outra", Modifier.weight(1f), Icons.Rounded.Refresh) { indice++ }
        Ouvir(texto, Modifier.weight(1f))
    }
}

@Composable
private fun Ouvir(texto: String, modifier: Modifier) {
    val contexto = LocalContext.current
    var pronta by remember { mutableStateOf(false) }
    val voz =
        remember(contexto) { TextToSpeech(contexto) { pronta = it == TextToSpeech.SUCCESS } }
    DisposableEffect(voz) { onDispose { voz.shutdown() } }
    if (!pronta) return
    BotaoSuave("Ouvir", modifier, Icons.AutoMirrored.Rounded.VolumeUp) {
        voz.language = Portugues
        voz.speak(texto, TextToSpeech.QUEUE_FLUSH, null, "dica")
    }
}

@Composable
fun Excluir(texto: String, explicacao: String, aoConfirmar: () -> Unit) {
    var confirmando by remember { mutableStateOf(false) }
    BotaoDeTexto(texto, perigo = true) { confirmando = true }
    if (confirmando)
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmando = false },
            title = { Text("$texto?") },
            text = { Text(explicacao) },
            confirmButton = {
                BotaoDeTexto("Excluir", perigo = true) {
                    confirmando = false
                    aoConfirmar()
                }
            },
            dismissButton = { BotaoDeTexto("Manter") { confirmando = false } },
        )
}

/** Fixado aqui para as telas que mostram o alfinete sem abrir a tarefa. */
@Composable
fun Alfinete() =
    Icon(Icons.Rounded.PushPin, "Em Agora", tint = MaterialTheme.colorScheme.primary)
