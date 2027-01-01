package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BeachAccess
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.application.port.`in`.DiaDeFeriado
import com.fksoftwares.focaai.domain.dia.Dia
import com.fksoftwares.focaai.domain.shared.Id
import java.time.DayOfWeek
import java.time.LocalDate

/** O caminho para marcar ou rever um feriado, nas telas que mostram um dia. */
@Composable
fun LinhaDoFeriado(dia: Dia, navegador: Navegador) =
    GrupoDeLinhas(listOf(dia.feriado())) { feriado ->
        Linha(
            if (feriado) t(R.string.feriado) else t(R.string.marcar_como_feriado),
            detalhe =
                if (feriado) t(R.string.toque_para_mudar_ou_desmarcar)
                else t(R.string.ou_folga_voce_escolhe_se_as),
            aoTocar = { navegador.ir("feriado/${dia.data()}") },
            inicio = { Selo(Icons.Rounded.BeachAccess, cores.destaque) },
            fim = { Seta() },
        )
    }

/** Marca o dia e pergunta se as coisas dele mudam. Nada muda antes de confirmar. */
@Composable
fun FeriadoTela(ambiente: Ambiente, navegador: Navegador, data: LocalDate) {
    LaunchedEffect(data) { ambiente.agenda.abrirFeriado(data) }
    DisposableEffect(data) { onDispose { ambiente.agenda.fecharFeriado() } }
    val dia = ambiente.agenda.feriado().observar()?.takeIf { it.data() == data } ?: return
    var mudar by rememberSaveable(data) { mutableStateOf(dia.mudou()) }
    var escolhidas by
        rememberSaveable(data) { mutableStateOf(ArrayList(dia.ligadas().map { it.valor() })) }
    val envio = novoEnvio()
    PaginaInterna(
        t(R.string.feriado),
        navegador::voltar,
        rodape = {
            BotaoPrincipal(
                if (dia.marcado()) t(R.string.salvar) else t(R.string.marcar_como_feriado),
                Modifier.fillMaxWidth(),
            ) {
                ambiente.agenda.marcarFeriado(
                    envio,
                    data,
                    if (mudar) escolhidas.map { Id.de(it) }.toSet() else null,
                    navegador::voltar,
                )
            }
        },
    ) {
        Text(data.longo(), style = MaterialTheme.typography.headlineSmall)
        Text(t(R.string.mudar_as_coisas_deste_dia), style = MaterialTheme.typography.titleMedium)
        Segmentos(listOf(false to t(R.string.nao), true to t(R.string.sim)), mudar) { mudar = it }
        if (mudar) Mudancas(dia, escolhidas) { escolhidas = ArrayList(it) }
        else Apoio(t(R.string.tudo_toca_normalmente_o_dia_so))
        if (dia.marcado())
            BotaoDeTexto(t(R.string.nao_e_mais_feriado), perigo = true) {
                ambiente.agenda.desmarcarFeriado(data, navegador::voltar)
            }
        SeguemNoDia(dia, navegador)
    }
}

@Composable
private fun Mudancas(
    dia: DiaDeFeriado,
    escolhidas: List<String>,
    aoMudar: (List<String>) -> Unit,
) {
    if (dia.rotinas().isEmpty()) {
        Apoio(t(R.string.voce_ainda_nao_tem_rotinas_o))
        return
    }
    Secao(t(R.string.usar_as_rotinas_de))
    val sabado = dia.comoEm(DayOfWeek.SATURDAY).map { it.valor() }
    val domingo = dia.comoEm(DayOfWeek.SUNDAY).map { it.valor() }
    var como by rememberSaveable { mutableStateOf<DayOfWeek?>(null) }
    Segmentos(
        listOf(
            DayOfWeek.SATURDAY to DayOfWeek.SATURDAY.nome(),
            DayOfWeek.SUNDAY to DayOfWeek.SUNDAY.nome(),
        ),
        como,
    ) {
        como = it
        aoMudar(if (it == DayOfWeek.SATURDAY) sabado else domingo)
    }
    Apoio(t(R.string.ou_escolha_uma_por_uma))
    GrupoDeLinhas(dia.rotinas()) { rotina ->
        val id = rotina.id().valor()
        val nome = rotina.nome().texto()
        Linha(
            nome,
            detalhe = rotina.dias().daRotina(),
            inicio = { Selo(Icons.Rounded.Repeat, cores.destaque) },
            fim = {
                Switch(
                    id in escolhidas,
                    {
                        como = null
                        aoMudar(if (it) escolhidas + id else escolhidas - id)
                    },
                    Modifier.semantics { contentDescription = nome },
                )
            },
        )
    }
    val semAviso = dia.remediosSemAviso(escolhidas.map { Id.de(it) }.toSet())
    if (semAviso.isNotEmpty())
        Destaque {
            Text(t(R.string.neste_dia_o_app_nao_vai, semAviso.joinToString(", ")))
        }
}

/** Compromissos e o que foi marcado à parte não somem: a pessoa decide um por um. */
@Composable
private fun SeguemNoDia(dia: DiaDeFeriado, navegador: Navegador) {
    val itens = dia.foraDasRotinas()
    if (itens.isEmpty()) return
    Secao(t(R.string.continuam_marcados))
    GrupoDeLinhas(itens) { item ->
        Linha(
            item.titulo(),
            aoTocar = { navegador.ir(item.rota()) },
            inicio = { Selo(item.tipo().icone(), item.tipo().par()) },
            fim = {
                item.comeca().orElse(null)?.let {
                    Text(it.hora(), style = MaterialTheme.typography.labelLarge)
                }
                Seta()
            },
        )
    }
    Apoio(t(R.string.toque_em_um_deles_para_mudar))
}
