package com.fksoftwares.focaai.configuration;

import com.fksoftwares.focaai.application.port.in.*;
import com.fksoftwares.focaai.application.usecase.*;

/** Monta os casos de uso. Quem usa enxerga somente as portas de entrada. */
public final class CasosDeUso {
  public final ConsultarHojePort hoje;
  public final ConsultarAgendaPort agenda;
  public final GerenciarItensPort itens;
  public final GerenciarRotinasPort rotinas;
  public final DecidirComCalmaPort decisoes;
  public final ConduzirFocoPort foco;
  public final ConduzirSaidaPort saidas;
  public final ReplanejarDiaPort replanejar;
  public final ConsultarHistoricoPort historico;
  public final RegistrarDiarioPort diario;
  public final AjustarPreferenciasPort preferencias;
  public final GuardarCopiaPort copia;
  public final ProgramarAvisosPort programarAvisos;
  public final ResponderAvisosPort responderAvisos;

  public CasosDeUso(Portas p) {
    var programacao =
        new ProgramarAvisosUseCase(
            p.itens,
            p.rotinas,
            p.sessoes,
            p.saidas,
            p.decisoes,
            p.preferencias,
            p.agendador,
            p.relogio);
    programarAvisos = programacao;
    itens =
        new GerenciarItensUseCase(
            p.itens, p.rotinas, p.historico, p.relogio, p.transacao, programacao, p.textos);
    rotinas =
        new GerenciarRotinasUseCase(p.rotinas, p.itens, p.relogio, p.transacao, programacao);
    agenda = new ConsultarAgendaUseCase(p.itens, p.rotinas);
    decisoes =
        new DecidirComCalmaUseCase(
            p.decisoes, p.saidas, p.historico, p.relogio, p.transacao, programacao);
    foco =
        new ConduzirFocoUseCase(
            p.sessoes,
            p.distracoes,
            p.itens,
            p.historico,
            p.notificador,
            p.relogio,
            p.transacao,
            programacao);
    saidas = new ConduzirSaidaUseCase(p.saidas, p.historico, p.relogio, p.transacao, programacao);
    hoje =
        new ConsultarHojeUseCase(
            p.itens, p.rotinas, p.sessoes, p.saidas, p.decisoes, p.preferencias, p.relogio);
    replanejar = new ReplanejarDiaUseCase(itens, p.rotinas, p.relogio);
    historico = new ConsultarHistoricoUseCase(p.historico, p.itens, p.arquivo, p.textos);
    diario = new RegistrarDiarioUseCase(p.diario, p.arquivo, p.relogio, p.textos);
    preferencias = new AjustarPreferenciasUseCase(p.preferencias, programacao);
    copia = new GuardarCopiaUseCase(p.arquivo, programacao);
    responderAvisos =
        new ResponderAvisosUseCase(
            programacao, itens, p.rotinas, p.preferencias, p.notificador, p.relogio, p.vocabulario);
  }
}
