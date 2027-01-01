package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BeachAccess
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tema.cores
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import java.time.LocalDate

/** O caminho para marcar ou rever um feriado, nas telas que mostram um dia. */
@Composable
fun LinhaDoFeriado(data: LocalDate, feriado: Boolean, navegador: Navegador) =
    GrupoDeLinhas(listOf(data)) {
        Linha(
            if (feriado) t(R.string.feriado) else t(R.string.marcar_como_feriado),
            detalhe =
                if (feriado) t(R.string.toque_para_mudar_ou_desmarcar)
                else t(R.string.ou_folga_voce_escolhe_se_as),
            aoTocar = { navegador.ir("feriado/$data") },
            inicio = { Selo(Icons.Rounded.BeachAccess, cores.destaque) },
            fim = { Seta() },
        )
    }

/** Marca o dia e pergunta se os itens dele mudam. Nada muda antes de confirmar. */
@Composable
fun FeriadoTela(ambiente: Ambiente, navegador: Navegador, data: LocalDate) {
    val dia = diaAberto(ambiente, data).value ?: return
    var mudar by rememberSaveable(data) { mutableStateOf(dia.mudou()) }
    val edicao = rememberSaveable(data, saver = DiaEmEdicao.Guardador) { DiaEmEdicao.de(dia) }
    val envio = novoEnvio()
    PaginaInterna(
        t(R.string.feriado),
        navegador::voltar,
        rodape = {
            BotaoPrincipal(
                if (dia.feriado()) t(R.string.salvar) else t(R.string.marcar_como_feriado),
                Modifier.fillMaxWidth(),
            ) {
                if (mudar)
                    ambiente.dia.salvar(envio, data, edicao.escolhas(true), navegador::voltar)
                else ambiente.dia.marcarFeriado(envio, data, navegador::voltar)
            }
        },
    ) {
        Text(data.longo(), style = MaterialTheme.typography.headlineSmall)
        Text(t(R.string.mudar_as_coisas_deste_dia), style = MaterialTheme.typography.titleMedium)
        Segmentos(listOf(false to t(R.string.nao), true to t(R.string.sim)), mudar) { mudar = it }
        if (mudar) {
            ComoFimDeSemana(dia, edicao)
            EscolhasDoDiaLista(dia, edicao, navegador)
        } else Apoio(t(R.string.tudo_toca_normalmente_o_dia_so))
        if (dia.feriado())
            BotaoDeTexto(t(R.string.nao_e_mais_feriado), perigo = true) {
                ambiente.dia.desmarcarFeriado(data, navegador::voltar)
            }
    }
}
