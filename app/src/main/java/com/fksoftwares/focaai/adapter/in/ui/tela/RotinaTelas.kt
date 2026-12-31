package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.domain.rotina.Gatilho
import com.fksoftwares.focaai.domain.rotina.PlanoDeRotina
import com.fksoftwares.focaai.domain.rotina.Rotina
import com.fksoftwares.focaai.domain.shared.Id
import com.fksoftwares.focaai.domain.shared.ModoDeAviso
import com.fksoftwares.focaai.domain.shared.Recorrencia
import com.fksoftwares.focaai.domain.shared.Titulo
import java.time.LocalDate
import java.time.LocalTime

private enum class Comeco {
    LIVRE,
    HORA,
    DEPOIS,
}

private val Modelos =
    listOf(
        "Sair de casa" to listOf("Chaves", "Carteira", "Celular"),
        "Arrumar a mesa" to listOf("Retirar copos", "Guardar papéis", "Limpar a superfície"),
        "Ensaio ou show" to
            listOf("Instrumento", "Cabos", "Fonte", "Palhetas", "Correia", "Documentos"),
        "Preparar a noite" to
            listOf("Ver o primeiro horário de amanhã", "Separar a roupa", "Conferir o alarme"),
    )

@Composable
fun RotinaForm(ambiente: Ambiente, navegador: Navegador, id: String?) {
    LaunchedEffect(id) {
        ambiente.rotina.listarOutras()
        if (id != null) ambiente.rotina.abrir(Id.de(id))
    }
    if (id == null) {
        CamposDaRotina(ambiente, navegador, null)
        return
    }
    val rotina = ambiente.rotina.rotina().observar() ?: return
    CamposDaRotina(ambiente, navegador, rotina)
}

@Composable
private fun CamposDaRotina(ambiente: Ambiente, navegador: Navegador, rotina: Rotina?) {
    val plano = rotina?.plano()
    var titulo by rememberSaveable { mutableStateOf(rotina?.titulo().orEmpty()) }
    var repeticao by rememberSaveable {
        mutableStateOf(plano?.recorrencia()?.codigo() ?: Recorrencia.diaria().codigo())
    }
    var comeco by rememberSaveable {
        mutableStateOf(
            when {
                plano?.gatilho()?.origem()?.isPresent == true -> Comeco.DEPOIS
                plano?.gatilho()?.hora()?.isPresent == true -> Comeco.HORA
                else -> Comeco.LIVRE
            }
        )
    }
    var hora by rememberSaveable { mutableStateOf(plano?.gatilho()?.hora()?.orElse(null)) }
    var origem by rememberSaveable {
        mutableStateOf(plano?.gatilho()?.origem()?.map { it.valor() }?.orElse(null))
    }
    var depois by rememberSaveable { mutableIntStateOf(plano?.gatilho()?.minutosDepois() ?: 30) }
    var minutos by rememberSaveable { mutableIntStateOf(plano?.minutosEstimados() ?: 0) }
    var aviso by rememberSaveable { mutableStateOf(plano?.aviso() ?: ModoDeAviso.NOTIFICACAO) }
    val etapas = lembrarLista(plano?.etapas().orEmpty())
    val outras = ambiente.rotina.outras().observar().orEmpty().filter { it.id() != rotina?.id() }
    val pedirNotificacao = pedidoDeNotificacao()

    Formulario(
        if (rotina == null) "Nova rotina" else "Editar rotina",
        navegador::voltar,
        {
            val gatilho =
                when (comeco) {
                    Comeco.HORA -> Gatilho.`as`(hora ?: LocalTime.of(8, 0))
                    Comeco.DEPOIS -> Gatilho.apos(Id.de(origem ?: outras.first().id().valor()), depois)
                    Comeco.LIVRE -> Gatilho.livre()
                }
            val novo =
                PlanoDeRotina(
                    Titulo(titulo),
                    plano?.inicio() ?: LocalDate.now(),
                    Recorrencia.de(repeticao),
                    gatilho,
                    minutos,
                    etapas.toList(),
                    if (comeco == Comeco.LIVRE) ModoDeAviso.SILENCIO else aviso,
                )
            if (novo.aviso().avisa()) pedirNotificacao()
            ambiente.rotina.salvar(rotina?.id(), novo, navegador::voltar)
        },
        podeSalvar = titulo.isNotBlank(),
    ) {
        CampoDeTexto(titulo, "Nome da rotina", ditado = true) { titulo = it }
        if (rotina == null && etapas.isEmpty() && titulo.isBlank()) {
            Apoio("Ou comece por um modelo:")
            Opcoes(Modelos.map { it to it.first }, null) { (nome, passos) ->
                titulo = nome
                etapas.addAll(passos)
            }
        }
        Text("Etapas", style = MaterialTheme.typography.titleSmall)
        EditorDeEtapas(etapas)
        EscolhaDeRepeticao(repeticao, LocalDate.now(), podeNaoRepetir = false) { repeticao = it }
        Text("Quando começa?", style = MaterialTheme.typography.titleSmall)
        Segmentos(
            listOfNotNull(
                Comeco.LIVRE to "Quando der",
                Comeco.HORA to "Na hora",
                if (outras.isEmpty()) null else Comeco.DEPOIS to "Depois de",
            ),
            comeco,
        ) {
            comeco = it
        }
        if (comeco == Comeco.HORA)
            EscolhaDeHora("Hora", hora ?: LocalTime.of(8, 0)) { hora = it }
        if (comeco == Comeco.DEPOIS && outras.isNotEmpty()) {
            Opcoes(
                outras.map { it.id().valor() to it.titulo() },
                origem ?: outras.first().id().valor(),
            ) {
                origem = it
            }
            EscolhaDeDuracao(
                "Quanto tempo depois?",
                depois,
                listOf(5, 10, 15, 30, 45, 60),
                vazio = "Logo em seguida",
            ) {
                depois = it
            }
        }
        if (comeco != Comeco.LIVRE) EscolhaDeAviso(aviso) { aviso = it }
        EscolhaDeDuracao("Quanto tempo leva?", minutos, DuracoesComuns) { minutos = it }
    }
}

