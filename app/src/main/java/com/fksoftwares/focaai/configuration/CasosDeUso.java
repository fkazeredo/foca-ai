package com.fksoftwares.focaai.configuration;

import com.fksoftwares.focaai.application.port.in.*;
import com.fksoftwares.focaai.application.usecase.*;
import com.fksoftwares.focaai.domain.item.Vocabulario;

/** Monta os casos de uso. Quem usa enxerga somente as portas de entrada. */
public final class CasosDeUso {
  public final ConsultarHojePort hoje;
  public final ConsultarAgendaPort agenda;
  public final GerenciarItensPort itens;
  public final GerenciarRotinasPort rotinas;
  public final MarcarFeriadoPort feriados;
  public final DecidirComCalmaPort decisoes;
  public final AntesDeAgirPort antesDeAgir;
  public final GerenciarRegrasPort regras;
  public final ConsultarAjudaPort ajuda;
  public final ConduzirFocoPort foco;
  public final ConduzirSaidaPort saidas;
  public final ReplanejarDiaPort replanejar;
  public final ConsultarHistoricoPort historico;
  public final RegistrarDiarioPort diario;
  public final AjustarPreferenciasPort preferencias;
  public final GuardarCopiaPort copia;
  public final ProgramarAvisosPort programarAvisos;
  public final ResponderAvisosPort responderAvisos;

  /** O que o app reconhece enquanto a pessoa escreve. */
  public final Vocabulario vocabulario;

  public CasosDeUso(Portas p) {
    vocabulario = p.vocabulario;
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
            p.itens, p.rotinas, p.historico, p.relogio, p.transacao, programacao, p.textos,
            p.preferencias);
    rotinas =
        new GerenciarRotinasUseCase(p.rotinas, p.itens, p.relogio, p.transacao, programacao);
    feriados =
        new MarcarFeriadoUseCase(p.feriados, p.rotinas, p.itens, p.transacao, programacao);
    agenda = new ConsultarAgendaUseCase(p.itens, p.rotinas, p.feriados);
    regras = new GerenciarRegrasUseCase(p.regras, p.textos, p.decisoes, p.relogio);
    antesDeAgir = new AntesDeAgirUseCase(p.regras, p.textos, itens, p.relogio);
    decisoes =
        new DecidirComCalmaUseCase(
            p.decisoes, p.regras, p.textos, p.saidas, p.historico, p.relogio, p.transacao, programacao);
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
            p.itens,
            p.rotinas,
            p.feriados,
            p.sessoes,
            p.saidas,
            p.decisoes,
            p.regras,
            p.textos,
            regras,
            p.preferencias,
            p.relogio);
    replanejar = new ReplanejarDiaUseCase(itens, p.rotinas, p.relogio);
    ajuda = new ConsultarAjudaUseCase(hoje, replanejar, p.vocabulario);
    historico = new ConsultarHistoricoUseCase(p.historico, p.itens, p.arquivo, p.textos);
    diario = new RegistrarDiarioUseCase(p.diario, p.arquivo, p.relogio, p.textos);
    preferencias = new AjustarPreferenciasUseCase(p.preferencias, programacao);
    copia = new GuardarCopiaUseCase(p.arquivo, programacao, p.preferencias, p.relogio);
    responderAvisos =
        new ResponderAvisosUseCase(
            programacao, itens, antesDeAgir, p.rotinas, p.preferencias, p.notificador, p.relogio, p.vocabulario);
  }
}
