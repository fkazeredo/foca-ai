package com.fksoftwares.focaai.adapter.`in`.ui.tela

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.fksoftwares.focaai.adapter.`in`.ui.Navegador
import com.fksoftwares.focaai.adapter.`in`.ui.componente.*
import com.fksoftwares.focaai.adapter.`in`.ui.viewmodel.Ambiente
import com.fksoftwares.focaai.domain.foco.MetodoDeFoco
import com.fksoftwares.focaai.domain.item.TipoDeItem

/** Mostra onde a pessoa estava, guarda o que a chamou e leva de volta. */
@Composable
fun RetomarTela(ambiente: Ambiente, navegador: Navegador) {
    var anotacao by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(ambiente) { ambiente.hoje.carregar() }
    val hoje = ambiente.hoje.estado().observar()
    PaginaInterna("Retomar o fio", navegador::voltar) {
        if (hoje == null) return@PaginaInterna
        val sessao = hoje.sessao().orElse(null)
        val tarefa =
            hoje.dia().itens().firstOrNull { it.tipo() == TipoDeItem.TAREFA && it.aberto() }
        val nome = sessao?.titulo() ?: tarefa?.titulo()
        if (nome == null) {
            Text("Seu dia está em ordem", style = MaterialTheme.typography.headlineSmall)
            Apoio("Nenhuma tarefa aberta para hoje.")
            return@PaginaInterna
        }
        Apoio(if (sessao != null) "Você estava em:" else "O próximo passo é:")
        Text(nome, style = MaterialTheme.typography.headlineSmall)
        CampoDeTexto(anotacao, "Apareceu outra coisa? Anote e solte.", ditado = true) {
            anotacao = it
        }
        BotaoPrincipal("Voltar para isso", Modifier.fillMaxWidth()) {
            if (anotacao.isNotBlank()) ambiente.foco.anotar(anotacao)
            if (sessao != null || tarefa == null) navegador.trocar("foco")
            else
                ambiente.foco.comecar(tarefa, MetodoDeFoco.INICIO) { navegador.trocar("foco") }
        }
    }
}
