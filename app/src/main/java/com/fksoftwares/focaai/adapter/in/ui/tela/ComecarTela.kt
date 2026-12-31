package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.tour.alvo
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.domain.shared.Id
import com.fksoftwares.focaai.domain.shared.MetodoDeFoco
import java.time.LocalDate

/** Antes de começar: o que fazer e como dividir o tempo. O último método da tarefa já vem marcado. */
@Composable
fun ComecarTela(ambiente: Ambiente, navegador: Navegador, id: String, dia: LocalDate) {
    LaunchedEffect(id, dia) {
        ambiente.item.abrir(Id.de(id), dia)
        ambiente.foco.carregar()
    }
    val item = ambiente.item.aberto().observar()?.takeIf { it.id().valor() == id }
    val padrao = (ambiente.ajustes.preferencias().observar() ?: ambiente.ajustes.atuais()).metodo()
    val sessao = ambiente.foco.estado().observar()?.sessao
    val pedirNotificacao = pedidoDeNotificacao()
    var escolhido by rememberSaveable { mutableStateOf<String?>(null) }
    val metodo =
        escolhido?.let { MetodoDeFoco.de(it) }
            ?: item?.item()?.plano()?.detalhes()?.metodo()?.orElse(null)
            ?: padrao
    PaginaInterna(
        t(R.string.comecar),
        navegador::voltar,
        rodape = {
            if (item?.aberto() == true)
                BotaoPrincipal(
                    t(R.string.comecar_agora),
                    Modifier.fillMaxWidth().alvo("comecar-agora"),
                    Icons.Rounded.PlayArrow,
                ) {
                    pedirNotificacao()
                    ambiente.foco.comecarCom(item, metodo) { navegador.trocar("foco") }
                }
        },
    ) {
        if (item == null) return@PaginaInterna
        Text(item.titulo(), style = MaterialTheme.typography.headlineSmall)
        if (!item.aberto()) {
            Apoio(t(R.string.isso_ja_foi_resolvido))
            return@PaginaInterna
        }
        if (item.item().descricao().isNotEmpty()) Apoio(item.item().descricao())
        item.proximoPasso().orElse(null)?.let { Apoio(t(R.string.proximo_passo_x, it)) }
        Secao(t(R.string.como_voce_quer_trabalhar))
        ListaDeMetodos(metodo) { escolhido = it.codigo() }
        if (sessao != null)
            Apoio(t(R.string.o_foco_em_x_termina_aqui, sessao.titulo()))
    }
}