@Composable
fun RotinaTela(ambiente: Ambiente, navegador: Navegador, id: String, dia: LocalDate) {
    LaunchedEffect(id) { ambiente.rotina.abrir(Id.de(id)) }
    val rotina = ambiente.rotina.rotina().observar()
    PaginaInterna(
        "Rotina",
        navegador::voltar,
        acoes = {
            if (rotina != null)
                IconButton({ navegador.ir("rotina-form/$id") }) {
                    Icon(Icons.Rounded.Edit, "Editar rotina")
                }
        },
    ) {
        if (rotina == null) return@PaginaInterna
        val pendente = rotina.pendente(dia)
        val feita = rotina.acontece(dia) && !pendente
        Text(rotina.titulo(), style = MaterialTheme.typography.headlineMedium)
        Apoio(
            listOfNotNull(
                    rotina.plano().recorrencia().texto(),
                    rotina.horario(dia).map { it.texto() }.orElse(null),
                    if (rotina.pausada()) "Em pausa" else null,
                )
                .joinToString(", ")
        )
        if (rotina.pista(dia).isNotEmpty())
            Destaque {
                Text("Você parou aqui", style = MaterialTheme.typography.labelMedium)
                Text(rotina.pista(dia), style = MaterialTheme.typography.titleMedium)
            }
        val etapas = rotina.etapas(dia).todas()
        if (etapas.isNotEmpty()) {
            Secao(dia.curto())
            GrupoDeLinhas(etapas.withIndex().toList()) { (indice, etapa) ->
                Linha(
                    etapa.texto(),
                    riscado = etapa.feita() || feita,
                    inicio = {
                        if (pendente)
                            CirculoDeConcluir(etapa.feita(), etapa.texto()) {
                                ambiente.rotina.alternarEtapa(rotina.id(), dia, indice)
                            }
                    },
                )
            }
        }
        if (pendente) {
            BotaoPrincipal("Concluir por hoje", Modifier.fillMaxWidth()) {
                ambiente.rotina.concluir(rotina.id(), dia, navegador::voltar)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BotaoSuave("Fazer com foco", Modifier.weight(1f), Icons.Rounded.PlayArrow) {
                    navegador.aba("foco/rotina/$id/$dia")
                }
                BotaoSuave("Pular hoje", Modifier.weight(1f)) {
                    ambiente.rotina.pular(rotina.id(), dia, navegador::voltar)
                }
            }
        }
        if (feita)
            BotaoSuave("Reabrir", Modifier.fillMaxWidth()) {
                ambiente.rotina.reabrir(rotina.id(), dia)
            }
        Interruptor(
            "Rotina em pausa",
            "Não aparece nem avisa até você voltar",
            rotina.pausada(),
        ) {
            ambiente.rotina.pausar(rotina.id(), it)
        }
        Excluir("Excluir rotina", "O que você já fez continua no histórico.") {
            ambiente.rotina.excluir(rotina.id(), navegador::voltar)
        }
    }
}
