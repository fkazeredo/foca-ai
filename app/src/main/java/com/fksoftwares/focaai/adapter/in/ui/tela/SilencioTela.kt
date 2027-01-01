package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.domain.aviso.Aviso
import com.fksoftwares.focaai.domain.preferencia.Silencio
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** Os tempos prontos, em minutos. Qualquer outro se escolhe pela hora de terminar. */
private val PRONTOS = listOf(30, 60, 120, 240)
private const val ATE_TAL_HORA = -1
private const val ATE_DESLIGAR = -2

/** O sino no alto de Hoje. Riscado e colorido, diz que está tudo calado. */
@Composable
fun Sino(ligado: Boolean, navegador: Navegador) =
    IconButton({ navegador.ir("silencio") }, Modifier.alvo("silencio")) {
        Icon(
            if (ligado) Icons.Rounded.NotificationsOff else Icons.Rounded.Notifications,
            t(R.string.nao_perturbe),
            tint =
                if (ligado) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onBackground,
        )
    }

/** "Não perturbe até 15:00", ou só o nome quando não há hora para terminar. */
@Composable
fun Silencio.resumo(): String {
    val fim = ate().orElse(null) ?: return t(R.string.nao_perturbe_ligado)
    return if (fim.toLocalDate() == LocalDate.now()) t(R.string.nao_perturbe_ate_x, fim.hora())
    else t(R.string.nao_perturbe_ate_x_x, fim.toLocalDate().curto().noMeioDaFrase(), fim.hora())
}

/** Escolhe por quanto tempo e mostra, antes de ligar, o que vai chegar calado. */
@Composable
fun SilencioTela(ambiente: Ambiente, navegador: Navegador) {
    var escolha by rememberSaveable { mutableStateOf(60) }
    var hora by rememberSaveable { mutableStateOf<String?>(null) }
    var escolhendo by remember { mutableStateOf(false) }
    LifecycleResumeEffect(ambiente) {
        ambiente.silencio.carregar()
        onPauseOrDispose {}
    }
    LaunchedEffect(escolha, hora) { ambiente.silencio.prever(fim(escolha, hora)) }
    val atual = ambiente.silencio.atual().observar()?.orElse(null)
    val calados = ambiente.silencio.calados().observar()
    PaginaInterna(
        t(R.string.nao_perturbe),
        navegador::voltar,
        rodape = {
            BotaoPrincipal(
                if (atual == null) t(R.string.ligar) else t(R.string.mudar),
                Modifier.fillMaxWidth(),
            ) {
                ambiente.silencio.ligar(fim(escolha, hora), navegador::voltar)
            }
        },
    ) {
        Apoio(t(R.string.nenhum_som_e_nenhuma_vibracao_deste))
        if (atual != null)
            Destaque {
                Text(atual.resumo(), style = MaterialTheme.typography.titleMedium)
                BotaoSuave(t(R.string.desligar), Modifier.fillMaxWidth()) {
                    ambiente.silencio.desligar(navegador::voltar)
                }
            }
        ListaDeOpcoes(opcoes(hora), escolha) {
            if (it == ATE_TAL_HORA) escolhendo = true else escolha = it
        }
        if (calados != null) OQueFicaCalado(calados)
        Apoio(
            if (escolha == ATE_DESLIGAR)
                t(R.string.fica_ligado_ate_voce_desligar_acordar)
            else t(R.string.no_fim_o_app_diz_o)
        )
    }
    if (escolhendo)
        DialogoDeHora(
            t(R.string.ate_que_horas),
            hora?.let(LocalTime::parse) ?: proximaHoraCheia(),
            { escolhendo = false },
        ) {
            hora = it.toString()
            escolha = ATE_TAL_HORA
            escolhendo = false
        }
}

@Composable
private fun opcoes(hora: String?): List<Opcao<Int>> =
    PRONTOS.map { Opcao(it, duracao(it.toLong())) } +
        listOf(
            Opcao(
                ATE_TAL_HORA,
                t(R.string.ate_outra_hora),
                hora?.let { ate(LocalTime.parse(it)) }?.let { horaDoAviso(it, LocalDate.now(), true) },
            ),
            Opcao(ATE_DESLIGAR, t(R.string.ate_eu_desligar)),
        )

@Composable
private fun OQueFicaCalado(avisos: List<Aviso>) {
    Secao(t(R.string.vao_chegar_em_silencio))
    if (avisos.isEmpty()) Apoio(t(R.string.nenhum_alarme_marcado_para_esse_tempo))
    else
        GrupoDeLinhas(avisos) {
            Linha(it.titulo(), detalhe = horaDoAviso(it.quando(), LocalDate.now(), true))
        }
}

/** Nulo quando só termina ao desligar. */
private fun fim(escolha: Int, hora: String?): LocalDateTime? =
    when {
        escolha == ATE_DESLIGAR -> null
        escolha == ATE_TAL_HORA && hora != null -> ate(LocalTime.parse(hora))
        else -> LocalDateTime.now().withSecond(0).withNano(0).plusMinutes(escolha.toLong())
    }

/** Uma hora que já passou hoje é a de amanhã. */
private fun ate(hora: LocalTime): LocalDateTime {
    val hoje = LocalDate.now().atTime(hora)
    return if (hoje > LocalDateTime.now()) hoje else hoje.plusDays(1)
}
