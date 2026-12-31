package com.fksoftwares.focaai.adapter.`in`.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList

/** Um lugar do app: "tarefa/123". O número diferencia duas visitas ao mesmo lugar. */
data class Lugar(val visita: Int, val rota: String) {
    val nome
        get() = rota.substringBefore('/')

    val argumentos
        get() = rota.split('/').drop(1)
}

/** Pilha de telas. Voltar desfaz um passo; as abas ficam sempre sobre a tela Hoje. */
@Stable
class Navegador(inicio: List<Lugar> = listOf(Lugar(0, "hoje"))) {
    private val pilha = inicio.toMutableStateList()
    private var visitas = inicio.maxOf { it.visita }
    var criando by mutableStateOf(false)

    val atual
        get() = pilha.last()

    val podeVoltar
        get() = pilha.size > 1

    fun ir(rota: String) {
        if (rota == "criar") {
            criando = true
            return
        }
        if (atual.rota != rota) pilha.add(Lugar(++visitas, rota))
    }

    fun aba(rota: String) {
        while (pilha.size > 1) pilha.removeAt(pilha.lastIndex)
        if (rota != "hoje") ir(rota)
    }

    /** Destino vindo de fora: aviso, atalho ou widget. */
    fun chegarEm(rota: String) {
        criando = false
        aba("hoje")
        ir(rota)
    }

    fun trocar(rota: String) {
        voltar()
        ir(rota)
    }

    fun voltar() {
        if (podeVoltar) pilha.removeAt(pilha.lastIndex)
    }

    companion object {
        val Guardador =
            listSaver<Navegador, String>(
                save = { navegador -> navegador.pilha.map { "${it.visita}|${it.rota}" } },
                restore = { salvas ->
                    Navegador(
                        salvas.map {
                            Lugar(it.substringBefore('|').toInt(), it.substringAfter('|'))
                        }
                    )
                },
            )
    }
}

@Composable
fun lembrarNavegador(): Navegador =
    rememberSaveable(saver = Navegador.Guardador) { Navegador() }
