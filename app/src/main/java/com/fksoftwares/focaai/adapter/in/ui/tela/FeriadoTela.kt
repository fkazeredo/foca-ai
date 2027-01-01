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
import com.fksoftwares.focaai.domain.shared.Feriado
import java.time.LocalDate

/** O caminho para marcar ou rever um feriado, nas telas que mostram um dia. */
@Composable
fun LinhaDoFeriado(data: LocalDate, feriado: Feriado?, navegador: Navegador) =
    GrupoDeLinhas(listOf(data)) { AvisoDeFeriado(it, feriado, navegador) }

@Composable
fun AvisoDeFeriado(data: LocalDate, feriado: Feriado?, navegador: Navegador) =
    LinhaDeAviso(
        Icons.Rounded.BeachAccess,
        cores.destaque,
        feriado?.chamado() ?: t(R.string.marcar_como_feriado),
        when {
            feriado == null -> t(R.string.ou_folga_voce_escolhe_se_as)
            feriado.nome().isEmpty() -> t(R.string.toque_para_dizer_qual_e)
            else -> t(R.string.feriado_toque_para_mudar_ou_desmarcar)
        },
        { navegador.ir("feriado/$data") },
    )

/** O nome que a pessoa deu, ou só "Feriado" nos que vieram de versões sem nome. */
@Composable fun Feriado.chamado(): String = nome().ifEmpty { t(R.string.feriado) }

/** Marca o dia, pergunta qual é e se os itens dele mudam. Nada muda antes de confirmar. */
@Composable
fun FeriadoTela(ambiente: Ambiente, navegador: Navegador, data: LocalDate) {
    val dia = diaAberto(ambiente, data).value ?: return
    val atual = dia.feriado().orElse(null)
    var nome by rememberSaveable(data) { mutableStateOf(atual?.nome().orEmpty()) }
    var mudar by rememberSaveable(data) { mutableStateOf(dia.mudou()) }
    val edicao = rememberSaveable(data, saver = DiaEmEdicao.Guardador) { DiaEmEdicao.de(dia) }
    val envio = novoEnvio()
    PaginaInterna(
        t(R.string.feriado),
        navegador::voltar,
        rodape = {
            BotaoPrincipal(
                if (atual != null) t(R.string.salvar) else t(R.string.marcar_como_feriado),
                Modifier.fillMaxWidth(),
                ativo = nome.isNotBlank(),
            ) {
                val feriado = Feriado.chamado(data, nome)
                if (mudar)
                    ambiente.dia.salvar(envio, data, edicao.escolhas(feriado), navegador::voltar)
                else ambiente.dia.marcarFeriado(envio, feriado, navegador::voltar)
            }
        },
    ) {
        Text(data.longo(), style = MaterialTheme.typography.headlineSmall)
        CampoDeTexto(nome, t(R.string.qual_feriado_ou_folga), ditado = true) { nome = it }
        Text(t(R.string.mudar_as_coisas_deste_dia), style = MaterialTheme.typography.titleMedium)
        Segmentos(listOf(false to t(R.string.nao), true to t(R.string.sim)), mudar) { mudar = it }
        if (mudar) {
            ComoFimDeSemana(dia, edicao)
            EscolhasDoDiaLista(dia, edicao, navegador)
        } else Apoio(t(R.string.tudo_toca_normalmente_o_dia_so))
        if (atual != null)
            BotaoDeTexto(t(R.string.nao_e_mais_feriado), perigo = true) {
                ambiente.dia.desmarcarFeriado(data, navegador::voltar)
            }
    }
}
