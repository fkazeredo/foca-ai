package com.fksoftwares.focaai.configuration;

import com.fksoftwares.focaai.adapter.out.memoria.*;
import com.fksoftwares.focaai.application.port.out.AgendadorDeAvisosPort;
import com.fksoftwares.focaai.application.port.out.NotificadorPort;
import com.fksoftwares.focaai.application.port.out.RelogioPort;

/** Ambiente sem banco nem avisos, usado pelo tour e pelos testes. */
public final class PortasEmMemoria {
  private PortasEmMemoria() {}

  public static Portas silenciosas(RelogioPort relogio, Idioma idioma) {
    var avisos = new AvisosMemoriaAdapter();
    return com(relogio, avisos, avisos, idioma);
  }

  public static Portas com(
      RelogioPort relogio,
      AgendadorDeAvisosPort agendador,
      NotificadorPort notificador,
      Idioma idioma) {
    var portas = new Portas();
    portas.itens = new ItemMemoriaAdapter();
    portas.rotinas = new RotinaMemoriaAdapter();
    portas.feriados = new FeriadoMemoriaAdapter();
    portas.faltas = new RemedioEmFaltaMemoriaAdapter();
    portas.sobreposicoes = new SobreposicaoMemoriaAdapter();
    portas.sessoes = new SessaoDeFocoMemoriaAdapter();
    portas.distracoes = new DistracaoMemoriaAdapter();
    portas.saidas = new SaidaMemoriaAdapter();
    portas.decisoes = new DecisaoMemoriaAdapter();
    portas.regras = new RegraMemoriaAdapter();
    portas.historico = new HistoricoMemoriaAdapter();
    portas.planejados = new PlanejadoMemoriaAdapter();
    portas.diario = new DiarioMemoriaAdapter();
    portas.preferencias = new PreferenciasMemoriaAdapter();
    portas.arquivo = new ArquivoMemoriaAdapter();
    portas.transacao = Runnable::run;
    portas.textos = idioma.textos;
    portas.vocabulario = idioma.vocabulario;
    portas.relogio = relogio;
    portas.agendador = agendador;
    portas.notificador = notificador;
    return portas;
  }
}
