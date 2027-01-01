package com.fksoftwares.focaai.adapter.`in`.ui

import android.content.Context
import com.fksoftwares.focaai.adapter.shared.AvisoIntent
import com.fksoftwares.focaai.configuration.FocaAiApplication
import com.fksoftwares.focaai.domain.aviso.Aviso
import com.fksoftwares.focaai.domain.aviso.Intensidade
import com.fksoftwares.focaai.domain.aviso.Mensagem
import com.fksoftwares.focaai.domain.item.Acao
import com.fksoftwares.focaai.domain.item.Resposta

/** Leva uma pergunta de cada vez para o alarme e para o cartão, e devolve a resposta. */
class ConversaNaTela(private val contexto: Context) {
    private val app = FocaAiApplication.de(contexto)

    fun carregar(aviso: Aviso, aoCarregar: (Mensagem?) -> Unit) {
        app.segundoPlano().execute {
            val mensagem = app.casos().responderAvisos.conversar(aviso).orElse(null)
            app.telaPrincipal().execute { aoCarregar(mensagem) }
        }
    }

    /** Devolve o próximo ponto da conversa, ou nulo quando ela terminou. */
    fun responder(aviso: Aviso, resposta: Resposta): Aviso? {
        if (resposta.proximo().isPresent)
            return aviso.em(resposta.proximo().get(), aviso.quando(), aviso.intensidade())
        if (resposta.temRegra()) abrir(AvisoIntent.destinoDaRegra(aviso, resposta))
        else if (resposta.acao() == Acao.FOCO) abrir(AvisoIntent.destinoDoFoco(aviso))
        else app.executar({ app.casos().responderAvisos.responder(aviso, resposta) }) {}
        return null
    }

    /** Cada item do aviso, sem som, para responder um de cada vez. */
    fun separados(aviso: Aviso): List<Aviso> =
        aviso.separados().map { it.em(it.passo().get(), it.quando(), Intensidade.CONVERSA) }

    private fun abrir(destino: String) =
        contexto.startActivity(AvisoIntent.abrir(contexto, destino))

    fun pararSom(aviso: Aviso) =
        app.executar({ app.casos().responderAvisos.pararSom(aviso) }) {}
}
