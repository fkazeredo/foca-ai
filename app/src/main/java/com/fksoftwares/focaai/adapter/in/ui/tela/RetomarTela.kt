package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.fksoftwares.focaai.R
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.domain.item.TipoDeItem
import com.fksoftwares.focaai.domain.shared.MetodoDeFoco

/** Mostra onde a pessoa estava, guarda o que a chamou e leva de volta. */
@Composable
fun RetomarTela(ambiente: Ambiente, navegador: Navegador) {
    var anotacao by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(ambiente) { ambiente.hoje.carregar() }
    val hoje = ambiente.hoje.estado().observar()
    PaginaInterna(t(R.string.voltar_ao_que_eu_fazia), navegador::voltar) {
        if (hoje == null) return@PaginaInterna
        val sessao = hoje.sessao().orElse(null)
        val tarefa =
            hoje.dia().itens().firstOrNull { it.tipo() == TipoDeItem.TAREFA && it.aberto() }
        val nome = sessao?.titulo() ?: tarefa?.titulo()
        if (nome == null) {
            Text(t(R.string.seu_dia_esta_em_ordem), style = MaterialTheme.typography.headlineSmall)
            Apoio(t(R.string.nenhuma_tarefa_aberta_para_hoje))
            return@PaginaInterna
        }
        Apoio(if (sessao != null) t(R.string.voce_estava_em) else t(R.string.o_proximo_passo_e))
        Text(nome, style = MaterialTheme.typography.headlineSmall)
        CampoDeTexto(anotacao, t(R.string.apareceu_outra_coisa_anote_aqui), ditado = true) {
            anotacao = it
        }
        BotaoPrincipal(t(R.string.voltar_para_isso), Modifier.fillMaxWidth()) {
            if (anotacao.isNotBlank()) ambiente.foco.anotar(anotacao)
            if (sessao != null || tarefa == null) navegador.trocar("foco")
            else
                ambiente.foco.comecar(tarefa, MetodoDeFoco.INICIO_CURTO) {
                    navegador.trocar("foco")
                }
        }
    }
}
