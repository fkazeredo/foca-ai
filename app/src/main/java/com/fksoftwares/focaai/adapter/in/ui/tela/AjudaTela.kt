package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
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
import com.fksoftwares.focaai.domain.dia.ItemDoDia
import com.fksoftwares.focaai.domain.item.Impedimento
import com.fksoftwares.focaai.domain.item.PrimeiroPassoService
import com.fksoftwares.focaai.domain.item.Vocabulario
import com.fksoftwares.focaai.domain.shared.Id
import com.fksoftwares.focaai.domain.shared.MetodoDeFoco
import java.time.LocalDate

/** Ajuda para começar esta tarefa: o que está impedindo e um passo só. */
@Composable
fun AjudaTela(ambiente: Ambiente, navegador: Navegador, id: String, dia: LocalDate) {
    var impedimento by rememberSaveable { mutableStateOf<Impedimento?>(null) }
    LaunchedEffect(id) { ambiente.item.abrir(Id.de(id), dia) }
    val tarefa = ambiente.item.aberto().observar()?.takeIf { it.id().valor() == id }
    fun voltar() {
        if (impedimento == null) navegador.voltar() else impedimento = null
    }
    BackHandler { voltar() }
    PaginaInterna(t(R.string.preciso_de_ajuda), ::voltar) {
        if (tarefa == null) return@PaginaInterna
        Apoio(tarefa.titulo())
        val escolhido = impedimento
        if (escolhido == null) {
            Text(
                t(R.string.o_que_esta_impedindo_voce_agora),
                style = MaterialTheme.typography.headlineSmall,
            )
            GrupoDeLinhas(Impedimento.entries) {
                Linha(it.nome(), aoTocar = { impedimento = it }, fim = { Seta() })
            }
        } else PrimeiroPasso(tarefa, escolhido, ambiente, navegador)
    }
}

@Composable
private fun Impedimento.nome(): String =
    when (this) {
        Impedimento.GRANDE_DEMAIS -> t(R.string.e_grande_demais)
        Impedimento.POR_ONDE_COMECAR -> t(R.string.nao_sei_por_onde_comecar)
        Impedimento.FALTA_ENERGIA -> t(R.string.falta_energia)
        Impedimento.PERDI_O_FOCO -> t(R.string.perdi_o_foco)
    }

@Composable
private fun PrimeiroPasso(
    tarefa: ItemDoDia,
    impedimento: Impedimento,
    ambiente: Ambiente,
    navegador: Navegador,
) {
    var indice by rememberSaveable { mutableIntStateOf(0) }
    var escrevendo by rememberSaveable { mutableStateOf(false) }
    var escrito by rememberSaveable { mutableStateOf("") }
    val passos =
        PrimeiroPassoService(Vocabulario.de(idioma().language))
            .sugerir(tarefa.item(), tarefa.dia(), impedimento)
    val passo = if (escrevendo) escrito else passos[indice % passos.size].ler()
    if (escrevendo)
        CampoDeTexto(escrito, t(R.string.qual_e_o_primeiro_passo), ditado = true) { escrito = it }
    else
        Cartao(cor = cores.rotina.fundo, corDoTexto = cores.rotina.texto) {
            Text(t(R.string.seu_primeiro_passo), style = MaterialTheme.typography.labelMedium)
            Text(passo, style = MaterialTheme.typography.headlineSmall)
        }
    Apoio(t(R.string.faca_so_isso_depois_de_5))
    BotaoPrincipal(
        t(R.string.comecar_por_5_minutos),
        Modifier.fillMaxWidth(),
        Icons.Rounded.PlayArrow,
        ativo = passo.isNotBlank(),
    ) {
        ambiente.item.comecarPor(tarefa, passo) {
            ambiente.foco.comecar(tarefa, MetodoDeFoco.INICIO_CURTO) { navegador.trocar("foco") }
        }
    }
    if (escrevendo)
        BotaoDeTexto(t(R.string.ver_as_sugestoes), Modifier.fillMaxWidth()) { escrevendo = false }
    else {
        BotaoSuave(t(R.string.outro_passo), Modifier.fillMaxWidth(), Icons.Rounded.Refresh) {
            indice++
        }
        BotaoDeTexto(t(R.string.escrever_o_meu), Modifier.fillMaxWidth()) { escrevendo = true }
    }
}
