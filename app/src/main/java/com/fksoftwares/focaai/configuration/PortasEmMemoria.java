package com.fksoftwares.focaai.configuration;

import com.fksoftwares.focaai.adapter.out.memoria.*;
import com.fksoftwares.focaai.application.port.out.AgendadorDeAvisosPort;
import com.fksoftwares.focaai.application.port.out.NotificadorPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;
import com.fksoftwares.focaai.domain.item.Vocabulario;
import com.fksoftwares.focaai.domain.shared.Texto;

/** Ambiente sem banco nem avisos, usado pelo tour e pelos testes. */
public final class PortasEmMemoria {
  private PortasEmMemoria() {}

  public static Portas silenciosas(RelogioPort relogio) {
    var avisos = new AvisosMemoriaAdapter();
    return com(relogio, avisos, avisos);
  }

  public static Portas com(
      RelogioPort relogio, AgendadorDeAvisosPort agendador, NotificadorPort notificador) {
    var portas = new Portas();
    portas.itens = new ItemMemoriaAdapter();
    portas.rotinas = new RotinaMemoriaAdapter();
    portas.sessoes = new SessaoDeFocoMemoriaAdapter();
    portas.distracoes = new DistracaoMemoriaAdapter();
    portas.saidas = new SaidaMemoriaAdapter();
    portas.decisoes = new DecisaoMemoriaAdapter();
    portas.regras = new RegraMemoriaAdapter();
    portas.historico = new HistoricoMemoriaAdapter();
    portas.diario = new DiarioMemoriaAdapter();
    portas.preferencias = new PreferenciasMemoriaAdapter();
    portas.arquivo = new ArquivoMemoriaAdapter();
    portas.transacao = Runnable::run;
    portas.textos = Texto::toString;
    portas.vocabulario = Vocabulario.portugues();
    portas.relogio = relogio;
    portas.agendador = agendador;
    portas.notificador = notificador;
    return portas;
  }
}
