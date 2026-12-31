package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.domain.agenda.Compromisso
import com.fksoftwares.focaai.domain.agenda.PlanoDeCompromisso
import com.fksoftwares.focaai.domain.shared.Id
import com.fksoftwares.focaai.domain.shared.ModoDeAviso
import com.fksoftwares.focaai.domain.shared.Recorrencia
import com.fksoftwares.focaai.domain.shared.Titulo
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun CompromissoForm(ambiente: Ambiente, navegador: Navegador, id: String?, dia: LocalDate?) {
    if (id == null) {
        CamposDoCompromisso(ambiente, navegador, null, dia ?: LocalDate.now())
        return
    }
    LaunchedEffect(id) { ambiente.agenda.abrir(Id.de(id)) }
    val compromisso = ambiente.agenda.compromisso().observar() ?: return
    CamposDoCompromisso(ambiente, navegador, compromisso, dia ?: compromisso.plano().dia())
}

@Composable
private fun CamposDoCompromisso(
    ambiente: Ambiente,
    navegador: Navegador,
    compromisso: Compromisso?,
    diaAberto: LocalDate,
) {
    val plano = compromisso?.plano()
    var titulo by rememberSaveable { mutableStateOf(compromisso?.titulo().orEmpty()) }
    var dia by rememberSaveable { mutableStateOf(plano?.dia() ?: diaAberto) }
    var comeca by rememberSaveable { mutableStateOf(plano?.comeca() ?: proximaHoraCheia()) }
    var termina by rememberSaveable { mutableStateOf(plano?.termina() ?: comeca.plusHours(1)) }
    var repeticao by rememberSaveable {
        mutableStateOf(plano?.recorrencia()?.codigo() ?: Recorrencia.nenhuma().codigo())
    }
    var preparo by rememberSaveable { mutableIntStateOf(plano?.minutosDePreparo() ?: 0) }
    var trajeto by rememberSaveable { mutableIntStateOf(plano?.minutosDeTrajeto() ?: 0) }
    var antecedencia by rememberSaveable {
        mutableIntStateOf(plano?.minutosDeAntecedencia() ?: 15)
    }
    var aviso by rememberSaveable { mutableStateOf(plano?.aviso() ?: ModoDeAviso.NOTIFICACAO) }
    val pedirNotificacao = pedidoDeNotificacao()

    Formulario(
        if (compromisso == null) "Novo compromisso" else "Compromisso",
        navegador::voltar,
        {
            if (aviso.avisa()) pedirNotificacao()
            ambiente.agenda.salvar(
                compromisso?.id(),
                PlanoDeCompromisso(
                    Titulo(titulo),
                    dia,
                    comeca,
                    if (termina == comeca) comeca.plusHours(1) else termina,
                    Recorrencia.de(repeticao),
                    preparo,
                    trajeto,
                    antecedencia,
                    aviso,
                ),
                navegador::voltar,
            )
        },
        podeSalvar = titulo.isNotBlank(),
    ) {
        CampoDeTexto(titulo, "O que é?", ditado = true) { titulo = it }
        EscolhaDeDia(dia) { if (it != null) dia = it }
        EscolhaDeHora("Começa", comeca) {
            if (it != null) {
                val duracao = Duration.between(comeca, termina)
                comeca = it
                termina = it.plus(duracao)
            }
        }
        EscolhaDeHora("Termina", termina) { if (it != null) termina = it }
        EscolhaDeDuracao(
            "Trajeto",
            trajeto,
            listOf(10, 20, 30, 40, 60),
            Icons.Rounded.DirectionsCar,
            "Nenhum",
        ) {
            trajeto = it
        }
        EscolhaDeDuracao(
            "Preparo",
            preparo,
            listOf(10, 15, 30, 45, 60),
            Icons.Rounded.Checkroom,
            "Nenhum",
        ) {
            preparo = it
        }
        if (trajeto + preparo > 0)
            Apoio(
                "Comece a se preparar às " +
                    comeca.minusMinutes((trajeto + preparo).toLong()).texto() +
                    " e saia às " +
                    comeca.minusMinutes(trajeto.toLong()).texto() +
                    "."
            )
        EscolhaDeRepeticao(repeticao, dia) { repeticao = it }
        EscolhaDeAviso(aviso) { aviso = it }
        if (aviso.avisa())
            EscolhaDeDuracao(
                "Avisar antes",
                antecedencia,
                listOf(5, 10, 15, 30, 60),
                Icons.Rounded.NotificationsActive,
                "Na hora",
            ) {
                antecedencia = it
            }
        if (compromisso != null) {
            if (Recorrencia.de(repeticao).repete() && compromisso.ocorre(diaAberto))
                BotaoSuave("Cancelar só ${diaAberto.curto()}", Modifier.fillMaxWidth()) {
                    ambiente.agenda.cancelarEm(compromisso.id(), diaAberto, navegador::voltar)
                }
            Excluir("Excluir compromisso", "Ele sai de todos os dias da agenda.") {
                ambiente.agenda.excluir(compromisso.id(), navegador::voltar)
            }
        }
    }
}

/** Mantém o tipo saveável explícito para o compilador. */
private fun LocalTime.plus(duracao: Duration): LocalTime = plusMinutes(duracao.toMinutes())
